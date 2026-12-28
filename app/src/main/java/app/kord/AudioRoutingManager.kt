package app.kord

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothStatusCodes
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build

data class RoutingCapabilities(val bluetoothPresent: Boolean, val leBroadcast: String,
                               val connectedOutputs: List<String>)

/** Reports public platform capabilities; Android owns media routing and OEM sharing controls. */
class AudioRoutingManager(private val context: Context) {
    @SuppressLint("MissingPermission")
    fun capabilities(bluetoothAllowed: Boolean): RoutingCapabilities {
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        val le = when {
            adapter == null -> "Unavailable"
            Build.VERSION.SDK_INT < 33 -> "Not reported on this Android version"
            !bluetoothAllowed -> "Permission required"
            else -> try {
                when (adapter.isLeAudioBroadcastSourceSupported()) {
                    BluetoothStatusCodes.FEATURE_SUPPORTED -> "Supported by phone"
                    BluetoothStatusCodes.FEATURE_NOT_SUPPORTED -> "Not supported"
                    else -> "Unknown"
                }
            } catch (_: Exception) { "Unknown" }
        }
        val outputs = context.getSystemService(AudioManager::class.java)
            .getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .filter { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER }
            .map { it.productName.toString() }.distinct()
        return RoutingCapabilities(adapter != null, le, outputs)
    }
}
