package app.kord

import android.app.StatusBarManager
import android.bluetooth.BluetoothAdapter
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRouter2
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var bluetooth: BluetoothDeviceManager
    private lateinit var phoneAudio: PhoneAudio
    private var revision by mutableIntStateOf(0)
    private var screenActive by mutableStateOf(false)
    private var mediaAccess by mutableStateOf(false)
    private var notifications by mutableStateOf(false)
    private var theme by mutableStateOf("System")
    private var selection by mutableStateOf(setOf<String>())
    private var quickRequest by mutableIntStateOf(0)
    private val prefs by lazy { getSharedPreferences("kord", MODE_PRIVATE) }
    private val audioCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) { revision++ }
        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) { revision++ }
    }
    private fun toast(text: String) { Toast.makeText(this, text, Toast.LENGTH_SHORT).show() }
    private fun openSettings(intent: Intent) {
        if (runCatching { startActivity(intent) }.isFailure) toast("Settings are unavailable on this phone.")
    }
    private fun output() {
        val shown = if (Build.VERSION.SDK_INT >= 34) runCatching {
            MediaRouter2.getInstance(this).showSystemOutputSwitcher()
        }.getOrDefault(false) else false
        if (!shown) openSettings(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    }
    private fun refreshAccess() {
        mediaAccess = ExternalMedia.accessGranted(this)
        notifications = ControlNotification.enabled(this) &&
            androidx.core.app.NotificationManagerCompat.from(this).areNotificationsEnabled()
        bluetooth.refresh()
        phoneAudio.refresh()
        revision++
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bluetooth = BluetoothDeviceManager(applicationContext)
        phoneAudio = PhoneAudio(applicationContext)
        theme = prefs.getString("theme", "System") ?: "System"
        selection = prefs.getStringSet("device_checklist", emptySet()).orEmpty().toSet()
        if (intent.action == QUICK_CONTROLS) quickRequest++
        setContent {
            val dark = when (theme) { "Dark" -> true; "Light" -> false; else -> isSystemInDarkTheme() }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark
                }
            }
            val bt by bluetooth.state.collectAsState()
            val volume by phoneAudio.state.collectAsState()
            val track by ExternalMedia.state.collectAsState()
            val capabilities = remember(bt, revision) { AudioRoutingManager(this).capabilities(bt.permitted) }
            LaunchedEffect(screenActive) {
                while (screenActive) { phoneAudio.refresh(); delay(750) }
            }
            val enable = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                bluetooth.start()
                if (it.resultCode == RESULT_OK && !bluetooth.scan()) toast("Bluetooth scan could not start.")
            }
            fun scan() {
                if (!bluetooth.state.value.enabled) {
                    runCatching { enable.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }
                        .onFailure { toast("Bluetooth is unavailable.") }
                } else if (!bluetooth.scan()) toast("Bluetooth scan could not start.")
            }
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
                bluetooth.start()
                if (bluetooth.allowed()) scan() else toast("Allow Nearby devices in app settings to scan.")
            }
            val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                if (granted) { ControlNotification.setEnabled(this, true); notifications = true }
                else toast("Notifications are disabled. You can enable them in app settings.")
            }
            KordTheme(theme) {
                KordApp(bt=bt, capabilities=capabilities, track=track, volume=volume, selection=selection,
                    mediaAccess=mediaAccess, notifications=notifications, theme=theme, quickRequest=quickRequest,
                    onTheme={ theme=it; prefs.edit().putString("theme", it).apply() },
                    onScan={ if (bluetooth.allowed()) { bluetooth.start(); scan() }
                        else permission.launch(bluetooth.permissions()) },
                    onPair={ if (!bluetooth.pair(it)) toast("Pairing could not start. Use Bluetooth settings.") },
                    onBluetooth={ openSettings(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) },
                    onOutput={ output() },
                    onAppSettings={ openSettings(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + packageName))) },
                    onDeveloperSettings={ openSettings(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) },
                    onMediaAccess={ openSettings(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                    onNotification={
                        if (notifications) { ControlNotification.setEnabled(this, false); notifications = false }
                        else if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                            notifyPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        else { ControlNotification.setEnabled(this, true); notifications = true }
                    },
                    onSelect={ address ->
                        val next = DeviceChecklist.toggle(selection, address)
                        if (next == selection && address !in selection) toast("Choose up to 4 devices.")
                        selection = next; prefs.edit().putStringSet("device_checklist", next).apply()
                    },
                    onVolume={ if (!phoneAudio.set(it)) toast("Media volume is controlled by this device.") },
                    onQuiet={ if (!phoneAudio.toggleQuiet()) toast("Media volume is controlled by this device.") },
                    onOpenMusic={ openMusic(it) },
                    onToggle={ ExternalMedia.toggle() }, onNext={ ExternalMedia.next() }, onPrevious={ ExternalMedia.previous() },
                    onSeek={ ExternalMedia.seek(it) },
                    onAddTile={ addTile() }, onDiagnostics={ diagnostics(bt, capabilities) })
            }
        }
    }
    private fun openMusic(pkg: String) {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
        if (intent == null) toast("This music app is not installed.") else runCatching { startActivity(intent) }
            .onFailure { toast("Could not open the music app.") }
    }
    private fun addTile() {
        if (Build.VERSION.SDK_INT >= 33) {
            getSystemService(StatusBarManager::class.java).requestAddTileService(
                ComponentName(this, KordTileService::class.java), "Kord Audio",
                Icon.createWithResource(this, R.drawable.ic_tile), mainExecutor
            ) { result ->
                if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED)
                    toast("You can add Kord Audio from Quick Settings edit.")
            }
        } else toast("Open Quick Settings, tap Edit, and add Kord Audio.")
    }
    private fun diagnostics(bt: BluetoothState, cap: RoutingCapabilities) {
        val report = buildString {
            appendLine("Kord audio diagnostics")
            appendLine("Phone: " + Build.MANUFACTURER + " " + Build.MODEL)
            appendLine("Android: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")")
            appendLine("Bluetooth permission: " + bt.permitted + "; enabled: " + bt.enabled)
            appendLine("Connected profiles: " + bt.connected.joinToString { it.name }.ifEmpty { "None" })
            appendLine("Reported audio outputs: " + cap.connectedOutputs.joinToString().ifEmpty { "None" })
            appendLine("LE broadcast: " + cap.leBroadcast)
            appendLine("Media access: " + mediaAccess)
        }
        getSystemService(android.content.ClipboardManager::class.java)
            .setPrimaryClip(android.content.ClipData.newPlainText("Kord diagnostics", report))
        toast("Diagnostics copied")
    }
    override fun onStart() {
        super.onStart(); screenActive = true; bluetooth.start()
        getSystemService(AudioManager::class.java).registerAudioDeviceCallback(audioCallback, null)
    }
    override fun onResume() { super.onResume(); bluetooth.start(); refreshAccess() }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent); setIntent(intent)
        if (intent.action == QUICK_CONTROLS) quickRequest++
    }
    override fun onStop() {
        screenActive = false
        getSystemService(AudioManager::class.java).unregisterAudioDeviceCallback(audioCallback)
        bluetooth.stop(); super.onStop()
    }
    companion object { const val QUICK_CONTROLS = "app.kord.QUICK_CONTROLS" }
}
