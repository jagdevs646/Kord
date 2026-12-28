# Build Kord — Multi-Device Synchronized Audio Sharing Android Application

## 1. Your role

Act as a senior Android application developer, Bluetooth and audio systems engineer, UI/UX designer, and software architect.

Build a production-oriented Android application called **Kord**.

I have attached a ZIP file named `Design.zip`. It contains the visual design references, HTML screen implementations, screenshots, and the complete design system for Kord.

**Treat this ZIP as the primary source of truth for the application's visual identity, layout, components, and intended user experience.**

Do not simply reproduce the screenshots. Convert the design into a fully functional native mobile application.

## 2. Product vision

Kord is a multi-device audio-sharing application that allows users to listen to the same audio simultaneously through multiple Bluetooth headphones, earbuds, and speakers.

The application should allow users to:

- Discover and connect multiple audio devices.
- Create a shared listening group of up to four peers.
- Play the same audio simultaneously across connected peers.
- Control the volume of each peer independently.
- Mute or unmute individual devices or all devices.
- Synchronize audio playback across devices.
- Adjust individual audio synchronization offsets.
- Monitor device connection status, battery levels, codecs, and synchronization information where supported.
- Continue playback when the user minimizes the application or locks the phone, subject to Android background execution and source restrictions.

The objective is to create a seamless shared listening experience without sacrificing audio quality unnecessarily.

**Core philosophy: One audio source. Multiple listeners. One synchronized experience.**

## 3. Critical technical requirement — Bluetooth and audio architecture

Before implementing the complete application, investigate Android's actual Bluetooth and audio-routing capabilities.

Do not assume that a standard Android application can connect four arbitrary Bluetooth A2DP headphones or speakers simultaneously.

Investigate the available options:

1. Standard Bluetooth A2DP audio routing.
2. Bluetooth LE Audio and Broadcast Audio.
3. Android-supported simultaneous audio routing.
4. Manufacturer-specific functionality, where officially supported.
5. A local-network-based Kord receiver architecture as an alternative.

### Implement a capability-based architecture

Create an abstraction layer for audio routing, so the application is not dependent on one Bluetooth implementation.

Possible components:

- `AudioRoutingManager`
- `BluetoothDeviceManager`
- `AudioPlaybackEngine`
- `AudioSyncEngine`
- `PeerConnectionManager`
- `DeviceCapabilityManager`

Use a capability-detection mechanism to identify which features are actually supported by the user's Android version, phone hardware, Bluetooth chipset, and connected devices.

### Two possible operating modes

**Mode A — Direct Bluetooth**

Where the phone and connected devices genuinely support simultaneous audio output, use the supported Android or manufacturer-provided functionality.

Investigate Bluetooth LE Audio Broadcast where available.

Do not use private Android APIs, root access, hidden system permissions, or unsupported reflection to force multiple Bluetooth connections.

**Mode B — Kord group listening**

For devices that cannot directly support simultaneous Bluetooth output, consider a distributed architecture:

- One Android device acts as the host.
- Other Android devices join the Kord session.
- Audio is transmitted over a local Wi-Fi network or suitable local connection.
- Each receiving phone connects to one Bluetooth headphone or speaker.
- The host controls playback and individual peer settings.

The receiving devices should synchronize their playback using timestamps, clock-offset estimation, buffering, and latency correction.

Keep the experience as simple as possible. Users should not need to understand the underlying networking architecture.

This alternative should only be introduced where necessary to deliver the core listening experience.

**Important:** Do not silently represent four receiver phones as four directly connected Bluetooth devices. The UI and connection details must accurately represent the actual routing architecture.

Perform a technical feasibility investigation first, document the supported approach, and implement the most reliable architecture.

Do not build a fake multi-device connection system.

## 4. Audio playback and sound quality

The application should support a genuine audio playback pipeline.

Prioritize:

- Consistent playback across peers.
- Minimal additional audio latency.
- Avoiding unnecessary transcoding.
- Maintaining the best supported audio format.
- Handling different output codecs and sample rates.
- Smooth playback without interruptions.
- Proper buffering and packet-loss handling where network streaming is used.

Different Bluetooth devices may support different codecs, including SBC, AAC, LDAC, and LC3.

Do not falsely advertise identical output quality across devices. Preserve the original source quality as far as the transport and receiving hardware permit, and display actual supported information when available.

### Audio sources

Design the audio source layer to support:

1. Audio files selected from the device.
2. Audio played directly through Kord.
3. Other compatible sources through officially supported integrations.
4. Android system-audio capture only where supported, with the required user consent and source-app permissions.

Do not promise unrestricted Spotify or third-party application audio capture. Handle protected or non-capturable content gracefully.

### Playback controls

Implement:

- Play
- Pause
- Resume
- Stop
- Seek, where applicable
- Current playback position
- Track duration
- Source and track information

The playback engine should continue operating using an appropriate Android media playback service and notification.

## 5. Audio synchronization engine

Synchronization is one of Kord's most important features.

Every connected peer should receive the same audio timeline.

Implement synchronization using:

- Timestamped audio frames.
- Clock-offset estimation.
- Buffer management.
- Initial synchronized playback scheduling.
- Periodic synchronization checks.
- Drift correction.
- Peer-specific latency adjustments.

The manual synchronization offset should allow adjustment from `-100 ms` to `+100 ms`, in increments of `5 ms`, with a reset option.

However, do not display fabricated synchronization accuracy. Account for Bluetooth output latency that Android may not expose accurately.

Where measurement is unavailable, identify the value as an adjustable offset rather than a measured end-to-end latency.

## 6. Application screens and functionality

Follow the provided screens as closely as possible.

### Screen A — Pair devices

Reference:
`bluetooth_pairing_devices/screen.png`

Implement:

**Header**
- Back button.
- Title: Pair devices.
- Bluetooth connection badge, for example `3/4 Active`.

**Shared audio group card**
- Title: Shared audio group.
- Subtitle: Up to 4 peers can listen together.
- Scan button.

**Connected devices**
Each device card should display:

- Device icon.
- Device name.
- Battery percentage, when available.
- Active audio codec, when available.
- Current synchronization offset.
- Disconnect button.

Allow a maximum of four active peers.

**Available nearby**
Display discoverable or saved devices with accurate statuses, including:

- Available.
- Saved and ready to connect.
- Pairing mode.
- Connecting.
- Offline.
- Out of range.
- Unsupported.

Include appropriate Connect buttons.

Implement scanning, connection, disconnection, permission handling, and device-state updates through real Android APIs.

Never populate production device lists with hardcoded devices.

### Screen B — Main player and connected peers

Reference:
`player_connected_peers/screen.png`

**Header**

- Kord application name.
- Bluetooth status badge.
- Connected peer count.

**Audio source card**

Display:

- Source icon.
- Audio source name.
- Current track and artist, where available.
- Playback status.
- Number of connected peers receiving audio.
- Play/pause button.

**Global controls**

- Background playback status.
- Mute all / Unmute all.

**Connected peer cards**

Each card should contain:

- Device icon.
- Device name.
- Battery status, if available.
- Bluetooth codec, if available.
- Synchronization offset.
- Individual mute/unmute button.
- Individual volume slider.
- Volume percentage.

**Synchronization controls**

Each peer should have an expandable synchronization panel.

Inside it:

- Audio sync offset.
- Adjustable slider from `-100 ms` to `+100 ms`.
- Current offset value.
- Reset to `0 ms`.

**Add fourth device**

Provide an empty fourth-device slot with an add button when fewer than four peers are connected.

Automatically update the UI when peers connect, disconnect, or become unavailable.

## 7. Additional screens and user experience

Create the additional screens required for a complete application:

- Welcome and onboarding.
- Bluetooth permission request.
- Audio source selection.
- Create or join listening group, if group-receiver mode is implemented.
- Device synchronization/calibration.
- Application settings.
- Connection troubleshooting.
- Empty and error states.

Keep these screens consistent with the supplied design system.

Do not introduce unnecessary features that distract from the main listening experience.

## 8. Complete design system

Read `kord_design_system.md` carefully and implement its design specifications.

### Colour palette

Primary background: `#FBF9F6`

Primary: `#781F00`

Primary container: `#9A3412`

Accent: `#D97706`

Success: `#15803D`

Warning: `#B45309`

Primary text: `#1B1C1A`

Secondary text: `#57423C`

Surface: `#FBF9F6`

Card background: `#FFFFFF`

Secondary surface: `#F5F3F0`

Border: `#DEC0B7`

Implement both light and dark themes using the complete colour definitions provided in the design-system file.

### Typography

Use:

- Plus Jakarta Sans for headings and prominent titles.
- Instrument Sans for body text and device labels.
- Spline Sans Mono for timestamps, percentages, battery values, and synchronization offsets.

### Spacing

Follow the supplied spacing system:

- Page margin: 16 px.
- Small spacing: 4 px.
- Medium spacing: 12 px.
- Large spacing: 16 px.
- Section spacing: 24 px.

Maintain comfortable touch targets, preferably at least 44 dp.

### Components

Use:

- Rounded device cards.
- Subtle borders.
- Tonal surface layering.
- Compact status chips.
- Rounded sliders.
- Circular playback controls.
- Expandable synchronization panels.

Avoid excessive shadows, gradients, animations, or unnecessary decorative elements.

### Motion

Use responsive interactions:

- Approximately 100 ms for immediate state changes.
- Approximately 200 ms for expandable surfaces.
- Smooth slider interactions.
- No unnecessary decorative looping animations.

The overall appearance should resemble a premium audio hardware control interface.

Do not redesign the provided screens unnecessarily. Improve usability only where required for functional implementation.

## 9. Recommended technical stack

Build this as a native Android application.

Preferred technologies:

- Kotlin.
- Jetpack Compose.
- Material 3 with Kord's custom design tokens.
- Kotlin Coroutines and Flow.
- MVVM or Clean Architecture.
- Android Bluetooth APIs.
- AndroidX Media3 where appropriate.
- Android MediaSession.
- Foreground media playback service.
- DataStore for application preferences.
- Room where persistent device/session information is required.

Use a modular architecture.

Keep Bluetooth management, audio playback, synchronization, group management, and UI logic separated.

Implement the appropriate Android permissions for Bluetooth scanning and connections, as well as any additional permissions needed for the selected audio architecture.

Handle Android version differences carefully.

For Android 14 and later, declare and use appropriate foreground service types and permissions.

Do not request unnecessary permissions.

## 10. Reliability and error handling

Handle the following scenarios:

- Bluetooth disabled.
- Bluetooth permission denied.
- No devices found.
- Device already connected.
- Device disconnects during playback.
- Device moves out of range.
- More than four devices attempt to join.
- One peer has poor connection quality.
- Audio source becomes unavailable.
- Playback is interrupted.
- Network connection is lost in group mode.
- Application moves to the background.
- Application process is terminated.
- User revokes audio-capture permission.

Implement graceful recovery and reconnection where appropriate.

A failed peer should not unnecessarily terminate playback for all other peers.

## 11. Code quality and implementation standards

The application must be functional, maintainable, and properly structured.

Requirements:

- No hardcoded production Bluetooth devices.
- No fake scanning animations presented as genuine scanning.
- No simulated successful connections.
- No dummy playback presented as actual audio streaming.
- No buttons without working functionality.
- No fabricated battery, codec, or synchronization information.
- No unsupported Android APIs.
- No giant single-file implementation.
- No unnecessary dependencies.

Use mock implementations only for development previews and automated tests. Make sure production mode uses real implementations.

Provide clear error messages when a feature is unavailable on the current hardware.

## 12. Testing and validation

Test:

1. Application installation and first launch.
2. Bluetooth permission handling.
3. Device discovery.
4. Device connection and disconnection.
5. Peer count restrictions.
6. Audio playback.
7. Play/pause controls.
8. Individual volume adjustment.
9. Mute all and individual mute.
10. Synchronization adjustments.
11. Background playback.
12. Reconnection after interruptions.
13. Different Android versions and compatible hardware.

Perform physical-device testing for the actual Bluetooth functionality. Android emulators alone cannot establish real-world multi-device Bluetooth compatibility.

Create automated unit and UI tests for the application logic.

## 13. Deliverables

At completion, provide:

1. Complete Android Studio project.
2. Working native application.
3. Proper application architecture.
4. All implemented screens.
5. Functional Bluetooth and audio components.
6. Synchronization implementation.
7. README with installation and setup instructions.
8. Technical documentation describing the chosen multi-device audio architecture.
9. Supported-device and Android-version compatibility information.
10. Testing results and known limitations.
11. Debug APK for installation, if the build environment supports it.

## 14. Execution instructions

Follow this order:

**Phase 1 — Understand the design**

- Extract and inspect the entire Design.zip.
- Read the Markdown design-system file.
- Review both HTML implementations.
- Review both screenshots.
- Identify every visual component and interaction.

**Phase 2 — Technical feasibility**

- Investigate Bluetooth output capabilities.
- Identify limitations of standard Android APIs.
- Determine which operating modes are realistically achievable.
- Build a small technical proof of concept for the chosen audio-routing approach.
- Document the architectural decision.

**Phase 3 — Application development**

- Establish the native Android project.
- Implement the design system.
- Develop the screens and navigation.
- Implement Bluetooth management.
- Implement audio playback.
- Develop synchronization and individual peer controls.
- Integrate background playback and notifications.

**Phase 4 — Testing**

- Run Gradle builds.
- Execute unit tests.
- Execute UI tests.
- Resolve compile-time and runtime errors.
- Validate on physical hardware wherever available.

**Phase 5 — Final review**

Compare the implemented application with the original design screenshots.

Check consistency in colour, typography, layout, spacing, component sizes, and interactions.

Fix any visual or functional inconsistencies.

### Final instruction

Think like an engineer building a real product, not a developer creating a UI demonstration.

Prioritize actual audio functionality, reliable synchronization, a clean architecture, and a faithful implementation of the supplied design.

Do not stop after creating screens or writing an implementation plan. Continue through development, testing, and validation.

When a technical limitation exists, explain it and implement the best viable alternative without pretending that an unsupported feature works.

**The final result should be a working Android application that users can install and use, not merely a visual prototype.**