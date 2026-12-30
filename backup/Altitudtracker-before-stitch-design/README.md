# AltitudTracker app

Kotlin Multiplatform app for Android and iOS. It connects to the [ESP32 altitude monitor](../README.md) over Bluetooth Low Energy and shows the temperature, altitude, pressure, risk level and alert details. The interface is shared with Compose Multiplatform and follows the phone's language (Spanish or English).

> **Notice:** This tool is for information only and does not replace medical judgment. If you have severe symptoms (intense headache, nausea, confusion or shortness of breath at rest), descend immediately.

![App screens](../docs/app.png)

*Screens rendered with sample data.*

## Requirements

- An ESP32 with the program in `esp32-T-P/`
- A phone with Android 7.0 or later, or iOS 18.2 or later. Emulators and simulators cannot reach the ESP32.

## Run

- **Android:** open this folder in Android Studio and run `androidApp`, or use `./gradlew :androidApp:installDebug` with the phone connected.
- **iOS:** open `iosApp/iosApp.xcodeproj` in Xcode, choose your team in Signing & Capabilities, and run it on the iPhone.

Then turn on the ESP32, press **Connect** and allow Bluetooth. You do not need to pair it in the phone settings. If the connection drops, the app keeps the last values, says that they are not live and reconnects by itself.

**Debug mode:** tap the version label seven times to turn it on, and once more to turn it off. It is off every time the app starts. With it, **Simulate cases**, at the end of the screen, shows sample days on the phone and on the ESP32 display, to see every alert level without travelling. The cases are in `esp32-T-P/demo_cases.h`. The simulation ends with **Back to real readings**, after the last case, when the app disconnects, or after 2 minutes without changing the case.

On Android 11 and earlier, the system requires the location permission and location turned on to search for Bluetooth devices. The app does not use your location.

## Structure

| Path in `shared/src/commonMain` | Content |
|---|---|
| `data/SensorPacket.kt` | Decodes the 20-byte message described in `esp32-T-P/ble_packet.h` |
| `data/BluetoothAltitudeLink.kt` | Search, connection and reconnection, with [Kable](https://github.com/JuulLabs/kable) |
| `ui/MonitorViewModel.kt` | Screen state |
| `ui/MonitorScreen.kt` | Interface |
| `composeResources/values*` | Texts in English and Spanish |

The risk level is calculated only on the ESP32. The app shows the result.

## Tests

```bash
./gradlew :shared:testAndroidHostTest :shared:iosSimulatorArm64Test
```

The app and the ESP32 tests check the same sample message, so a change in the format of only one side makes a test fail.
