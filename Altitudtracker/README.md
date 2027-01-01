# AT-Buddy app

Kotlin Multiplatform app for Android and iOS. It connects to the [ESP32 altitude monitor](../README.md) over Bluetooth Low Energy and shows the temperature, altitude, pressure, risk level and alert details. The interface is shared with Compose Multiplatform and follows the phone's language (Spanish or English).

> **Notice:** This tool is for information only and does not replace medical judgment. If you have severe symptoms (intense headache, nausea, confusion or shortness of breath at rest), descend immediately.

| Connect | Link the first time | Live readings | Alert details | Dark theme, reconnecting |
|:---:|:---:|:---:|:---:|:---:|
| <img src="../docs/app-connect.png" width="160" alt="Screen to connect the AT-Buddy device, with Buddy walking from the device to the phone"> | <img src="../docs/app-code.png" width="160" alt="Sheet to type the 4-digit code of the device"> | <img src="../docs/app-dashboard.png" width="160" alt="Live altitude of 2544 m with a level 2 alert"> | <img src="../docs/app-alert-details.png" width="160" alt="Details of a level 3 alert with emergency signs"> | <img src="../docs/app-dark.png" width="160" alt="Level 4 alert in the dark theme while the app reconnects"> |

*Screens rendered with sample data.*

## Requirements

- An ESP32 with the altitude monitor program ([`esp32-T-P/`](../esp32-T-P)), an AHT20 + BMP280 sensor module and an OLED display
- A phone with Android 7.0 or later, or iOS 18.2 or later. Emulators and simulators cannot reach the ESP32.

## Run

```bash
git clone https://github.com/andresserranodev/esp32-altitude-tracker-app.git
cd esp32-altitude-tracker-app/Altitudtracker
```

- **Android:** open this folder in Android Studio and run `androidApp`, or use `./gradlew :androidApp:installDebug` with the phone connected.
- **iOS:** open `iosApp/iosApp.xcodeproj` in Xcode, choose your team in Signing & Capabilities, and run it on the iPhone.

Then turn on the ESP32, press **Connect**, allow Bluetooth and choose your board by the name that its display shows when it turns on. The first time, type the code that the display shows. The app remembers the board; **Choose another sensor** changes it. You do not need to pair it in the phone settings. If the connection drops, the app keeps the last values, says that they are not live and reconnects by itself.

**Theme:** the app follows the light or dark theme of the phone. The **Dark theme** switch in **Settings** (the gear in the screen with the readings) changes it, and the app remembers the choice.

Tap the alert card to see its details, the emergency signs and, on a trip from sea level, the travel advice.

**Debug mode:** tap the version seven times, in **Settings**, to turn it on, and once more to turn it off. It is off every time the app starts. With it, the **Simulate cases** switch, in **Settings**, shows sample days on the phone and on the ESP32 display, to see every alert level without travelling. It also lets you give a recorded night any date of the last year, even an older one than the nights recorded before it. The history shows the nights by date. Change the case with **Previous** and **Next** in the readings. The cases are in `esp32-T-P/demo_cases.h`. The simulation ends with the switch or **Back to real readings**, after the last case, when the app disconnects, or after 2 minutes without changing the case.

On Android 11 and earlier, the system requires the location permission and location turned on to search for Bluetooth devices. The app does not use your location.

## Structure

| Path in `shared/src/commonMain` | Content |
|---|---|
| `data/SensorPacket.kt` | Decodes the 20-byte message described in `esp32-T-P/ble_packet.h` |
| `data/LinkProtocol.kt` | Messages that link the phone and rename the board, described in `esp32-T-P/phone_link.h` |
| `data/HistoryProtocol.kt` | Messages of the recorded nights, described in `esp32-T-P/night_history.h` |
| `data/BluetoothAltitudeLink.kt` | Search, connection and reconnection, with [Kable](https://github.com/JuulLabs/kable) |
| `data/Board.kt`, `data/BoardStore.kt` | The chosen ESP32 and how the phone remembers it |
| `platform/` | What Android and iOS do differently: Bluetooth permission, app version and dates |
| `ui/MonitorScreen.kt` | Chooses the screen: connection, live values, alert details, history or settings |
| `ui/viewmodel/` | Screen state and the view model that changes it |
| `ui/connect/` | Connection screen, sheet for the 4-digit code and the Buddy animation |
| `ui/dashboard/` | Live values |
| `ui/history/` | Daily history: chart, night record and list of days |
| `ui/settings/` | Settings: name of the board, disconnecting, theme, version and simulation |
| `ui/alert/` | Alert details and the texts of each level |
| `ui/components/` | Parts shared by the screens: buttons, cards, glass surfaces, background |
| `ui/theme/` | Colors, type, spacing, and the light or dark choice |
| `composeResources/` | Texts in English and Spanish, icons (Material Icons, Apache 2.0) and the Inter font (SIL OFL 1.1) |

The screens were designed with [Stitch](https://stitch.google.com), Google's AI design tool. See the [Stitch project](https://stitch.google.com/projects/17325408147378278136). A copy of the original screens is in [`../design/stitch/screens`](../design/stitch/screens).

The risk level is calculated only on the ESP32. The app shows the result.

## Tests

```bash
./gradlew :shared:testAndroidHostTest :shared:iosSimulatorArm64Test
```

`AppFlows` uses the whole app like a person: it taps the buttons and checks the screens, with a simulated ESP32. The iOS tests need a Mac with Xcode. `../check.sh` runs everything with short output. The real Bluetooth connection still needs a test with the board.

The Kotlin code follows the style of [ktlint](https://ktlint.github.io/ktlint/), with the rules in `.editorconfig`:

```bash
./gradlew ktlintCheck    # finds the problems
./gradlew ktlintFormat   # fixes most of them
```

The app and the ESP32 tests check the same sample message, so a change in the format of only one side makes a test fail.
