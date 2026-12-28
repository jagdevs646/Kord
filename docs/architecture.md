# Architecture and compatibility

## Decision

Standard Android media routing is controlled by the platform and device manufacturer. `AudioRouting.setPreferredDevice` expresses a preference and does not guarantee a route. Some phones provide dual audio or LE Audio sharing in their own system UI; support depends on the phone and headsets. Kord reports the public LE broadcast source capability on API 33+ when Bluetooth permission is available, but does not initiate a broadcast or claim that any connected device is playing.

The implemented group mode uses one Android host and up to three Android receivers. Each phone plays through its own system media route. This works without private APIs and gives each listener a separate player and volume. Pairing is initiated through public Bluetooth APIs; saved audio devices are connected or disconnected in Android settings.

## Components

- `AudioRoutingManager` reports Bluetooth outputs and public LE capability.
- `BluetoothDeviceManager` observes adapter, discovery, bond and audio profile state. Android 12+ requires nearby device permissions; older versions require location permission for discovery.
- `PlaybackService` owns ExoPlayer, the MediaSession, group state and foreground playback. UI binds locally and observes a StateFlow.
- `GroupTransport` transfers the original selected file over the local network, then sends timestamped playback state. Receivers decode the original file locally. This avoids a continuous transcoding pipeline and permits seeking without a network round trip.
- `SyncMath` estimates clock offset from the lowest round trip of five samples. Receivers compare the host timeline with local playback, seek for larger errors and adjust speed slightly for smaller drift. Host updates are sent every second and on control changes.

Positive offsets delay a receiver relative to the host timeline; negative offsets advance it. The host is the reference and has no adjustable offset. These are user adjustments, not measured Bluetooth latency. Playback scheduling and audio output latency vary by device. Kord does not claim a measured synchronization accuracy.

## Operation and limitations

The selected file is copied into app cache, then transferred once to each receiver. A joining phone needs enough free space for the file and waits for the copy to finish. File changes end the group. A disconnected receiver can join again; remaining listeners continue. TCP provides ordered delivery; this implementation does not stream live frames or provide live system audio capture. Audio formats depend on the platform decoders available on each phone. The local network must allow peer connections. The session uses a fixed TCP port, so only one host per phone can listen on that port.

Background playback uses Media3's media playback foreground service and notification. Android may stop an idle or terminated process; a terminated session must be created again. Battery and codec information are not reliably available through public APIs on all devices. Headset volume and route remain controlled by Android.

## Platform references

- [AudioRouting](https://developer.android.com/reference/android/media/AudioRouting)
- [Bluetooth LE Audio](https://developer.android.com/develop/connectivity/bluetooth/ble-audio/overview)
- [Bluetooth permissions](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions)
- [Media3 background playback](https://developer.android.com/media/media3/session/background-playback)
- [Audio capture restrictions](https://developer.android.com/media/platform/av-capture)

## Android versions

| Version | Behavior |
| --- | --- |
| Android 8–11 (API 26–30) | Local playback and groups; Bluetooth discovery requires location permission and may require Location to be enabled. |
| Android 12–12L (API 31–32) | Bluetooth discovery and device access use Nearby devices permissions. |
| Android 13+ (API 33+) | The app can report the phone's LE broadcast source capability when permission is granted. |
| Android 14+ (API 34+) | Media3 playback uses the declared media playback foreground service type. |

Bluetooth compatibility depends on the phone, headset and Android build. No specific headset model is certified. Each receiver must be able to decode the selected file and reach the host on the local network.
