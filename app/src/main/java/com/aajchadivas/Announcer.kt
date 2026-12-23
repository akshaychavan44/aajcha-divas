package com.aajchadivas

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import java.time.LocalDateTime

/** Decides when an automatic announcement is welcome, and builds its text. */
class Announcer(private val context: Context) {
    private val speaker = Speaker(context)
    private val prefs = Prefs(context)
    val isSpeaking get() = speaker.isSpeaking

    fun speakToday(onResult: (Speaker.Result) -> Unit = {}) {
        val now = LocalDateTime.now(INDIA)
        val day = CalendarRepository.day(context, now.toLocalDate())
        val text = MarathiText.announcement(day, now.hour)
        speaker.speak(text, onResult)
    }

    fun speakAutomatically() {
        val now = LocalDateTime.now(INDIA)
        if (speaker.isSpeaking || !prefs.shouldAnnounce(now) || !isGoodMoment()) return
        speakToday { result ->
            when (result) {
                // Only a finished automatic announcement counts for the day. Listening by hand must
                // not cancel it, and an interrupted one is tried again at the next unlock.
                Speaker.Result.DONE -> prefs.lastAnnounced = now.toLocalDate().toString()
                Speaker.Result.NO_MARATHI_VOICE -> Notifications.voiceMissing(context)
                Speaker.Result.INTERRUPTED, Speaker.Result.FAILED -> Unit
            }
        }
    }

    fun stop() = speaker.stop()

    private fun isGoodMoment(): Boolean {
        val audio = context.getSystemService(AudioManager::class.java)
        val dnd = context.getSystemService(NotificationManager::class.java).currentInterruptionFilter
        return audio.ringerMode == AudioManager.RINGER_MODE_NORMAL && // not silent or vibrate
            audio.mode == AudioManager.MODE_NORMAL && // no call ringing or in progress
            !audio.isMusicActive &&
            dnd <= NotificationManager.INTERRUPTION_FILTER_ALL
    }
}
