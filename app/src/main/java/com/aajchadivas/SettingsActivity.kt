package com.aajchadivas

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.view.View
import android.widget.Button
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import java.time.LocalTime
import kotlin.reflect.KMutableProperty0

class SettingsActivity : Activity() {
    private lateinit var prefs: Prefs
    private lateinit var announcer: Announcer
    private var voices: List<Voice> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        padForSystemBars(findViewById(R.id.root))
        prefs = Prefs(this)
        announcer = Announcer(this)

        findViewById<View>(R.id.back).setOnClickListener { finish() }
        switch(R.id.auto, prefs::autoAnnounce) { UnlockService.sync(this) }
        switch(R.id.every_unlock, prefs::everyUnlock)
        switch(R.id.ekadashi_reminder, prefs::ekadashiReminder)
        switch(R.id.festival_reminder, prefs::festivalReminder)
        slider(R.id.speed, R.id.speed_label, R.string.speed, 50, 120, prefs::speed)
        slider(R.id.volume, R.id.volume_label, R.string.volume, 20, 100, prefs::volume)

        findViewById<View>(R.id.start_time).setOnClickListener { pickTime() }
        findViewById<View>(R.id.voice).setOnClickListener { pickVoice() }
        findViewById<View>(R.id.battery).setOnClickListener { allowBackground() }
        findViewById<View>(R.id.autostart).setOnClickListener { openAutostart() }
        findViewById<TextView>(R.id.version).text =
            getString(R.string.version, MarathiText.digits(Updater.installedVersion(this).second))
        findViewById<View>(R.id.update).setOnClickListener { update() }
        val test = findViewById<Button>(R.id.test)
        test.setOnClickListener {
            if (announcer.isSpeaking) return@setOnClickListener announcer.stop()
            test.setText(R.string.stop)
            announcer.speakToday { result ->
                test.setText(R.string.test_voice)
                showSpeechProblem(result)
            }
        }
        showTime()
    }

    override fun onResume() {
        super.onResume()
        val allowed = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
        findViewById<Button>(R.id.battery).apply {
            setText(if (allowed) R.string.battery_done else R.string.battery)
            isEnabled = !allowed
        }
        Speaker(this).marathiVoices {
            if (isDestroyed) return@marathiVoices
            voices = it
            showVoice()
        }
    }

    override fun onStop() {
        announcer.stop()
        super.onStop()
    }

    private fun switch(id: Int, setting: KMutableProperty0<Boolean>, onChange: () -> Unit = {}) {
        findViewById<Switch>(id).apply {
            isChecked = setting.get()
            setOnCheckedChangeListener { _, on ->
                setting.set(on)
                onChange()
            }
        }
    }

    private fun slider(id: Int, labelId: Int, title: Int, min: Int, max: Int, setting: KMutableProperty0<Int>) {
        val label = findViewById<TextView>(labelId)
        fun show(value: Int) {
            label.text = getString(title, MarathiText.digits(value))
        }
        show(setting.get())
        findViewById<SeekBar>(id).apply {
            this.min = min
            this.max = max
            keyProgressIncrement = 5
            progress = setting.get()
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
                    setting.set(value)
                    show(value)
                }
                override fun onStartTrackingTouch(bar: SeekBar) = Unit
                override fun onStopTrackingTouch(bar: SeekBar) = Unit
            })
        }
    }

    private fun showTime() {
        val time = LocalTime.of(prefs.startMinutes / 60, prefs.startMinutes % 60)
        findViewById<Button>(R.id.start_time).text = getString(R.string.start_time, MarathiText.shownTime(time))
    }

    private fun pickTime() {
        TimePickerDialog(this, { _, hour, minute ->
            prefs.startMinutes = hour * 60 + minute
            showTime()
        }, prefs.startMinutes / 60, prefs.startMinutes % 60, false).show()
    }

    private fun voiceLabel(index: Int) =
        getString(R.string.voice_number, MarathiText.digits(index + 1)) +
            if (voices[index].isNetworkConnectionRequired) " (${getString(R.string.needs_internet)})" else ""

    private fun showVoice() {
        findViewById<Button>(R.id.voice).text =
            if (voices.isEmpty()) getString(R.string.install_voice)
            else getString(R.string.voice, voiceLabel(selectedVoice()))
    }

    private fun selectedVoice() = voices.indexOfFirst { it.name == prefs.voice }.coerceAtLeast(0)

    private fun pickVoice() {
        if (voices.isEmpty()) return installMarathiVoice()
        AlertDialog.Builder(this)
            .setTitle(R.string.choose_voice)
            .setSingleChoiceItems(Array(voices.size, ::voiceLabel), selectedVoice()) { dialog, which ->
                prefs.voice = voices[which].name
                showVoice()
                dialog.dismiss()
            }
            .show()
    }

    private fun update() {
        if (!packageManager.canRequestPackageInstalls()) {
            AlertDialog.Builder(this)
                .setMessage(R.string.allow_updates)
                .setPositiveButton(R.string.ok) { _, _ ->
                    open(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
                }
                .show()
            return
        }
        val button = findViewById<Button>(R.id.update)
        val status = findViewById<TextView>(R.id.update_status)
        button.isEnabled = false
        status.visibility = View.VISIBLE
        Updater(this).update { state ->
            status.setText(
                when (state) {
                    Updater.State.CHECKING -> R.string.update_checking
                    Updater.State.DOWNLOADING -> R.string.update_downloading
                    Updater.State.INSTALLING -> R.string.update_installing
                    Updater.State.UP_TO_DATE -> R.string.up_to_date
                    Updater.State.FAILED -> R.string.update_failed
                },
            )
            // The install continues in Android's own screen, so the button can be used again.
            button.isEnabled = state != Updater.State.CHECKING && state != Updater.State.DOWNLOADING
        }
    }

    private fun allowBackground() {
        open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
    }

    /** Vivo, Oppo and Realme keep auto-launch in their own apps, at paths that vary by version. */
    private fun openAutostart() {
        val screens = listOf(
            "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
            "com.iqoo.secure" to "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager",
            "com.coloros.safecenter" to "com.coloros.safecenter.startupapp.StartupAppListActivity",
            "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
            "com.oppo.safe" to "com.oppo.safe.permission.startup.StartupAppListActivity",
        )
        if (screens.any { (pkg, cls) -> open(Intent().setComponent(ComponentName(pkg, cls))) }) return
        open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
    }
}

fun Activity.open(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}

fun Activity.installMarathiVoice() {
    val install = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
    if (!open(Intent(install).setPackage("com.google.android.tts")) && !open(install)) {
        open(Intent(Settings.ACTION_SETTINGS))
    }
}

fun Activity.showSpeechProblem(result: Speaker.Result) {
    if (isFinishing || isDestroyed) return
    val builder = AlertDialog.Builder(this)
    when (result) {
        Speaker.Result.NO_MARATHI_VOICE -> builder.setMessage(R.string.voice_missing)
            .setPositiveButton(R.string.install) { _, _ -> installMarathiVoice() }
            .setNegativeButton(R.string.later, null)
        Speaker.Result.FAILED -> builder.setMessage(R.string.speech_failed).setPositiveButton(R.string.ok, null)
        Speaker.Result.DONE, Speaker.Result.INTERRUPTED -> return
    }
    builder.show()
}
