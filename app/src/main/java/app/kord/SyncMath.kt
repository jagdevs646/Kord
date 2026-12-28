package app.kord

import kotlin.math.abs
import kotlin.math.roundToInt

/** All times use monotonic milliseconds. Positive offset delays the receiver. */
object SyncMath {
    fun clockOffset(sent: Long, received: Long, remote: Long): Long =
        remote - (sent + (received - sent) / 2)

    fun target(position: Long, playing: Boolean, hostNow: Long, stamp: Long, offset: Int): Long =
        (position + if (playing) (hostNow - stamp).coerceAtLeast(0) else 0L)
            .minus(offset).coerceAtLeast(0)

    fun speed(error: Long, playing: Boolean): Float = when {
        !playing || abs(error) < 30 -> 1f
        error > 0 -> 1.02f
        else -> 0.98f
    }

    fun offset(value: Int): Int = ((value.coerceIn(-100, 100) / 5f).roundToInt() * 5)
}
