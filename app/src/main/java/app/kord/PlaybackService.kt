package app.kord

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.OpenableColumns
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import kotlin.concurrent.thread

data class ListenerPeer(val id: Int, val name: String, val volume: Float = 1f,
                        val muted: Boolean = false, val offset: Int = 0)
enum class GroupMode { SOLO, HOST, RECEIVER, JOINING }
data class PlayerState(
    val title: String = "No track selected", val artist: String = "", val source: String = "Local audio",
    val playing: Boolean = false, val position: Long = 0, val duration: Long = 0,
    val hasTrack: Boolean = false, val loading: Boolean = false,
    val mode: GroupMode = GroupMode.SOLO, val address: String = "",
    val peers: List<ListenerPeer> = listOf(ListenerPeer(0, Build.MODEL)),
    val message: String? = null
)

class PlaybackService : MediaSessionService(), GroupTransport.Listener {
    private val main = Handler(Looper.getMainLooper())
    private val mutable = MutableStateFlow(PlayerState())
    val state = mutable.asStateFlow()
    private lateinit var player: ExoPlayer
    private lateinit var session: MediaSession
    private var transport: GroupTransport? = null
    private val connections = mutableMapOf<Int, GroupTransport.Peer>()
    private var localFile: File? = null
    private var receivedFile: File? = null
    private var clockOffset = 0L
    private var latest: GroupTransport.Timeline? = null
    private var applying = false
    private var lastBroadcast = 0L
    private var loadGeneration = 0
    inner class LocalBinder : Binder() { val service get() = this@PlaybackService }
    private val binder = LocalBinder()
    override fun onBind(intent: Intent?): IBinder? =
        if (intent?.action == LOCAL_BIND) binder else super.onBind(intent)

    override fun onCreate() {
        super.onCreate()
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(AudioAttributes.DEFAULT, true)
            .setHandleAudioBecomingNoisy(true).build()
        session = MediaSession.Builder(this, player).build()
        player.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                refresh()
                if (!applying && mutable.value.mode == GroupMode.HOST &&
                    (events.contains(Player.EVENT_PLAY_WHEN_READY_CHANGED) ||
                     events.contains(Player.EVENT_IS_PLAYING_CHANGED) ||
                     events.contains(Player.EVENT_POSITION_DISCONTINUITY) ||
                     events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED))) broadcast()
                if (mutable.value.mode == GroupMode.RECEIVER && player.playbackState == Player.STATE_READY)
                    latest?.let { applyTimeline(it) }
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                message("Playback failed: " + (error.message ?: "unsupported audio"))
            }
        })
        main.post(tick)
    }

    private val tick = object : Runnable {
        override fun run() {
            refresh()
            val now = SystemClock.elapsedRealtime()
            if (mutable.value.mode == GroupMode.HOST && now - lastBroadcast >= 1000) broadcast()
            if (mutable.value.mode == GroupMode.RECEIVER) latest?.let { applyTimeline(it) }
            main.postDelayed(this, 250)
        }
    }
    private fun update(block: (PlayerState) -> PlayerState) { mutable.value = block(mutable.value) }
    private fun refresh() {
        if (!::player.isInitialized) return
        update { it.copy(playing = player.playWhenReady && player.playbackState != Player.STATE_ENDED,
            position = player.currentPosition.coerceAtLeast(0),
            duration = if (player.duration > 0) player.duration else 0) }
    }
    fun message(text: String) = update { it.copy(message = text) }
    fun clearMessage() = update { it.copy(message = null) }
    private fun keepAlive() { startService(Intent(this, PlaybackService::class.java)) }

    fun select(uri: Uri) {
        if (mutable.value.mode == GroupMode.RECEIVER || mutable.value.mode == GroupMode.JOINING) return
        if (mutable.value.mode == GroupMode.HOST) endGroup()
        val generation = ++loadGeneration
        update { it.copy(loading = true) }
        thread(name = "Kord import", isDaemon = true) {
            var temp: File? = null
            try {
                val name = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "Audio file"
                temp = File.createTempFile("kord-source-", ".audio", cacheDir)
                val target = temp
                contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().buffered().use { output ->
                        val buf = ByteArray(64 * 1024)
                        var total = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            total += n
                            require(total <= GroupTransport.MAX_FILE) { "Audio exceeds 512 MB" }
                            output.write(buf, 0, n)
                        }
                    }
                } ?: error("Cannot open audio file")
                require(target.length() > 0) { "Audio file is empty" }
                val metadata = android.media.MediaMetadataRetriever()
                var trackTitle = name
                var artist = ""
                try {
                    metadata.setDataSource(target.absolutePath)
                    trackTitle = metadata.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_TITLE)
                        ?.takeIf { it.isNotBlank() } ?: name
                    artist = metadata.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
                } catch (_: Exception) {
                } finally { metadata.release() }
                main.post {
                    if (generation != loadGeneration) { target.delete(); return@post }
                    player.stop(); player.clearMediaItems(); localFile?.delete()
                    localFile = target
                    localTitle = trackTitle
                    localArtist = artist
                    setFile(target, trackTitle, artist)
                    update { it.copy(loading = false) }
                }
            } catch (e: Exception) {
                temp?.delete()
                main.post {
                    if (generation == loadGeneration) {
                        update { it.copy(loading = false) }
                        message("Cannot open audio: " + (e.message ?: "file unavailable"))
                    }
                }
            }
        }
    }
    private fun setFile(file: File, title: String, artist: String) {
        val item = MediaItem.Builder().setUri(android.net.Uri.fromFile(file))
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(artist).build()).build()
        player.setMediaItem(item); player.prepare()
        update { it.copy(title = title, artist = artist, hasTrack = true, position = 0, duration = 0) }
    }
    fun toggle() {
        if (!mutable.value.hasTrack || mutable.value.mode in listOf(GroupMode.RECEIVER, GroupMode.JOINING)) return
        keepAlive()
        if (player.playWhenReady && player.playbackState != Player.STATE_ENDED) player.pause()
        else {
            if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            player.play()
        }
        refresh(); broadcast()
    }
    fun stopPlayback() {
        if (mutable.value.mode == GroupMode.RECEIVER) return
        player.pause(); player.seekTo(0); refresh(); broadcast()
    }
    fun seek(position: Long) {
        if (mutable.value.mode == GroupMode.RECEIVER) return
        player.seekTo(position.coerceIn(0, mutable.value.duration.coerceAtLeast(0)))
        refresh(); broadcast()
    }
    fun startHost() {
        val file = localFile ?: run { message("Choose an audio file before hosting."); return }
        endGroup()
        keepAlive()
        update { it.copy(mode = GroupMode.HOST, address = "") }
        transport = GroupTransport(this).also { it.host(file, mutable.value.title, mutable.value.artist) }
    }
    fun join(address: String) {
        if (address.isBlank()) { message("Enter the host address."); return }
        endGroup()
        player.pause()
        keepAlive()
        update { it.copy(mode = GroupMode.JOINING, address = address) }
        transport = GroupTransport(this).also { it.join(address.trim(), cacheDir) }
    }
    fun endGroup() {
        transport?.close(); transport = null
        connections.values.forEach { it.close() }; connections.clear()
        val wasReceiver = mutable.value.mode == GroupMode.RECEIVER || mutable.value.mode == GroupMode.JOINING
        latest = null
        if (wasReceiver) {
            player.stop(); player.clearMediaItems()
            receivedFile?.delete(); receivedFile = null
            localFile?.takeIf { it.exists() }?.let { setFile(it, localTitle, localArtist) }
                ?: update { it.copy(title = "No track selected", artist = "", hasTrack = false, duration = 0, position = 0) }
        }
        player.playbackParameters = PlaybackParameters.DEFAULT
        val host = mutable.value.peers.firstOrNull { it.id == 0 } ?: ListenerPeer(0, Build.MODEL)
        update { it.copy(mode = GroupMode.SOLO, address = "", peers = listOf(host)) }
    }
    private var localTitle = "Local audio"
    private var localArtist = ""
    fun volume(id: Int, value: Float) {
        if (mutable.value.mode == GroupMode.RECEIVER) return
        changePeer(id) { it.copy(volume = value.coerceIn(0f, 1f)) }
    }
    fun mute(id: Int) {
        if (mutable.value.mode == GroupMode.RECEIVER) return
        changePeer(id) { it.copy(muted = !it.muted) }
    }
    fun muteAll() {
        if (mutable.value.mode == GroupMode.RECEIVER) return
        val mute = !mutable.value.peers.all { it.muted }
        update { it.copy(peers = it.peers.map { p -> p.copy(muted = mute) }) }
        applyLocalVolume(); broadcast()
    }
    fun offset(id: Int, value: Int) {
        if (id == 0 || mutable.value.mode != GroupMode.HOST) return
        changePeer(id) { it.copy(offset = SyncMath.offset(value)) }
    }
    private fun changePeer(id: Int, change: (ListenerPeer) -> ListenerPeer) {
        update { it.copy(peers = it.peers.map { p -> if (p.id == id) change(p) else p }) }
        applyLocalVolume(); broadcast()
    }
    private fun applyLocalVolume() {
        mutable.value.peers.firstOrNull { it.id == 0 }?.let { player.volume = if (it.muted) 0f else it.volume }
    }
    fun disconnect(id: Int) { connections.remove(id)?.close(); peerLeft(id) }

    private fun broadcast() {
        if (mutable.value.mode != GroupMode.HOST || !::player.isInitialized) return
        val clock = SystemClock.elapsedRealtime()
        lastBroadcast = clock
        connections.forEach { (id, connection) ->
            val peer = mutable.value.peers.find { it.id == id } ?: return@forEach
            connection.send(GroupTransport.Timeline(clock, player.currentPosition.coerceAtLeast(0),
                player.isPlaying,
                peer.volume, peer.muted, peer.offset))
        }
    }
    override fun hosting(address: String) { update { it.copy(address = address) } }
    override fun peerJoined(peer: GroupTransport.Peer) {
        if (mutable.value.mode != GroupMode.HOST || connections.size >= 3) { peer.close(); return }
        connections[peer.id] = peer
        update { it.copy(peers = it.peers + ListenerPeer(peer.id, peer.name)) }
        broadcast()
    }
    override fun peerLeft(id: Int) {
        connections.remove(id)?.close()
        update { it.copy(peers = it.peers.filterNot { p -> p.id == id }) }
    }
    override fun receiverReady(file: File, name: String, artist: String, clockOffset: Long) {
        if (mutable.value.mode != GroupMode.JOINING) { file.delete(); return }
        receivedFile = file; this.clockOffset = clockOffset
        setFile(file, name, artist)
        update { it.copy(mode = GroupMode.RECEIVER,
            peers = listOf(ListenerPeer(0, "This phone · " + Build.MODEL))) }
    }
    override fun received(state: GroupTransport.Timeline) { latest = state; applyTimeline(state) }
    private fun applyTimeline(s: GroupTransport.Timeline) {
        if (applying || mutable.value.mode != GroupMode.RECEIVER) return
        applying = true
        try {
            val target = SyncMath.target(s.position, s.playing, SystemClock.elapsedRealtime() + clockOffset, s.clock, s.offset)
                .coerceIn(0, if (player.duration > 0) player.duration else Long.MAX_VALUE)
            val error = target - player.currentPosition
            if (kotlin.math.abs(error) > 180 || (!s.playing && kotlin.math.abs(error) > 30))
                player.seekTo(target)
            val speed = SyncMath.speed(error, s.playing)
            if (player.playbackParameters.speed != speed) player.playbackParameters = PlaybackParameters(speed)
            player.volume = if (s.muted) 0f else s.volume.coerceIn(0f, 1f)
            if (player.playWhenReady != s.playing) player.playWhenReady = s.playing
            update { it.copy(peers = listOf(ListenerPeer(0, "This phone · " + Build.MODEL, s.volume, s.muted, s.offset))) }
        } finally { applying = false }
    }
    override fun failed(message: String) { endGroup(); message(message) }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session
    override fun onDestroy() {
        main.removeCallbacks(tick)
        transport?.close(); connections.values.forEach { it.close() }
        session.release(); player.release()
        localFile?.delete(); receivedFile?.delete()
        super.onDestroy()
    }
    companion object { const val LOCAL_BIND = "app.kord.LOCAL_BIND" }
}
