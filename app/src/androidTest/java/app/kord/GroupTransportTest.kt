package app.kord

import android.os.SystemClock
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import androidx.test.platform.app.InstrumentationRegistry

class GroupTransportTest {
    @Test fun transfersFileAndTimelineOverLocalConnection() {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val file = File.createTempFile("kord-transport-test-", ".bin", cache)
        val bytes = ByteArray(4096) { (it % 251).toByte() }
        file.writeBytes(bytes)
        val hostReady = CountDownLatch(1)
        val timelineReady = CountDownLatch(1)
        val failure = AtomicReference<String?>(null)
        val copy = AtomicReference<File?>(null)
        val timeline = AtomicReference<GroupTransport.Timeline?>(null)
        val hostListener = object : GroupTransport.Listener {
            override fun hosting(address: String) { hostReady.countDown() }
            override fun peerJoined(peer: GroupTransport.Peer) {
                peer.send(GroupTransport.Timeline(SystemClock.elapsedRealtime(), 1234, false, 0.5f, true, 15))
            }
            override fun peerLeft(id: Int) {}
            override fun receiverReady(file: File, name: String, artist: String, clockOffset: Long) {}
            override fun received(state: GroupTransport.Timeline) {}
            override fun failed(message: String) { failure.set(message); hostReady.countDown(); timelineReady.countDown() }
        }
        val receiverListener = object : GroupTransport.Listener {
            override fun hosting(address: String) {}
            override fun peerJoined(peer: GroupTransport.Peer) {}
            override fun peerLeft(id: Int) {}
            override fun receiverReady(file: File, name: String, artist: String, clockOffset: Long) { copy.set(file) }
            override fun received(state: GroupTransport.Timeline) { timeline.set(state); timelineReady.countDown() }
            override fun failed(message: String) { failure.set(message); timelineReady.countDown() }
        }
        val host = GroupTransport(hostListener)
        val receiver = GroupTransport(receiverListener)
        try {
            host.host(file, "Test file", "Test artist")
            assertTrue(hostReady.await(15, TimeUnit.SECONDS))
            assertNull(failure.get())
            receiver.join("127.0.0.1:" + GroupTransport.PORT, cache)
            assertTrue(timelineReady.await(20, TimeUnit.SECONDS))
            assertNull(failure.get())
            assertArrayEquals(bytes, requireNotNull(copy.get()).readBytes())
            assertEquals(1234L, requireNotNull(timeline.get()).position)
            assertEquals(15, requireNotNull(timeline.get()).offset)
            assertTrue(requireNotNull(timeline.get()).muted)
        } finally {
            receiver.close(); host.close()
            copy.get()?.delete(); file.delete()
        }
    }
}
