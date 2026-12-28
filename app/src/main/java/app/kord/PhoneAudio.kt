package app.kord

import android.content.Context
import android.media.AudioManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PhoneVolume(val value: Int = 0, val max: Int = 0, val fixed: Boolean = false) {
    val quiet get() = max > 0 && value == 0
}

/** Controls the phone's media stream, which applies to all apps using that stream. */
class PhoneAudio(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val prefs = context.getSharedPreferences("kord", Context.MODE_PRIVATE)
    private val mutable = MutableStateFlow(PhoneVolume())
    val state = mutable.asStateFlow()
    fun refresh() {
        mutable.value = runCatching { PhoneVolume(audio.getStreamVolume(AudioManager.STREAM_MUSIC),
            audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC), audio.isVolumeFixed) }.getOrDefault(PhoneVolume(fixed = true))
    }
    fun set(value: Int): Boolean {
        refresh()
        val current = state.value
        if (current.fixed || current.max <= 0) return false
        val success = runCatching {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, value.coerceIn(0, current.max), 0); true
        }.getOrDefault(false)
        refresh()
        return success
    }
    fun toggleQuiet(): Boolean {
        refresh()
        val current = state.value
        if (!current.quiet && current.value > 0) prefs.edit().putInt("previous_volume", current.value).apply()
        return set(if (current.quiet) prefs.getInt("previous_volume", 1).coerceAtLeast(1) else 0)
    }
}

/** A setup checklist only; Android decides the actual media routes. */
object DeviceChecklist {
    const val MAX = 4
    fun toggle(selected: Set<String>, address: String): Set<String> = when {
        address in selected -> selected - address
        selected.size < MAX -> selected + address
        else -> selected
    }
}
