package app.kord

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioDevice(val address: String, val name: String, val status: String, val bonded: Boolean)
data class BluetoothState(val permitted: Boolean = false, val enabled: Boolean = false,
                          val scanning: Boolean = false, val devices: List<AudioDevice> = emptyList(),
                          val connected: List<AudioDevice> = emptyList())

/** Discovery and pairing use public APIs. Audio profile connection and routing remain system controlled. */
@SuppressLint("MissingPermission")
class BluetoothDeviceManager(private val context: Context) {
    private val adapter get() = context.getSystemService(BluetoothManager::class.java)?.adapter
    private val mutable = MutableStateFlow(BluetoothState())
    val state = mutable.asStateFlow()
    private val found = linkedMapOf<String, BluetoothDevice>()
    private val profiles = mutableMapOf<Int, BluetoothProfile>()
    private val requested = mutableSetOf<Int>()
    private var registered = false
    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (!registered) {
                runCatching { adapter?.closeProfileProxy(profile, proxy) }
                return
            }
            profiles[profile] = proxy; refresh()
        }
        override fun onServiceDisconnected(profile: Int) {
            profiles.remove(profile); requested.remove(profile); refresh()
        }
    }
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val device = if (Build.VERSION.SDK_INT >= 33)
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            else @Suppress("DEPRECATION") intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
            when (intent.action) {
                BluetoothDevice.ACTION_FOUND -> if (device != null) found[device.address] = device
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
                        BluetoothAdapter.STATE_ON -> requestProfiles()
                        BluetoothAdapter.STATE_OFF -> closeProfiles()
                    }
                }
            }
            refresh()
        }
    }
    fun permissions(): Array<String> = if (Build.VERSION.SDK_INT >= 31)
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)

    fun allowed() = permissions().all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    fun start() {
        if (!allowed()) { refresh(); return }
        if (!registered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
                if (Build.VERSION.SDK_INT >= 33) addAction("android.bluetooth.action.LE_AUDIO_CONNECTION_STATE_CHANGED")
            }
            if (Build.VERSION.SDK_INT >= 33) context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            else @Suppress("DEPRECATION") context.registerReceiver(receiver, filter)
            registered = true
        }
        requestProfiles()
        refresh()
    }
    private fun requestProfiles() {
        if (!registered || !allowed() || adapter?.isEnabled != true) return
        val ids = mutableListOf(BluetoothProfile.A2DP)
        if (Build.VERSION.SDK_INT >= 33) ids += BluetoothProfile.LE_AUDIO
        ids.filterNot { it in requested }.forEach { id ->
            if (runCatching { adapter?.getProfileProxy(context, profileListener, id) == true }.getOrDefault(false))
                requested += id
        }
    }
    private fun closeProfiles() {
        profiles.forEach { (id, proxy) -> runCatching { adapter?.closeProfileProxy(id, proxy) } }
        profiles.clear(); requested.clear()
    }
    fun refresh() {
        val a = adapter
        if (!allowed() || a == null) { mutable.value = BluetoothState(permitted = allowed()); return }
        try {
            val enabled = a.isEnabled
            if (!enabled) { mutable.value = BluetoothState(permitted = true); return }
            val connected = profiles.values.flatMap { it.connectedDevices }.distinctBy { it.address }
            fun item(d: BluetoothDevice, status: String) = AudioDevice(d.address,
                (if (Build.VERSION.SDK_INT >= 30) runCatching { d.alias }.getOrNull() else null)
                    ?.takeIf { it.isNotBlank() } ?: d.name ?: "Bluetooth device", status, d.bondState == BluetoothDevice.BOND_BONDED)
            fun isAudioCandidate(d: BluetoothDevice): Boolean {
                val major = d.bluetoothClass?.majorDeviceClass
                return major == null || major == BluetoothClass.Device.Major.AUDIO_VIDEO ||
                    major == BluetoothClass.Device.Major.UNCATEGORIZED
            }
            val active = connected.map { item(it, "Connected in Android") }
            val activeIds = active.map { it.address }.toSet()
            val saved = a.bondedDevices.orEmpty()
            val available = (found.values + saved).distinctBy { it.address }.filter { isAudioCandidate(it) }.filterNot { it.address in activeIds }
                .map { d -> item(d, when (d.bondState) {
                    BluetoothDevice.BOND_BONDING -> "Pairing"
                    BluetoothDevice.BOND_BONDED -> "Saved · Manage in Android"
                    else -> "Nearby · Ready to pair"
                }) }
            mutable.value = BluetoothState(true, true, a.isDiscovering, available, active)
        } catch (_: SecurityException) { mutable.value = BluetoothState() }
    }
    fun scan(): Boolean {
        if (!allowed() || adapter?.isEnabled != true) return false
        return try {
            found.clear()
            adapter?.cancelDiscovery()
            val started = adapter?.startDiscovery() == true
            refresh(); started
        } catch (_: SecurityException) { false }
    }
    fun pair(device: AudioDevice): Boolean = try {
        allowed() && adapter?.getRemoteDevice(device.address)?.createBond() == true
    } catch (_: Exception) { false }
    fun stop() {
        if (registered) {
            registered = false
            if (allowed()) {
                runCatching { adapter?.cancelDiscovery() }
                closeProfiles()
            }
            runCatching { context.unregisterReceiver(receiver) }
            profiles.clear(); requested.clear()
        }
    }
}
