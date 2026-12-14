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

    fun speak(text: String, locale: Locale, onMissing: () -> Unit) {
        val engine = tts
        if (engine == null || !ready) {
            queued = { speak(text, locale, onMissing) }
            if (engine == null) {
                tts = TextToSpeech(app) { status ->
                    ready = status == TextToSpeech.SUCCESS
                    val next = queued
                    queued = null
                    if (ready) next?.invoke() else main.post(onMissing)
                }
            }
            return
        }
        val available = engine.setLanguage(locale)
        if (available == TextToSpeech.LANG_MISSING_DATA || available == TextToSpeech.LANG_NOT_SUPPORTED) {
            main.post(onMissing)
            return
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "cijing")
    }

    fun shutdown() {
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
