# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Kotlin Multiplatform (Compose Multiplatform) app for Android and iOS. It connects over BLE to an ESP32 altitude monitor (firmware lives in the sibling `../esp32-T-P/`, outside this repo folder) and displays temperature, altitude, pressure, risk level and alerts. UI follows the phone language (English/Spanish).

## Commands

```bash
../check.sh                                                           # everything, short output: run this first after a change
./gradlew :androidApp:installDebug                                    # install on a connected Android phone
./gradlew :shared:testAndroidHostTest :shared:iosSimulatorArm64Test   # all tests (Android host + iOS simulator)
./gradlew :shared:testAndroidHostTest --tests "*SensorPacketTest"     # single test class (Android host)
```

iOS: open `iosApp/iosApp.xcodeproj` in Xcode (set signing team) and run on a real iPhone. BLE does not work on emulators/simulators, so the app can only be exercised end-to-end on a physical device with the ESP32 on. Android minSdk is 24 (Android 7); iOS 18.2+.

## Architecture

- `shared/` holds nearly everything (data, state, UI) in `commonMain`; `androidApp/` is a thin shell (`MainActivity`, plus Compose previews in `src/debug`); `iosApp/` is a SwiftUI host embedding `MainViewController` from `shared/src/iosMain`. The iOS framework is a static framework named `Shared`.
- Layering in `shared/src/commonMain/.../altitudtracker`:
  - `data/AltitudeLink` is the transport interface: `search(): Flow<Board>` lists the boards nearby and `connect(board): Flow<LinkEvent>` uses only that one (Searching/Connecting/Connected/Reconnecting/Reading). It reconnects internally, and cancelling the collection disconnects. Failures are thrown as `LinkException(LinkError)`.
  - `data/BluetoothAltitudeLink` is the real implementation using Kable; `data/SensorPacket.kt` decodes the 20-byte BLE packet.
  - `ui/MonitorViewModel` maps `LinkEvent`s to `MonitorState` (status, last reading, error). It takes an `AltitudeLink` so tests can inject a fake. On drop it keeps the last reading and shows it as not live.
  - `ui/MonitorScreen` chooses between `ConnectScreen`, `DashboardScreen` and `AlertDetailsScreen`. `ui/AppTheme` holds the design tokens, `ui/Glass` the background and translucent surfaces, `ui/Components` the shared parts. The design source is `../design/stitch/screens` (Stitch HTML); its sample medical texts and "Preview" switches are not used in the app.
  - The legal notice (`Disclaimer`) must stay visible on every screen that shows an alert.
- Platform differences are `expect/actual` (`androidMain`, `iosMain`): `rememberBluetoothPermissionRequest` in `ui/BluetoothPermission*.kt`, the remembered board in `ui/BoardStore*.kt`, the app version lookup in `ui/AppVersion*.kt`, and the saved theme and system bars in `ui/ThemeChoice*.kt`.
- Strings are Compose resources in `shared/src/commonMain/composeResources/values/` and `values-es/`. Add new text to both locales.

## Cross-project contract

The 20-byte packet format is defined by the ESP32 side in `esp32-T-P/ble_packet.h`. `SensorPacketTest` and the firmware tests check the same sample message, so change the format on both sides together. Linking and renaming work the same way: `esp32-T-P/phone_link.h` and `data/LinkProtocol.kt`, tested with the same bytes. Risk level is computed only on the ESP32. The app must display it and not recompute it.

## UI tests

`commonTest/AppFlows.kt` drives the whole `App()` with `FakeAltitudeLink` in place of Bluetooth. `AndroidAppFlowsTest` runs it with Robolectric and `IosAppFlowsTest` on the iOS simulator. Add new flows to `AppFlows`. Do not check screens by hand when a flow can check them.

## Build notes

- Dependencies and versions are in `gradle/libs.versions.toml`. The shared module uses the `com.android.kotlin.multiplatform.library` plugin (`android { }` block inside `kotlin { }`), not `com.android.library`.
- Configuration cache and build cache are enabled in `gradle.properties`.
- This folder is the git repository `andresserranodev/esp32-altitude-tracker-app` (public). `../check.sh`, `../design` and `../esp32-T-P` are outside it, so the README must not link to them. `.kotlin/`, `.gradle/`, `build/`, `.idea/` are generated.
