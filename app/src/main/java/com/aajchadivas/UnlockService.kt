package com.aajchadivas

import android.app.KeyguardManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log

/**
 * Android only delivers unlock events to a running app, so this service stays alive while
 * automatic announcements are on. It does no work between unlocks.
 */
class UnlockService : Service() {
    private lateinit var announcer: Announcer
    private val main = Handler(Looper.getMainLooper())
    private val announce = Runnable { announcer.speakAutomatically() }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_USER_PRESENT -> announceSoon()
                // Phones with no lock screen never send USER_PRESENT.
                Intent.ACTION_SCREEN_ON -> {
                    val keyguard = getSystemService(KeyguardManager::class.java)
                    if (!keyguard.isDeviceSecure && !keyguard.isKeyguardLocked) announceSoon()
                }
                Intent.ACTION_SCREEN_OFF -> main.removeCallbacks(announce)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        announcer = Announcer(this)
        val filter = IntentFilter(Intent.ACTION_USER_PRESENT).apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        registerReceiver(receiver, filter) // system-only broadcasts
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = Notifications.service(this)
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(Notifications.SERVICE_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(Notifications.SERVICE_ID, notification)
        }
        return START_STICKY
    }

    private fun announceSoon() {
        main.removeCallbacks(announce)
        main.postDelayed(announce, DELAY_MS)
    }

    override fun onDestroy() {
        main.removeCallbacks(announce)
        unregisterReceiver(receiver)
        announcer.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val DELAY_MS = 1000L

        /** Starts or stops the service to match the settings. */
        fun sync(context: Context) {
            val intent = Intent(context, UnlockService::class.java)
            if (!Prefs(context).autoAnnounce) {
                context.stopService(intent)
                return
            }
            try {
                context.startForegroundService(intent)
            } catch (e: IllegalStateException) {
                // Android refuses background starts until battery optimisation is turned off.
                Log.w("AajchaDivas", "Unlock service could not start from the background", e)
            }
        }
    }
}
