package com.aajchadivas

import android.content.Context
import java.time.LocalDate
import java.time.LocalDateTime

class Prefs(context: Context) {
    private val p = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var autoAnnounce: Boolean
        get() = p.getBoolean("auto", true)
        set(v) = p.edit().putBoolean("auto", v).apply()
    var everyUnlock: Boolean
        get() = p.getBoolean("every_unlock", false)
        set(v) = p.edit().putBoolean("every_unlock", v).apply()
    var ekadashiReminder: Boolean
        get() = p.getBoolean("ekadashi_reminder", true)
        set(v) = p.edit().putBoolean("ekadashi_reminder", v).apply()
    var festivalReminder: Boolean
        get() = p.getBoolean("festival_reminder", true)
        set(v) = p.edit().putBoolean("festival_reminder", v).apply()

    /** Minutes after midnight before which the app stays quiet. */
    var startMinutes: Int
        get() = p.getInt("start_minutes", 5 * 60)
        set(v) = p.edit().putInt("start_minutes", v).apply()

    /** Percent of normal speaking speed. */
    var speed: Int
        get() = p.getInt("speed", 80)
        set(v) = p.edit().putInt("speed", v).apply()

    /** Percent of the phone's maximum media volume. */
    var volume: Int
        get() = p.getInt("volume", 80)
        set(v) = p.edit().putInt("volume", v).apply()
    var voice: String?
        get() = p.getString("voice", null)
        set(v) = p.edit().putString("voice", v).apply()
    var lastAnnounced: String?
        get() = p.getString("last_announced", null)
        set(v) = p.edit().putString("last_announced", v).apply()

    fun shouldAnnounce(now: LocalDateTime): Boolean =
        shouldAnnounce(now, autoAnnounce, everyUnlock, startMinutes, lastAnnounced)

    companion object {
        fun shouldAnnounce(
            now: LocalDateTime, auto: Boolean, everyUnlock: Boolean, startMinutes: Int, lastAnnounced: String?,
        ): Boolean {
            val today: LocalDate = now.toLocalDate()
            return auto && now.hour * 60 + now.minute >= startMinutes &&
                (everyUnlock || lastAnnounced != today.toString())
        }
    }
}
