package app.kord

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceChecklistTest {
    @Test fun selectionIsBoundedAndCanBeRemoved() {
        val four = (1..4).fold(emptySet<String>()) { list, n -> DeviceChecklist.toggle(list, n.toString()) }
        assertEquals(4, four.size)
        assertEquals(four, DeviceChecklist.toggle(four, "5"))
        val three = DeviceChecklist.toggle(four, "2")
        assertFalse("2" in three)
        assertTrue("5" in DeviceChecklist.toggle(three, "5"))
    }
    @Test fun trackPositionIsClamped() {
        val track = ExternalTrack(playing = true, position = 500, duration = 2000, updatedAt = 1000, speed = 1f)
        assertEquals(1500L, track.positionAt(2000))
        assertEquals(2000L, track.positionAt(5000))
        assertEquals(500L, track.copy(playing = false).positionAt(5000))
    }
}