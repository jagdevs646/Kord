package app.kord

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper

/** A short media-stream beep lets the listener check the selected system output. */
class AudioCheckTone {
    private val main = Handler(Looper.getMainLooper())
    private var tone: ToneGenerator? = null
    fun play(): Boolean {
        stop()
        return try {
            val current = ToneGenerator(AudioManager.STREAM_MUSIC, 25)
            tone = current
            val started = current.startTone(ToneGenerator.TONE_PROP_BEEP, 900)
            if (!started) { stop(); false }
            else {
                main.postDelayed({ if (tone === current) stop() }, 1200)
                true
            }
        } catch (_: RuntimeException) { stop(); false }
    }
    fun stop() {
        main.removeCallbacksAndMessages(null)
        tone?.let { runCatching { it.stopTone() }; it.release() }
        tone = null
    }
}
