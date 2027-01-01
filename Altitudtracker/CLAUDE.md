# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Kotlin Multiplatform (Compose Multiplatform) app for Android and iOS. It connects over BLE to an ESP32 altitude monitor (firmware lives in the sibling `../esp32-T-P/`) and displays temperature, altitude, pressure, risk level and alerts. UI follows the phone language (English/Spanish).

## Commands

```bash
../check.sh                                                           # everything, short output: run this first after a change
./gradlew ktlintFormat                                                # fix the Kotlin style; check.sh fails if it is wrong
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
  - `ui/viewmodel/MonitorViewModel` maps `LinkEvent`s to `MonitorState` (status, last reading, error). It takes an `AltitudeLink` so tests can inject a fake. On drop it keeps the last reading and shows it as not live.
  - `ui/MonitorScreen` chooses between `ConnectScreen`, `DashboardScreen`, `AlertDetailsScreen`, `HistoryScreen` and `SettingsScreen`, and animates the change. Each screen has its package (`ui/connect`, `ui/dashboard`, `ui/alert`, `ui/history`, `ui/settings`) with the parts only it uses, one file per part. Parts used by more than one go in `ui/components`, and the design tokens are in `ui/theme`. Short forms open in `ui/components/HalfSheet` (`ui/connect/CodeSheet`, `ui/settings/NameSheet`); it is part of the screen because a text field inside a dialog hangs the Robolectric tests. The design source is `../design/stitch/screens` (Stitch HTML); its sample medical texts and "Preview" switches are not used in the app.
  - The legal notice (`Disclaimer`) is open when the app starts, on every screen that shows an alert. The user can close it, and then it comes back at random when a screen opens (`MonitorScreen`). Its text is always in Settings.
- Platform differences are `expect/actual` (`androidMain`, `iosMain`): `rememberBluetoothPermissionRequest` in `platform/BluetoothPermission*.kt`, the remembered board in `data/BoardStore*.kt`, the app version lookup in `platform/AppVersion*.kt`, dates in `platform/LocalDate*.kt`, and the saved theme and system bars in `ui/theme/ThemeChoice*.kt`.
- Strings are Compose resources in `shared/src/commonMain/composeResources/values/` and `values-es/`. Add new text to both locales.

## Cross-project contract

The 20-byte packet format is defined by the ESP32 side in `esp32-T-P/ble_packet.h`. `SensorPacketTest` and the firmware tests check the same sample message, so change the format on both sides together. Linking and renaming work the same way: `esp32-T-P/phone_link.h` and `data/LinkProtocol.kt`, tested with the same bytes. So do the recorded nights: `esp32-T-P/night_history.h` and `data/HistoryProtocol.kt`. The board keeps the history; the app only shows it, asks to record, delete or date a night, and gives the time. Risk level is computed only on the ESP32. The app must display it and not recompute it.

## UI tests

`commonTest/AppFlows.kt` drives the whole `App()` with `FakeAltitudeLink` in place of Bluetooth. `AndroidAppFlowsTest` runs it with Robolectric and `IosAppFlowsTest` on the iOS simulator. Add new flows to `AppFlows`. Do not check screens by hand when a flow can check them.

## Previews

`androidApp/src/debug/.../MonitorPreviews.kt` has every screen and state with sample data. Annotate new ones with the variants of `PreviewVariants.kt`: `@ScreenPreviews` (themes, sizes, densities and largest text), `@ThemePreviews` or `@WholeContentPreviews`. To draw them without Android Studio: `android preview render --fqn=com.puzzlebench.ai.altitudtracker.MonitorPreviewsKt.CodePreview --output=<folder> :androidApp`.

## Build notes

- Dependencies and versions are in `gradle/libs.versions.toml`. The shared module uses the `com.android.kotlin.multiplatform.library` plugin (`android { }` block inside `kotlin { }`), not `com.android.library`.
- ktlint is applied to every module in the root `build.gradle.kts`, and its rules are in `.editorconfig`. Wildcard imports are allowed only for the generated resources.
- Configuration cache and build cache are enabled in `gradle.properties`.
- The git repository `andresserranodev/esp32-altitude-tracker-app` (public) has its root in the parent folder, `..`, and includes the ESP32 program, the tests and the design. `.kotlin/`, `.gradle/`, `build/`, `.idea/` are generated.
