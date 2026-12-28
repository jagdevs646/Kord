package app.kord

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.io.*
import java.net.*
import java.util.Collections
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Semaphore
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/** Local network transport. The selected file is copied once; playback uses each phone's decoder. */
class GroupTransport(private val listener: Listener) {
    interface Listener {
        fun hosting(address: String)
        fun peerJoined(peer: Peer)
        fun peerLeft(id: Int)
        fun receiverReady(file: File, name: String, artist: String, clockOffset: Long)
        fun received(state: Timeline)
        fun failed(message: String)
    }

    data class Timeline(val clock: Long, val position: Long, val playing: Boolean,
                        val volume: Float, val muted: Boolean, val offset: Int)
    private val main = Handler(Looper.getMainLooper())
    private val sockets = Collections.synchronizedSet(mutableSetOf<Socket>())
    private val slots = Semaphore(3)
    private val nextId = java.util.concurrent.atomic.AtomicInteger()
    private val closed = AtomicBoolean(false)
    @Volatile private var server: ServerSocket? = null
    private fun dispatch(block: () -> Unit) { main.post { if (!closed.get()) block() } }
    private fun track(s: Socket) { sockets.add(s); if (closed.get()) { s.close(); throw IOException("Session ended") } }

    class Peer(val id: Int, val name: String, private val socket: Socket,
               private val out: DataOutputStream, private val onFailure: () -> Unit) {
        private val writer = ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS, ArrayBlockingQueue(8))
        fun send(s: Timeline) {
            try {
                writer.execute {
                    try {
                        out.writeByte(1)
                        out.writeLong(s.clock); out.writeLong(s.position); out.writeBoolean(s.playing)
                        out.writeFloat(s.volume); out.writeBoolean(s.muted); out.writeInt(s.offset); out.flush()
                    } catch (_: IOException) { close(); onFailure() }
                }
            } catch (_: java.util.concurrent.RejectedExecutionException) { close(); onFailure() }
        }
        fun close() { runCatching { socket.close() }; writer.shutdownNow() }
    }

    fun host(file: File, name: String, artist: String) {
        thread(name = "Kord host", isDaemon = true) {
            try {
                val listenerSocket = ServerSocket()
                server = listenerSocket
                listenerSocket.reuseAddress = true
                listenerSocket.bind(InetSocketAddress(PORT))
                if (closed.get()) { listenerSocket.close(); return@thread }
                val address = runCatching {
                    NetworkInterface.getNetworkInterfaces().toList()
                        .filter { it.isUp && !it.isLoopback }
                        .sortedBy { if (it.name.startsWith("wlan") || it.name.startsWith("swlan")) 0 else 1 }
                        .flatMap { it.inetAddresses.toList() }
                        .filterIsInstance<Inet4Address>().firstOrNull { it.isSiteLocalAddress }?.hostAddress
                }.getOrNull()
                dispatch { listener.hosting((address ?: "Check Wi-Fi address") + ":" + PORT) }
                while (!closed.get()) {
                    val socket = listenerSocket.accept()
                    track(socket)
                    if (!slots.tryAcquire()) { socket.close(); sockets.remove(socket); continue }
                    thread(name = "Kord peer", isDaemon = true) { serve(socket, file, name, artist) }
                }
            } catch (e: Exception) {
                if (!closed.get()) dispatch { listener.failed("Cannot host group: " + (e.message ?: "network error")) }
            }
        }
    }

    private fun serve(socket: Socket, file: File, name: String, artist: String) {
        var peer: Peer? = null
        try {
            socket.soTimeout = 30000
            val input = DataInputStream(BufferedInputStream(socket.getInputStream()))
            val out = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))
            require(input.readInt() == MAGIC) { "Incompatible group" }
            val peerName = input.readUTF().take(60).ifBlank { "Receiver" }
            out.writeInt(MAGIC); out.writeUTF(name.take(200)); out.writeUTF(artist.take(200)); out.writeLong(file.length())
            file.inputStream().buffered().use { it.copyTo(out) }
            out.flush()
            repeat(5) {
                val sent = input.readLong()
                out.writeLong(sent); out.writeLong(SystemClock.elapsedRealtime()); out.flush()
            }
            require(input.readByte().toInt() == 2)
            socket.soTimeout = 0
            val id = nextId.incrementAndGet()
            peer = Peer(id, peerName, socket, out) { dispatch { listener.peerLeft(id) } }
            val connected = peer
            dispatch { listener.peerJoined(connected) }
            // A closed receiver releases its slot even while the host is paused.
            while (input.read() != -1) { }
        } catch (_: Exception) {
        } finally {
            peer?.close()
            sockets.remove(socket); runCatching { socket.close() }; slots.release()
            peer?.let { p -> dispatch { listener.peerLeft(p.id) } }
        }
    }

    fun join(address: String, directory: File) {
        thread(name = "Kord receiver", isDaemon = true) {
            var temp: File? = null
            var handedOff = false
            var socket: Socket? = null
            try {
                val host = address.substringBefore(':').trim()
                val port = address.substringAfter(':', PORT.toString()).toInt()
                require(host.isNotBlank() && port in 1..65535) { "Enter a host address" }
                val s = Socket(); socket = s; track(s)
                s.connect(InetSocketAddress(host, port), 8000); s.soTimeout = 30000
                val input = DataInputStream(BufferedInputStream(s.getInputStream()))
                val out = DataOutputStream(BufferedOutputStream(s.getOutputStream()))
                out.writeInt(MAGIC); out.writeUTF(android.os.Build.MODEL.take(60)); out.flush()
                require(input.readInt() == MAGIC) { "Incompatible group" }
                val name = input.readUTF()
                val artist = input.readUTF()
                val size = input.readLong()
                require(size in 1..MAX_FILE) { "Audio file is too large" }
                temp = File.createTempFile("kord-received-", ".audio", directory)
                temp.outputStream().buffered().use { dest ->
                    val buf = ByteArray(64 * 1024)
                    var remaining = size
                    while (remaining > 0) {
                        val n = input.read(buf, 0, minOf(buf.size.toLong(), remaining).toInt())
                        if (n < 0) throw EOFException()
                        dest.write(buf, 0, n); remaining -= n
                    }
                }
                var bestRtt = Long.MAX_VALUE
                var offset = 0L
                repeat(5) {
                    val t0 = SystemClock.elapsedRealtime()
                    out.writeLong(t0); out.flush()
                    require(input.readLong() == t0)
                    val remote = input.readLong()
                    val t1 = SystemClock.elapsedRealtime()
                    if (t1 - t0 < bestRtt) {
                        bestRtt = t1 - t0; offset = SyncMath.clockOffset(t0, t1, remote)
                    }
                }
                out.writeByte(2); out.flush(); s.soTimeout = 0
                val readyFile = temp
                val clockOffset = offset
                handedOff = true
                dispatch { listener.receiverReady(readyFile, name, artist, clockOffset) }
                while (!closed.get()) {
                    when (input.readUnsignedByte()) {
                        1 -> {
                            val state = Timeline(input.readLong(), input.readLong(), input.readBoolean(),
                                input.readFloat(), input.readBoolean(), input.readInt())
                            dispatch { listener.received(state) }
                        }
                        else -> throw IOException("Unknown group message")
                    }
                }
            } catch (e: Exception) {
                if (!closed.get()) dispatch { listener.failed("Group connection lost: " + (e.message ?: "network error")) }
            } finally {
                socket?.let { sockets.remove(it); runCatching { it.close() } }
                if (!handedOff) temp?.delete()
            }
        }
    }

    fun close() {
        if (!closed.compareAndSet(false, true)) return
        runCatching { server?.close() }
        synchronized(sockets) { sockets.forEach { runCatching { it.close() } }; sockets.clear() }
    }

    companion object {
        const val PORT = 45831
        private const val MAGIC = 0x4B4F5244
        const val MAX_FILE = 512L * 1024 * 1024
    }
}
