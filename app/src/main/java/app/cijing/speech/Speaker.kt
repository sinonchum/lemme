package app.cijing.speech

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import java.util.Locale

class Speaker(context: Context) {
    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ready = false
    private var queued: (() -> Unit)? = null

    private val audio = LocalAudio(app)

    fun pronounce(text: String, locale: Locale, onMissing: () -> Unit) {
        queued = null
        tts?.stop()
        audio.play(text, locale) { speak(text, locale, onMissing) }
    }

    fun speak(text: String, locale: Locale, onMissing: () -> Unit) {
        val engine = tts
        if (engine == null || !ready) {
            queued = { speak(text, locale, onMissing) }
            if (engine == null) {
                tts = TextToSpeech(app) { status ->
                    main.post {
                    if (tts == null) return@post
                    ready = status == TextToSpeech.SUCCESS
                    val next = queued
                    queued = null
                    if (ready) next?.invoke() else { shutdown(); onMissing() }
                    }
                }
            }
            return
        }
        val voice = engine.voices.orEmpty().firstOrNull {
            !it.isNetworkConnectionRequired && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty() &&
                it.locale.language == locale.language && (locale.country.isEmpty() || it.locale.country == locale.country)
        }
        if (voice == null || engine.setVoice(voice) != TextToSpeech.SUCCESS) {
            onMissing()
            return
        }
        val id = java.util.UUID.randomUUID().toString()
        engine.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) = Unit
            @Deprecated("Android callback")
            override fun onError(utteranceId: String?) {
                if (id == utteranceId) main.post { if (tts === engine) onMissing() }
            }
        })
        if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) == TextToSpeech.ERROR) onMissing()
    }

    fun shutdown() {
        audio.stop()
        queued = null
        tts?.shutdown()
        tts = null
        ready = false
    }
}

fun localeFor(src: Int): Locale = when (src) {
    3 -> Locale.US
    4 -> Locale.FRENCH
    else -> Locale.SIMPLIFIED_CHINESE
}
