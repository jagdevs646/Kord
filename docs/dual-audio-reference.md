# Dual Audio reference

The [Dual Audio project](https://github.com/CocoCopi/dualaudio) describes a capability aware approach to sharing audio on one phone. Its Bluetooth controller observes paired devices and profile states; its picker shows device connection status; its output action opens the system switcher; and it includes an audible check and a diagnostic report.

Kord implements these ideas independently:

| Reference feature | Kord behavior |
| --- | --- |
| Bluetooth device list | Public A2DP and LE Audio profile state, discovery, pairing and system settings. |
| System output switcher | On Android 14+, opens `MediaRouter2.showSystemOutputSwitcher()` when available. Older versions or failures open Bluetooth settings. |
| Capability display | Reports Android version dependent LE broadcast support and the audio outputs Android lists. |
| Test tone | Plays a short media stream beep on the phone so the listener can check the selected output. Pause playback first. |
| Diagnostics | Copies phone, Android, Bluetooth and group status to the clipboard for troubleshooting. |

The reference also describes an optional privileged routing path. Kord does not use it: the project requirements exclude private APIs and unsupported routing. The system switcher may offer multiple outputs only on compatible phones; Kord's network group remains the fallback.

The reference is GPL-3.0. Kord's implementation uses public Android APIs and does not incorporate its source code.

Platform reference: [MediaRouter2](https://developer.android.com/reference/android/media/MediaRouter2).
