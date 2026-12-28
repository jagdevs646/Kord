# Architecture and compatibility

Kord runs on one phone alongside the user's music app. Android owns media playback and Bluetooth routing. Kord does not play files, copy audio between phones, capture another app's audio, or promise simultaneous outputs.

- `BluetoothDeviceManager` observes public Bluetooth discovery, bonding and A2DP/LE Audio profile state. Android handles pairing and connection choices. Android 12+ uses Nearby devices permissions; older versions require location permission for discovery.
- `AudioRoutingManager` reports audio outputs and the public LE broadcast capability when available. It does not start broadcasts.
- `MainActivity` opens the system output switcher on Android 14+ when available, otherwise Bluetooth settings. The system decides what the switcher displays. The music app's media notification is another way to open its output panel.
- `ExternalMediaListener` uses user enabled notification access to observe active media sessions and their metadata, then sends supported transport commands. It does not inspect notification contents. Apps may not expose metadata or controls.
- `PhoneAudio` controls the phone's media stream volume, affecting all apps using it. Quiet mode restores the prior volume where possible.
- `KordTileService` opens the quick controls screen from Android Quick Settings. An optional notification offers supported media transport actions.
- `DeviceChecklist` stores up to four addresses as a setup checklist. It does not select active audio routes.

## Limits

A connected Bluetooth profile is not proof that a headset is receiving audio. Multi-output playback depends on the phone, OS and headsets. Standard public APIs do not let Kord force another app's stream to arbitrary A2DP devices or set independent hardware volume for each. Audio playback capture requires user consent and the source app can disallow it; Kord does not use capture.

## References

- [Android media routing](https://developer.android.com/media/routing)
- [AudioRouting](https://developer.android.com/reference/android/media/AudioRouting)
- [MediaRouter2](https://developer.android.com/reference/android/media/MediaRouter2)
- [Playback capture restrictions](https://developer.android.com/media/platform/av-capture)
- [Bluetooth permissions](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions)
- [Quick Settings tiles](https://developer.android.com/develop/ui/views/quicksettings-tiles)
- [Xiaomi Redmi 13C Bluetooth pairing](https://www.mi.com/uk/support/faq/details/KA-497434/)
- [Xiaomi Redmi 13C developer options](https://www.mi.com/my/support/faq/details/KA-497657/)
