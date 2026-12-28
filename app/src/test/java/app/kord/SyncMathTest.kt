package app.kord

import org.junit.Assert.assertEquals
import org.junit.Test

class SyncMathTest {
    @Test fun estimatesClockFromRoundTripMidpoint() {
        assertEquals(950L, SyncMath.clockOffset(100, 200, 1100))
    }
    @Test fun accountsForElapsedTimeAndManualDelay() {
        assertEquals(1080L, SyncMath.target(1000, true, 550, 500, -30))
        assertEquals(950L, SyncMath.target(1000, false, 550, 500, 50))
        assertEquals(0L, SyncMath.target(0, true, 500, 500, 100))
    }
    @Test fun correctsDriftAndBoundsOffsets() {
        assertEquals(1.02f, SyncMath.speed(50, true), 0f)
        assertEquals(0.98f, SyncMath.speed(-50, true), 0f)
        assertEquals(1f, SyncMath.speed(50, false), 0f)
        assertEquals(100, SyncMath.offset(120))
        assertEquals(-15, SyncMath.offset(-14))
    }
}
