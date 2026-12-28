# Validation

## Automated coverage

`SyncMathTest` covers clock estimation, timeline targets, drift correction and offset bounds. `NavigationTest` covers navigation to pairing and group screens. `PlaybackServiceTest` exercises local playback, seeking and mute with a generated test tone. `GroupTransportTest` checks file transfer and timeline messages over a local connection. Run the commands in the README to build and execute them.

## Results

The debug APK built successfully. All 3 JVM tests and all 3 Android instrumentation tests passed on an Android 15 (API 35) emulator. The instrumentation tests covered navigation, local playback and controls, and a local socket file transfer with timeline messages.

The emulator does not validate Bluetooth routing, multiple physical phones, or audible synchronization.

## Hardware validation

Physical Bluetooth hardware is required to establish audio routing, codec behavior and audible synchronization. No physical device was available during implementation. On two to four phones:

1. Grant and deny Bluetooth permissions; check discovery, pairing and system connection settings.
2. Select a local audio file, create a group and join from each receiver. Verify a fifth phone cannot join.
3. Exercise play, pause, seek, stop, per-phone volume, mute all and offsets in 5 ms steps.
4. Lock each phone during playback. Check notification controls and audio focus interruptions.
5. Disconnect a receiver or its headset, reconnect it, and check that other phones continue.
6. Try an isolated network, an unavailable file and an unsupported format. Check the error and recovery paths.
7. Repeat on Android 8–11, Android 12–13 and Android 14 or later where hardware is available. Listen for drift and calibrate offsets on each route.

An emulator cannot establish real Bluetooth compatibility or end to end latency.
