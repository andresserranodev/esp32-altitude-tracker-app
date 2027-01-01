# Altitude and Temperature Monitor

[![CodeFactor](https://www.codefactor.io/repository/github/andresserranodev/esp32-altitude-tracker-app/badge)](https://www.codefactor.io/repository/github/andresserranodev/esp32-altitude-tracker-app)

A pocket altitude monitor made with an ESP32, and a mobile app for Android and iOS. It measures the temperature and the altitude, and warns about abrupt ascents that can cause acute mountain sickness, based on where you slept and how high you went.

- **The device** shows the readings and a risk icon on a 0.96" OLED. It works on its own, without a phone or internet.
- **The app** connects over Bluetooth and shows the same readings live, with the full alert, the emergency signs and travel advice.
- Both are in **English and Spanish**.

> **Notice:** This tool is for information only and does not replace medical judgment. If you have severe symptoms (intense headache, nausea, confusion or shortness of breath at rest), descend immediately.

## Screenshots

### Mobile app

| Connect | Link the first time | Live readings | Alert details | Dark theme, reconnecting |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/app-connect.png" width="160" alt="Screen to connect the AT-Buddy device, with Buddy walking from the device to the phone"> | <img src="docs/app-code.png" width="160" alt="Sheet to type the 4-digit code of the device"> | <img src="docs/app-dashboard.png" width="160" alt="Live altitude of 2544 m with a level 2 alert"> | <img src="docs/app-alert-details.png" width="160" alt="Details of a level 3 alert with emergency signs"> | <img src="docs/app-dark.png" width="160" alt="Level 4 alert in the dark theme while the app reconnects"> |

### Device display

<img src="docs/screens.png" width="640" alt="The five risk icons and some alert details on the OLED">

*All the screenshots use sample data. The device screens are simulated.*

## Contents

- [How it works](#how-it-works)
- [Hardware](#hardware)
- [Installation](#installation)
- [Calibration](#calibration)
- [BOOT button](#boot-button)
- [Mobile app](#mobile-app)
- [Alert levels](#alert-levels)
- [Limits](#limits)
- [Tests](#tests)
- [Project structure](#project-structure)

## How it works

```mermaid
flowchart LR
    sensors["AHT20 + BMP280<br>temperature and pressure"] -->|I2C| esp32["ESP32<br>altitude and risk rules"]
    esp32 -->|I2C| oled["OLED display"]
    esp32 <-->|Bluetooth LE| app["Mobile app<br>Android and iOS"]
```

The ESP32 calculates the altitude from the air pressure and decides the risk level. The app only shows the result.

### Linking and readings

```mermaid
sequenceDiagram
    actor User
    participant App
    participant Device as AT-Buddy device

    User->>App: Connect and choose the board
    App->>Device: Connects over Bluetooth
    opt Only the first time
        Device-->>User: Shows a 4-digit code
        User->>App: Types the code
        App->>Device: Sends the code
        Note over Device: Remembers the phone
    end
    loop Every second
        Device-->>App: Temperature, altitude and alert level
        App-->>User: Shows the reading
    end
```

The messages, the reconnection and the time limits are in [Bluetooth link](docs/bluetooth-protocol.md).

## Hardware

- One of these boards: ESP32 DevKit V1 (30 pins) or ESP32-C3 Super Mini
- 0.96" OLED, 128x64, SSD1306, I2C address `0x3C`
- AHT20 + BMP280 module, I2C addresses `0x38` and `0x77` (or `0x76`)

The display and the sensor module share the same four pins:

| Module | ESP32 DevKit V1 | ESP32-C3 Super Mini |
|---|---|---|
| VCC | 3V3 | 3.3 |
| GND | GND | G |
| SDA | D21 | 6 |
| SCL | D22 | 7 |

On the C3 you can also add a button between pin 3 and G. It does the same as BOOT, which is very small on that board.

The diagram shows the DevKit V1:

<img src="docs/wiring.svg" width="640" alt="Wiring of the ESP32, the display and the sensor module">

The pins of each board are in `esp32-T-P/board_config.h`, the only file to change for another ESP32. It also has pins for the ESP32-S3, which compile but have not been tried on a board.

Some sensor modules have the SDA and SCL labels swapped. If the sensor does not answer, swap those two wires. At startup, the Serial Monitor (115200 baud) lists the I2C devices found with each wiring.

## Installation

Download the project:

```bash
git clone https://github.com/andresserranodev/esp32-altitude-tracker-app.git
```

### Device

1. Install the [Arduino IDE](https://www.arduino.cc/en/software) and the **esp32** boards by Espressif (tested with 3.3.12).
2. In the Library Manager, install **U8g2** by oliver.
3. Open `esp32-T-P/esp32-T-P.ino`, select your board (**ESP32 Dev Module** or **Nologo ESP32C3 Super Mini**) and port, and upload. If the C3 does not accept the upload, hold BOOT, press and release RESET, release BOOT and try again.
4. [Calibrate the altitude](#calibration).

### App

You need a phone with Android 7.0 or later, or iOS 18.2 or later.

- **Android:** open `Altitudtracker/` in Android Studio and run `androidApp`.
- **iOS:** open `Altitudtracker/iosApp/iosApp.xcodeproj` in Xcode, choose your team in Signing & Capabilities, and run it on the iPhone.

Then turn on the ESP32, press **Connect** in the app, allow Bluetooth and choose your board. You do not need to pair it in the phone settings.

## Calibration

The altitude comes from the air pressure. To calibrate it, change `SEA_LEVEL_HPA` in `esp32-T-P.ino` to the current sea-level pressure (QNH) of a nearby airport, or adjust it until the display matches a known altitude. Raising it by 1 hPa raises the altitude by about 8 m.

## BOOT button

| Action | Result |
|---|---|
| Press once | Shows or closes the alert details |
| Press three times | Switches between Spanish and English |
| Hold for 3 seconds | Records "I slept here" and starts a new day |

**Record the night every morning, before you move.** You can also do it from the app, in **Daily history**. With BOOT, each record counts as one night. If you forget, wait until the next morning instead of recording at a different altitude.

### Language

The display starts in Spanish. Press BOOT three times to change to English, and again to go back. The choice is saved and survives a power cut.

All the texts are in `texts.h`, except the names of the simulated cases, which are in `demo_cases.h`. The Serial Monitor output is always in English.

### Simulation

It shows ten sample days that cover every alert level. The altitude label changes to "Simulated" and nothing is recorded.

- In the mobile app, open **Settings** and tap the version seven times to turn on the debug mode. Then turn on **Simulate cases** there, go back to the readings and change the case.
- Press BOOT once to see the alert details of the case.
- It ends from the app, by holding BOOT for 1 second, after the last case, when the app disconnects, or after 2 minutes without changing the case.

To change the cases, edit `demo_cases.h`.

## Mobile app

The [AT-Buddy app](Altitudtracker/README.md) (Android and iOS) connects over Bluetooth Low Energy and shows the readings, the risk level and the full details of the alerts. It follows the simulation too. If the connection drops, it keeps the last values, says that they are not live and reconnects by itself.

### Daily history

The card at the end of the readings opens the history: a chart of the last seven days, and the highest point, sleeping altitude, ascent and alert level of each recorded night. Today is only in the chart until you record its night. *Ascent* goes from where you slept to the highest point of the day.

**Record night** does the same as holding BOOT. The app allows one night every 12 hours, and **Undo record** deletes the last one if it was a mistake. Do it in the morning: recording starts a new day, so doing it before sleeping would lower the alert of that same night.

The board keeps the last 30 nights and shares them with any linked phone. It takes the date from the phone. A night recorded with BOOT shows an unknown date if the board was turned off before connecting to the app: press **Add date** to choose it in a calendar. The pencil of a night corrects its date or deletes it, after a confirmation. Without a deleted night, the board calculates the alerts again with the others, so the level can change. Tap the level of a day, such as **Info**, to read what it means.

### Several boards

Each board has its own name, such as `AT-Buddy-F2A`. It shows it on the display for a moment when it turns on, and **Settings** (the gear) in the app changes it (up to 19 characters, fewer with accents).

The first time, the app lists the boards nearby. After you choose one, its display shows a random 4-digit code: type it in the app within 90 seconds. The phone needs it only once per board. After that the app connects only to that board, even if others are on. To change it, open **Settings**, press **Disconnect** and then **Choose another sensor**.

The ESP32 accepts one phone at a time. A phone that is not linked gets no readings and cannot simulate cases or change the name. Each board remembers the last four linked phones. The code avoids mix-ups, but the data travels without encryption.

### Design

The app screens were designed with [Stitch](https://stitch.google.com), Google's AI design tool, and then built with Compose Multiplatform. See the [Stitch project](https://stitch.google.com/projects/17325408147378278136). A copy of the original screens is in `design/stitch/screens`.

## Alert levels

The first rule that matches applies. *Origin* is where you slept last night, *max* is the highest point since then, *sleep* is tonight's altitude and *gain* is sleep minus origin.

| Level | Icon | Condition |
|---|---|---|
| 5 Critical (red) | Skull | Max above 5,500 m |
| 4 High risk (orange) | Warning triangle | Sleep at 3,500 m or more, and gain above 500 m |
| 3 Caution (yellow) | Sad face | Max at 3,500 m or more, or sleep at 3,000 m or more with gain above 500 m |
| 2 Info (blue) | Neutral face | Max from 2,500 m to 3,499 m |
| 1 OK (green) | Smiling face | Max below 2,500 m |

A question mark means that there is no altitude reading yet.

Additional rules:

- **Acclimatized:** level 2 becomes OK after three recorded nights in a row above 2,500 m, unless you go more than 500 m above last night.
- **Rest night:** the details suggest an extra night after gaining 1,000 m of sleeping altitude above 3,000 m without repeating an altitude. Two nights less than about 100 m apart count as the same altitude.
- **Trips from sea level:** the details add travel advice when the last night was below 500 m and you reach 2,750 to 3,499 m.

Tonight's altitude is unknown during the day, so the current one is used. The alert answers "what if I sleep here?". Until you record the first night, the origin is 0 m, the most cautious assumption.

## Limits

- The weather can move the reading by tens of metres, so an alert can come early or late. Calibrate before a trip.
- The highest point is not tracked while the board is off. Data already saved is kept.
- The rules do not consider your health, symptoms or medical history.

## Tests

One command checks the rules of the ESP32, the texts, the Kotlin style and the app on Android and iPhone. It needs no board, phone or emulator, and prints only results and failures:

```bash
./check.sh
```

`./check.sh --android` skips the iPhone tests, which need Xcode. `./check.sh --boards` compiles the program for every supported board, with the Arduino IDE installed. To run only the rules, with a C++17 compiler:

```bash
c++ -std=c++17 tests/altitude_alert_test.cpp -o /tmp/alert_test && /tmp/alert_test
```

## Project structure

| Path | Content |
|---|---|
| `esp32-T-P/esp32-T-P.ino` | Main program: readings, button and storage |
| `esp32-T-P/board_config.h` | Pins of each supported board |
| `esp32-T-P/sensors.h` | AHT20 and BMP280 drivers |
| `esp32-T-P/altitude_alert.h` | Risk rules and record of nights |
| `esp32-T-P/alert_screen.h` | Alert details screen |
| `esp32-T-P/status_icon.h` | Risk icons |
| `esp32-T-P/texts.h` | Display texts in Spanish and English |
| `esp32-T-P/demo_cases.h` | Simulated days |
| `esp32-T-P/ble_packet.h` | Format of the Bluetooth message |
| `esp32-T-P/phone_link.h` | Code that links a phone, and name of the board |
| `esp32-T-P/night_history.h` | History of nights and its Bluetooth messages |
| `esp32-T-P/ble_server.h` | Bluetooth service |
| `Altitudtracker/` | Mobile app (Kotlin Multiplatform) |
| `tests/altitude_alert_test.cpp` | Tests of the rules, run on a computer |
| `tests/check_texts.py` | Checks that no app text is missing in a language |
| `check.sh` | Runs all the tests |
| `docs/bluetooth-protocol.md` | Technical details of the link between the app and the device |
| `docs/` | Images of this document |
| `design/` | Original design of the app, made with [Stitch](https://stitch.google.com/projects/17325408147378278136) |
