package app.kord

import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.IBinder
import android.provider.MediaStore
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.sin

class PlaybackServiceTest {
    @Test fun localFilePlaysSeeksAndMutes() {
        assumeTrue(Build.VERSION.SDK_INT >= 29)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val resolver = context.contentResolver
        val uri = requireNotNull(resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, "Kord test tone.wav")
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
            put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/KordTests")
        }))
        val connected = CountDownLatch(1)
        var service: PlaybackService? = null
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                service = (binder as PlaybackService.LocalBinder).service
                connected.countDown()
            }
            override fun onServiceDisconnected(name: ComponentName) { service = null }
        }
        var bound = false
        var activity: ActivityScenario<MainActivity>? = null
        try {
            resolver.openOutputStream(uri)!!.use { it.write(tone()) }
            activity = ActivityScenario.launch(MainActivity::class.java)
            bound = context.bindService(Intent(context, PlaybackService::class.java)
                .setAction(PlaybackService.LOCAL_BIND), connection, Context.BIND_AUTO_CREATE)
            assertTrue(bound && connected.await(15, TimeUnit.SECONDS))
            val player = requireNotNull(service)
            instrumentation.runOnMainSync { player.select(uri) }
            await { player.state.value.hasTrack && player.state.value.duration > 0 }
            instrumentation.runOnMainSync { player.toggle() }
            await { player.state.value.playing && player.state.value.position > 100 }
            instrumentation.runOnMainSync { player.mute(0); player.seek(1000) }
            assertTrue(player.state.value.peers.first().muted)
            instrumentation.runOnMainSync { player.stopPlayback() }
            await { !player.state.value.playing }
        } finally {
            if (bound) context.unbindService(connection)
            activity?.close()
            context.stopService(Intent(context, PlaybackService::class.java))
            resolver.delete(uri, null, null)
        }
    }
    private fun await(condition: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20)
        while (!condition() && System.nanoTime() < deadline) Thread.sleep(100)
        assertTrue("Timed out waiting for player state", condition())
    }
    private fun tone(): ByteArray {
        val rate = 22050
        val samples = rate * 4
        val bytes = samples * 2
        val b = ByteBuffer.allocate(44 + bytes).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()); b.putInt(36 + bytes); b.put("WAVEfmt ".toByteArray())
        b.putInt(16); b.putShort(1); b.putShort(1); b.putInt(rate); b.putInt(rate * 2)
        b.putShort(2); b.putShort(16); b.put("data".toByteArray()); b.putInt(bytes)
        repeat(samples) { i -> b.putShort((sin(2 * Math.PI * 440 * i / rate) * 300).toInt().toShort()) }
        return b.array()
    }
}
