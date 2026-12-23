package com.aajchadivas

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/** The newest published version, as described by latest.json next to the APK. */
data class Release(val versionCode: Long, val versionName: String, val apk: String) {
    companion object {
        private val APK_NAME = Regex("[A-Za-z0-9._-]+\\.apk")

        fun parse(json: String): Release {
            val o = JSONObject(json)
            val apk = o.getString("apk")
            require(APK_NAME.matches(apk)) { "Unexpected APK name" } // must stay in our own folder
            return Release(o.getLong("versionCode"), o.getString("versionName"), apk)
        }
    }
}

/**
 * Updates the app from its public download page when the user asks. Android itself refuses any
 * APK that is not signed with the same key as the installed app.
 */
class Updater(context: Context) {
    enum class State { CHECKING, DOWNLOADING, INSTALLING, UP_TO_DATE, FAILED }

    private val context = context.applicationContext
    private val main = Handler(Looper.getMainLooper())

    fun update(onState: (State) -> Unit) {
        fun report(state: State) = main.post { onState(state) }
        onState(State.CHECKING)
        thread(name = "updater") {
            try {
                val release = Release.parse(String(download("latest.json", MAX_JSON)))
                if (release.versionCode <= installedVersion(context).first) {
                    report(State.UP_TO_DATE)
                    return@thread
                }
                report(State.DOWNLOADING)
                val apk = download(release.apk, MAX_APK)
                report(State.INSTALLING)
                install(apk)
            } catch (e: Exception) {
                Log.w("AajchaDivas", "Update failed", e)
                report(State.FAILED)
            }
        }
    }

    private fun download(name: String, maxBytes: Int): ByteArray {
        val connection = URL(BASE_URL + name).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.useCaches = false
            if (connection.responseCode != 200) throw IOException("HTTP ${connection.responseCode} for $name")
            val out = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    if (out.size() > maxBytes) throw IOException("$name is too large")
                }
            }
            return out.toByteArray()
        } finally {
            connection.disconnect()
        }
    }

    private fun install(apk: ByteArray) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(context.packageName)
        // After the first update through this button, newer phones may skip the confirmation.
        if (Build.VERSION.SDK_INT >= 31) {
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            session.openWrite("app", 0, apk.size.toLong()).use {
                it.write(apk)
                session.fsync(it)
            }
            // Mutable because the installer adds the result to it.
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            val result = PendingIntent.getBroadcast(context, id, Intent(context, InstallResultReceiver::class.java), flags)
            session.commit(result.intentSender)
        }
    }

    companion object {
        private const val BASE_URL = "https://raw.githubusercontent.com/akshaychavan44/aajcha-divas/main/"
        private const val MAX_JSON = 10_000
        private const val MAX_APK = 30_000_000

        fun installedVersion(context: Context): Pair<Long, String> {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            @Suppress("DEPRECATION")
            val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
            return code to info.versionName.orEmpty()
        }
    }
}

/** Shows Android's own "install this update?" screen, or says that the install failed. */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED -> Unit
            else -> {
                Log.w("AajchaDivas", "Install failed: ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}")
                Toast.makeText(context, R.string.update_failed, Toast.LENGTH_LONG).show()
            }
        }
    }
}
