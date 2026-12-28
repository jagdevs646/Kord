package app.kord

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ExternalTrack(
    val packageName: String = "", val appName: String = "", val title: String = "",
    val artist: String = "", val artwork: Bitmap? = null, val playing: Boolean = false,
    val canToggle: Boolean = false, val canNext: Boolean = false, val canPrevious: Boolean = false,
    val position: Long = 0, val duration: Long = 0, val updatedAt: Long = 0, val speed: Float = 0f,
    val canSeek: Boolean = false
) {
    fun positionAt(now: Long): Long {
        val elapsed = if (playing && updatedAt > 0) (now - updatedAt).coerceAtLeast(0) * speed else 0f
        val result = (position + elapsed.toLong()).coerceAtLeast(0)
        return if (duration > 0) result.coerceAtMost(duration) else result
    }
}

/** Reads only media session metadata and sends transport commands to the selected session. */
object ExternalMedia {
    private val mutable = MutableStateFlow<ExternalTrack?>(null)
    val state = mutable.asStateFlow()
    private var controller: MediaController? = null
    fun update(current: MediaController?, track: ExternalTrack?) {
        controller = current
        mutable.value = track
    }
    fun toggle() {
        val c = controller ?: return
        val track = mutable.value ?: return
        if (!track.canToggle) return
        runCatching { if (track.playing) c.transportControls.pause() else c.transportControls.play() }
    }
    fun next() {
        if (mutable.value?.canNext == true) runCatching { controller?.transportControls?.skipToNext() }
    }
    fun previous() {
        if (mutable.value?.canPrevious == true) runCatching { controller?.transportControls?.skipToPrevious() }
    }
    fun seek(position: Long) {
        val track = mutable.value ?: return
        if (track.canSeek && track.duration > 0)
            runCatching { controller?.transportControls?.seekTo(position.coerceIn(0, track.duration)) }
    }
    fun accessGranted(context: Context) =
        context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
}

class ExternalMediaListener : NotificationListenerService() {
    private val main = Handler(Looper.getMainLooper())
    private val manager get() = getSystemService(MediaSessionManager::class.java)
    private val callbacks = mutableMapOf<MediaController, MediaController.Callback>()
    private var active = false
    private val sessions = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        if (active) observe(controllers.orEmpty())
    }
    override fun onListenerConnected() {
        super.onListenerConnected()
        active = true
        val component = ComponentName(this, ExternalMediaListener::class.java)
        try {
            manager.addOnActiveSessionsChangedListener(sessions, component, main)
            observe(manager.getActiveSessions(component))
        } catch (_: SecurityException) { clear() }
    }
    private fun observe(controllers: List<MediaController>) {
        callbacks.forEach { (c, callback) -> runCatching { c.unregisterCallback(callback) } }
        callbacks.clear()
        controllers.forEach { c ->
            val callback = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) = publish(controllers)
                override fun onMetadataChanged(metadata: MediaMetadata?) = publish(controllers)
                override fun onSessionDestroyed() {
                    val component = ComponentName(this@ExternalMediaListener, ExternalMediaListener::class.java)
                    runCatching { observe(manager.getActiveSessions(component)) }
                }
            }
            runCatching { c.registerCallback(callback, main); callbacks[c] = callback }
        }
        publish(controllers)
    }
    private fun publish(controllers: List<MediaController>) {
        if (!active) return
        val current = controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_BUFFERING }
            ?: controllers.firstOrNull { it.metadata != null } ?: controllers.firstOrNull()
        if (current == null) {
            ExternalMedia.update(null, null); ControlNotification.refresh(this); return
        }
        val state = current.playbackState
        val metadata = current.metadata
        val actions = state?.actions ?: 0L
        val playing = state?.state == PlaybackState.STATE_PLAYING || state?.state == PlaybackState.STATE_BUFFERING
        val toggle = if (playing) actions and (PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE) != 0L
            else actions and (PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PLAY_PAUSE) != 0L
        val app = when (current.packageName) {
            "com.spotify.music" -> "Spotify"
            "com.google.android.apps.youtube.music" -> "YouTube Music"
            else -> runCatching {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(current.packageName, 0)).toString()
            }.getOrDefault(current.packageName)
        }
        val art = runCatching {
            metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        }.getOrNull()?.let { bitmap ->
            if (bitmap.width > 256 || bitmap.height > 256) {
                val scale = 256f / maxOf(bitmap.width, bitmap.height)
                Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1), true)
            } else bitmap
        }
        val track = ExternalTrack(current.packageName, app,
            metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
            metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(), art, playing, toggle,
            actions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L,
            actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L,
            state?.position?.coerceAtLeast(0) ?: 0,
            metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0) ?: 0,
            state?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime(), state?.playbackSpeed ?: 0f,
            actions and PlaybackState.ACTION_SEEK_TO != 0L)
        ExternalMedia.update(current, track)
        ControlNotification.refresh(this)
    }
    private fun clear() {
        active = false
        runCatching { manager.removeOnActiveSessionsChangedListener(sessions) }
        callbacks.forEach { (c, cb) -> runCatching { c.unregisterCallback(cb) } }
        callbacks.clear()
        ExternalMedia.update(null, null)
        ControlNotification.cancel(this)
    }
    override fun onListenerDisconnected() { clear(); super.onListenerDisconnected() }
    override fun onDestroy() { clear(); super.onDestroy() }
}

object ControlNotification {
    private const val CHANNEL = "external_controls"
    private const val ID = 204
    private const val TOGGLE = "app.kord.TOGGLE_EXTERNAL"
    private const val NEXT = "app.kord.NEXT_EXTERNAL"
    private const val PREVIOUS = "app.kord.PREVIOUS_EXTERNAL"
    fun enabled(context: Context) = context.getSharedPreferences("kord", Context.MODE_PRIVATE)
        .getBoolean("controls_notification", false)
    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences("kord", Context.MODE_PRIVATE).edit()
            .putBoolean("controls_notification", enabled).apply()
        refresh(context)
    }
    fun cancel(context: Context) { context.getSystemService(NotificationManager::class.java).cancel(ID) }
    fun refresh(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val track = ExternalMedia.state.value
        if (!enabled(context) || track == null || !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            cancel(context); return
        }
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Media controls", NotificationManager.IMPORTANCE_LOW))
        fun action(name: String, label: String, id: Int): Notification.Action {
            val intent = Intent(context, MediaActionReceiver::class.java).setAction(name)
            val pi = PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            return Notification.Action.Builder(null, label, pi).build()
        }
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_tile).setContentTitle(track.title.ifBlank { track.appName })
            .setContentText(listOf(track.appName, track.artist).filter { it.isNotBlank() }.joinToString(" · "))
            .setContentIntent(open).setOnlyAlertOnce(true).setShowWhen(false)
        track.artwork?.let { builder.setLargeIcon(it) }
        if (track.canPrevious) builder.addAction(action(PREVIOUS, "Previous", 1))
        if (track.canToggle) builder.addAction(action(TOGGLE, if (track.playing) "Pause" else "Play", 2))
        if (track.canNext) builder.addAction(action(NEXT, "Next", 3))
        runCatching { manager.notify(ID, builder.build()) }
    }
    fun dispatch(action: String?) {
        when (action) { TOGGLE -> ExternalMedia.toggle(); NEXT -> ExternalMedia.next(); PREVIOUS -> ExternalMedia.previous() }
    }
}
class MediaActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) { ControlNotification.dispatch(intent.action) }
}
