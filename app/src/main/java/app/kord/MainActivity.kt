package app.kord

import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.*
import android.net.Uri
import android.media.MediaRouter2
import android.media.AudioManager
import android.media.AudioDeviceInfo
import android.media.AudioDeviceCallback
import android.os.Build
import android.widget.Toast
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.view.WindowCompat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private lateinit var bluetooth: BluetoothDeviceManager
    private val audioCheck = AudioCheckTone()
    private var audioRevision by mutableIntStateOf(0)
    private val audioCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) { audioRevision++ }
        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) { audioRevision++ }
    }
    private var service by mutableStateOf<PlaybackService?>(null)
    private var pending by mutableStateOf<Uri?>(null)
    private var theme by mutableStateOf("System")
    private var onboarded by mutableStateOf(false)
    private val prefs by lazy { getSharedPreferences("kord", MODE_PRIVATE) }
    private var bound = false
    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: android.os.IBinder) {
            service = (binder as? PlaybackService.LocalBinder)?.service
        }
        override fun onServiceDisconnected(name: ComponentName) { service = null }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bluetooth = BluetoothDeviceManager(applicationContext)
        theme = prefs.getString("theme", "System") ?: "System"
        onboarded = prefs.getBoolean("onboarded", false)
        pending = savedInstanceState?.getString("pending")?.let(Uri::parse)
        setContent {
            val dark = when (theme) {
                "Dark" -> true
                "Light" -> false
                else -> isSystemInDarkTheme()
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            val svc = service
            val player = svc?.state?.collectAsState()?.value ?: PlayerState()
            val bt by bluetooth.state.collectAsState()
            val capabilities = remember(bt, audioRevision) { AudioRoutingManager(this).capabilities(bt.permitted) }
            LaunchedEffect(svc, pending) {
                val uri = pending
                if (svc != null && uri != null) { pending = null; svc.select(uri) }
            }
            val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) pending = uri
            }
            val enable = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                bluetooth.start()
                if (it.resultCode == Activity.RESULT_OK) bluetooth.scan()
            }
            fun scan() {
                if (!bluetooth.state.value.enabled) {
                    runCatching { enable.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }
                        .onFailure { svc?.message("Bluetooth is unavailable on this device.") }
                } else if (!bluetooth.scan()) svc?.message("Bluetooth discovery could not start.")
            }
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
                bluetooth.start()
                if (bluetooth.allowed()) scan()
                else svc?.message("Bluetooth permission is required to scan. You can enable it in app settings.")
            }
            KordTheme(theme) {
                KordApp(player, bt, svc, onboarded, theme,
                    onWelcome = { onboarded = true; prefs.edit().putBoolean("onboarded", true).apply() },
                    onTheme = { theme = it; prefs.edit().putString("theme", it).apply() },
                    onPick = { picker.launch(arrayOf("audio/*")) },
                    onScan = { if (bluetooth.allowed()) { bluetooth.start(); scan() }
                        else permission.launch(bluetooth.permissions()) },
                    onPair = { device ->
                        if (!bluetooth.pair(device)) svc?.message("Pairing could not start. Open Bluetooth settings to pair.")
                    },
                    onBluetoothSettings = { runCatching { startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) } },
                    onAppSettings = { runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + packageName))) } },
                    capabilities = capabilities,
                    onOutput = {
                        val shown = if (Build.VERSION.SDK_INT >= 34) runCatching {
                            MediaRouter2.getInstance(this).showSystemOutputSwitcher()
                        }.getOrDefault(false) else false
                        if (!shown) runCatching { startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                    },
                    onTone = {
                        if (!audioCheck.play()) svc?.message("The test tone could not be played.")
                    },
                    onDiagnostics = {
                        val report = buildString {
                            appendLine("Kord audio diagnostics")
                            appendLine("Phone: " + Build.MANUFACTURER + " " + Build.MODEL)
                            appendLine("Android: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")")
                            appendLine("Bluetooth permission: " + bt.permitted)
                            appendLine("Bluetooth enabled: " + bt.enabled)
                            appendLine("Connected audio profiles: " + bt.connected.joinToString { it.name }.ifEmpty { "None" })
                            appendLine("Audio outputs: " + capabilities.connectedOutputs.joinToString().ifEmpty { "None reported" })
                            appendLine("LE broadcast: " + capabilities.leBroadcast)
                            appendLine("Group: " + player.mode + ", " + player.peers.size + "/4")
                        }
                        val clipboard = getSystemService(ClipboardManager::class.java)
                        clipboard.setPrimaryClip(ClipData.newPlainText("Kord diagnostics", report))
                        Toast.makeText(this, "Diagnostics copied", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
    override fun onStart() {
        super.onStart()
        bound = bindService(Intent(this, PlaybackService::class.java).setAction(PlaybackService.LOCAL_BIND),
            connection, Context.BIND_AUTO_CREATE)
        bluetooth.start()
        getSystemService(AudioManager::class.java).registerAudioDeviceCallback(audioCallback, null)
    }
    override fun onResume() { super.onResume(); bluetooth.start(); audioRevision++ }
    override fun onStop() {
        audioCheck.stop()
        getSystemService(AudioManager::class.java).unregisterAudioDeviceCallback(audioCallback)
        if (bound) { unbindService(connection); bound = false }
        service = null; bluetooth.stop()
        super.onStop()
    }
    override fun onSaveInstanceState(outState: Bundle) {
        pending?.let { outState.putString("pending", it.toString()) }
        super.onSaveInstanceState(outState)
    }
}
