# Kord

Kord is a native Android listening app. A host shares a local audio file with up to three receiver phones on the same network. Each phone can use its own Bluetooth headphones or speaker.

## Get started

1. Install Android Studio with JDK 17 and Android SDK Platform 35. Open this directory and sync Gradle.
2. Connect a phone running Android 8.0 (API 26) or later. Run the `app` configuration, or build with `./gradlew :app:assembleDebug` (`gradlew.bat` on Windows).
3. Pair headphones in Android Bluetooth settings. Kord can discover devices and open the system pairing controls.
4. On the host, choose audio, open **Group**, and create a group. Share the displayed local address with the other phones.
5. On each receiver, open **Group**, enter the host address, and join. The file is copied before the receiver starts. The host controls playback, volume, mute and receiver offsets.

If audio output is not working, open **Pair devices**, use **Open output selector**, and play the test tone after pausing playback. **Copy diagnostics** collects the phone and Bluetooth status for troubleshooting. If the system offers only one output, use a Kord group with another phone.

Use a trusted local network that allows devices to reach each other on TCP port 45831. Network isolation, VPNs or a different subnet can prevent joining. The host must stay available during the session.

## Features

- Local file playback with play, pause, seek and stop; Media3 media controls and background playback.
- Live Bluetooth discovery and pairing, a system output selector where available, a test tone and copyable diagnostics.
- System settings for connecting and disconnecting audio outputs.
- Up to four listening phones, including the host. Per-phone app volume and mute, mute all, and receiver offsets from −100 to +100 ms in 5 ms steps.
- Light, dark and system themes; onboarding, settings and connection help.
- Native Compose screens based on the supplied design references in `docs/design`.

## Build and validation

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

An installable debug build is included at [artifacts/Kord-debug.apk](artifacts/Kord-debug.apk). The debug APK is also generated at `app/build/outputs/apk/debug/app-debug.apk`. Android Studio can also install it on a connected phone. UI tests require an emulator or device. See [architecture and compatibility](docs/architecture.md), [Dual Audio feature comparison](docs/dual-audio-reference.md), and [validation](docs/validation.md).

## Limits

Android controls Bluetooth media routing. Kord cannot force arbitrary A2DP headsets to play simultaneously or set their hardware volumes independently. Group controls affect each phone's Kord player. Device battery, codec and end to end Bluetooth latency are not displayed when the platform does not expose them. System audio capture and streaming services are not supported. Only user selected local audio is shared, up to 512 MB per file.
