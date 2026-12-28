# Validation

Run `./gradlew :app:assembleDebug :app:testDebugUnitTest` to build the APK and run JVM tests. Run `./gradlew :app:connectedDebugAndroidTest` with an Android device or emulator for navigation tests.

The debug build, JVM tests and navigation instrumentation test passed on an Android 15 (API 35) emulator. The APK also installed and launched on that emulator.

## Physical device checks

1. Grant and deny Nearby devices permission and check the guide and Bluetooth settings links.
2. Pair each headset, check the connected list and open the music app's media output panel.
3. Start Spotify or YouTube Music and verify the output choices the phone actually offers. Listen on each selected output where sharing is supported.
4. Optionally grant notification access, test supported transport controls, quiet mode and the Kord notification and Quick Settings tile.
5. Repeat with a Redmi/HyperOS phone and record its Android version and headphone models. Use Copy diagnostics if the output list differs.

Emulators cannot establish physical Bluetooth routing or simultaneous playback.
