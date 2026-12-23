package com.aajchadivas

import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale

/**
 * Speaks one Marathi announcement at a time. The speech engine is only held while speaking.
 * Call from the main thread; callbacks arrive there too.
 */
class Speaker(context: Context) {
    enum class Result { DONE, INTERRUPTED, NO_MARATHI_VOICE, FAILED }

    private val context = context.applicationContext
    private val audio = context.getSystemService(AudioManager::class.java)
    private val prefs = Prefs(context)
    private val main = Handler(Looper.getMainLooper())
    private var session: Session? = null

    val isSpeaking get() = session != null

    fun speak(sentences: List<String>, onResult: (Result) -> Unit = {}) {
        stop()
        session = Session(sentences, onResult).also { it.start() }
    }

    fun stop() {
        session?.finish(Result.INTERRUPTED)
    }

    /** Lists installed Marathi voices; an empty list means none is available. */
    fun marathiVoices(onReady: (List<Voice>) -> Unit) {
        var tts: TextToSpeech? = null
        tts = engine { status ->
            main.post {
                val voices = if (status == TextToSpeech.SUCCESS) tts?.let(::voicesOf).orEmpty() else emptyList()
                tts?.shutdown()
                onReady(voices)
            }
        }
    }

    private fun voicesOf(tts: TextToSpeech): List<Voice> =
        runCatching { tts.voices }.getOrNull().orEmpty()
            .filter { it.locale.language == "mr" || it.locale.language == "mar" }
            .filterNot { TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED in it.features.orEmpty() }
            .sortedWith(compareBy({ it.isNetworkConnectionRequired }, { -it.quality }, { it.name }))

    /** Vivo, Oppo and Realme may default to an engine without Marathi, so prefer Google's. */
    private fun engine(onInit: (Int) -> Unit): TextToSpeech {
        val hasGoogle = try {
            context.packageManager.getApplicationInfo(GOOGLE_TTS, 0).enabled
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
        return TextToSpeech(context, onInit, if (hasGoogle) GOOGLE_TTS else null)
    }

    private inner class Session(val sentences: List<String>, val onResult: (Result) -> Unit) {
        private var tts: TextToSpeech? = null
        private var savedVolume: Int? = null
        private var finished = false
        private val timeout = Runnable { finish(Result.FAILED) }
        private val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener({ if (it < 0) finish(Result.INTERRUPTED) }, main)
            .build()

        fun start() {
            main.postDelayed(timeout, TIMEOUT_MS)
            tts = engine { status -> main.post { onEngineReady(status) } }
        }

        private fun onEngineReady(status: Int) {
            val tts = tts
            if (finished || tts == null) return
            if (status != TextToSpeech.SUCCESS) return finish(Result.FAILED)
            if (tts.setLanguage(Locale.forLanguageTag("mr-IN")) < TextToSpeech.LANG_AVAILABLE) {
                return finish(Result.NO_MARATHI_VOICE)
            }
            val voices = voicesOf(tts)
            (voices.find { it.name == prefs.voice } ?: voices.firstOrNull())?.let { tts.voice = it }
            tts.setSpeechRate(prefs.speed / 100f)
            tts.setAudioAttributes(attributes)
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String) = Unit
                override fun onDone(id: String) {
                    if (id == LAST) main.post { finish(Result.DONE) }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String) {
                    main.post { finish(Result.FAILED) }
                }
            })
            if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                return finish(Result.INTERRUPTED)
            }
            setVolume()
            sentences.forEachIndexed { i, text ->
                val id = if (i == sentences.lastIndex) LAST else "s$i"
                if (tts.speak(text, TextToSpeech.QUEUE_ADD, Bundle(), id) != TextToSpeech.SUCCESS) {
                    return finish(Result.FAILED)
                }
                if (id != LAST) tts.playSilentUtterance(PAUSE_MS, TextToSpeech.QUEUE_ADD, "p$i")
            }
        }

        private fun setVolume() {
            savedVolume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            setStream((max * prefs.volume / 100f).toInt().coerceIn(1, max))
        }

        private fun setStream(level: Int) {
            try {
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, level, 0)
            } catch (_: SecurityException) {
                // Do Not Disturb forbids volume changes; speak at the current volume.
            }
        }

        fun finish(result: Result) {
            if (finished) return
            finished = true
            session = null
            main.removeCallbacks(timeout)
            tts?.stop()
            tts?.shutdown()
            savedVolume?.let(::setStream)
            audio.abandonAudioFocusRequest(focus)
            onResult(result)
        }
    }

    private companion object {
        const val GOOGLE_TTS = "com.google.android.tts"
        const val LAST = "last"
        const val PAUSE_MS = 350L
        const val TIMEOUT_MS = 120_000L
    }
}
