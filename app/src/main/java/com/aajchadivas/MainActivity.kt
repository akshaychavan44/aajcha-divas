package com.aajchadivas

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.TextView
import java.time.DayOfWeek
import java.time.LocalDate

class MainActivity : Activity() {
    private lateinit var announcer: Announcer
    private lateinit var listen: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        padForSystemBars(findViewById(R.id.root))
        announcer = Announcer(this)
        listen = findViewById(R.id.listen)
        listen.setOnClickListener { toggleSpeech() }
        val openSettings = View.OnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
        findViewById<View>(R.id.settings).setOnClickListener(openSettings)
        findViewById<View>(R.id.setup_needed).setOnClickListener(openSettings)

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        }
    }

    override fun onResume() {
        super.onResume()
        UnlockService.sync(this)
        Reminders.schedule(this)
        show(CalendarRepository.day(this, LocalDate.now(INDIA)))
        val restricted = !getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
        findViewById<View>(R.id.setup_needed).visibility =
            if (restricted && Prefs(this).autoAnnounce) View.VISIBLE else View.GONE
    }

    override fun onStop() {
        announcer.stop()
        super.onStop()
    }

    private fun toggleSpeech() {
        if (announcer.isSpeaking) return announcer.stop()
        listen.setText(R.string.stop)
        announcer.speakToday { result ->
            listen.setText(R.string.listen_today)
            showSpeechProblem(result)
        }
    }

    private fun show(day: CalendarDay) {
        val date = day.date
        text(R.id.weekday, MarathiText.weekday(date))
        text(R.id.day_number, MarathiText.digits(date.dayOfMonth))
        text(R.id.month_year, "${MarathiText.month(date)} ${MarathiText.digits(date.year)}")
        // Printed Marathi calendars show Sundays in red.
        findViewById<TextView>(R.id.day_number)
            .setTextColor(getColor(if (date.dayOfWeek == DayOfWeek.SUNDAY) R.color.vermilion else R.color.ink))

        val info = day.info
        text(R.id.tithi, info?.let(MarathiText::tithi) ?: getString(R.string.no_data))
        text(R.id.lunar_month, info?.let { "${MarathiText.lunarMonth(it)}, ${MarathiText.paksha(it)}" })
        text(R.id.tithi_until, info?.let { MarathiText.tithiUntil(date, it.tithiEnd) })

        val today = listOfNotNull(day.ekadashi) + day.festivals
        text(R.id.festival, today.joinToString("\n").ifEmpty { getString(R.string.no_festival) })

        val next = day.nextEkadashi
        text(R.id.ekadashi_name, next?.name ?: getString(R.string.no_data))
        text(
            R.id.ekadashi_date,
            next?.let {
                if (it.isSplit) {
                    "स्मार्त: ${MarathiText.shownDate(it.smarta)}\nभागवत: ${MarathiText.shownDate(it.bhagwat)}"
                } else {
                    MarathiText.shownDate(it.smarta)
                }
            },
        )
    }

    private fun text(id: Int, value: String?) {
        findViewById<TextView>(id).apply {
            text = value
            visibility = if (value == null) View.GONE else View.VISIBLE
        }
    }
}

/** Android 15+ draws apps under the system bars; keep content clear of them. */
fun padForSystemBars(root: View) {
    if (Build.VERSION.SDK_INT < 30) return
    root.setOnApplyWindowInsetsListener { v, insets ->
        val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
        insets
    }
}
