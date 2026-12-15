package app.cijing.speech

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.io.File
import java.util.Locale
import kotlinx.coroutines.*

internal object Pico {
    init { System.loadLibrary("lemme") }
    private external fun render(ta: String, sg: String, text: String): ByteArray?

    @Synchronized fun synthesize(context: Context, locale: Locale, text: String): ByteArray? {
        val id = when (locale) {
            Locale.UK -> "en-GB_kh0"
            Locale.US -> "en-US_lh0"
            Locale.FRANCE -> "fr-FR_nk0"
            else -> return null
        }
        val plain = text.filter { it.isLetterOrDigit() || it in " '’-.,?!" }.trim()
        if (plain.length !in 1..100) return null
        fun asset(name: String): String {
            val file = File(context.noBackupFilesDir, "pico1-$name")
            if (!file.exists()) {
                val tmp = File(file.path + ".tmp")
                context.assets.open("pico/$name").use { input -> tmp.outputStream().use { input.copyTo(it) } }
                check(tmp.renameTo(file))
            }
            return file.path
        }
        return render(asset(id.substringBefore('_') + "_ta.bin"), asset(id + "_sg.bin"), plain)
    }
}

internal class LocalAudio(private val context: Context) {
    private var job: Job? = null
    fun stop() { job?.cancel(); job = null }
    fun play(text: String, locale: Locale, fallback: () -> Unit) {
        stop()
        job = CoroutineScope(Dispatchers.Main).launch {
            var track: AudioTrack? = null
            try {
                val pcm = withContext(Dispatchers.IO) { Pico.synthesize(context, locale, text) }
                check(pcm != null && pcm.size >= 2 && pcm.any { it != 0.toByte() })
                val player = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                    .setAudioFormat(AudioFormat.Builder().setSampleRate(16000).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.size).build()
                track = player
                check(player.write(pcm, 0, pcm.size) == pcm.size)
                player.play()
                delay(pcm.size / 32L + 250L)
                android.util.Log.d("LemmeVoice", "$locale frames=${player.playbackHeadPosition}/${pcm.size / 2}")
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: LinkageError) {
                fallback()
            } catch (_: Exception) {
                fallback()
            } finally { track?.release() }
        }
    }
}
