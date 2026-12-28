# Kord

Kord is an Android companion for Bluetooth media output. Play music in Spotify, YouTube Music or another app on the same phone. Kord helps you pair headphones, inspect connected devices, open Android's output selector and use optional media controls.

## Install and use

Download [Kord-debug.apk](artifacts/Kord-debug.apk) and open it on an Android 8 or newer phone. Android may ask you to allow installation from the app you used to download it. This is a debug build.

1. Open **Setup guide** and allow Nearby devices when prompted. On Android 8–11, discovery may also require Location permission and Location enabled.
2. Turn on Bluetooth, put each headset in pairing mode and pair it in **Pair devices** or Android Bluetooth settings.
3. Start playback in Spotify or YouTube Music. Open the Android media output panel from the music notification or use Kord's output button where supported. Select the outputs offered by your phone.
4. Optionally enable Kord under Android **Notification access** to show media session information and transport controls. Enable Kord's notification in Settings if you want its controls in the notification shade.
5. On Redmi/Xiaomi, check **Settings → Bluetooth** or hold the Bluetooth tile in Control center. For app permissions use **Settings → Apps → Manage apps → Kord → App permissions**. Menu names vary by MIUI/HyperOS version.

Developer options are not needed for audio sharing. If troubleshooting requires opening them, on Redmi go to **Settings → About phone**, tap **OS version** or **MIUI version** seven times, then open **Settings → Additional settings → Developer options**. See [Xiaomi's Redmi guide](https://www.mi.com/my/support/faq/details/KA-497657/).

**Compatibility:** Android and the phone manufacturer determine whether multiple Bluetooth audio outputs can play simultaneously. Kord cannot force four ordinary Bluetooth headsets to receive another app's audio. If the system only offers one output, Kord cannot add multi-output support. The device checklist is for setup only; it does not route audio.

## Features

- Live Bluetooth discovery, pairing and connection status; system Bluetooth settings.
- System output selector on Android 14+ when available, with Bluetooth settings fallback.
- Optional media session controls for apps that expose a session; no audio capture or file selection.
- Quick controls, phone media volume and quiet mode, optional notification and Android Quick Settings tile.
- Setup guide, troubleshooting diagnostics and light, dark and system themes.

## Build

Install JDK 17 and Android SDK Platform 35, then run:

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

On Windows use `gradlew.bat`. The second command requires a device or emulator. The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. See [architecture](docs/architecture.md), [reference comparison](docs/dual-audio-reference.md) and [validation](docs/validation.md).

The original brief is preserved in [ProjectPrompt.md](docs/ProjectPrompt.md); the current single-phone architecture follows the revised requirements above.
