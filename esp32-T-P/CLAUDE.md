# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Arduino sketch (`esp32-T-P.ino`) for an ESP32 that reads an AHT20 (temperature) + BMP280 (pressure) module over I2C, derives altitude, shows it on a 128x64 SSD1306 OLED, computes a preventive altitude-sickness alert level, and streams data over BLE to a companion mobile app (`Altitudtracker`, Kotlin; not in this repo). The alert is informative only, not medical advice.

## Build / run

No build system files (no `platformio.ini`, no Makefile): this is an Arduino IDE / `arduino-cli` sketch, and all code is header-only next to the `.ino`. Only external library required: **U8g2** (olikraus). BLE uses the ESP32 core's Bluedroid/NimBLE libraries. Serial monitor at 115200 for diagnostics (including an I2C scan at boot).

Header comments refer to `tests/altitude_alert_test.cpp`, but no `tests/` directory exists in this checkout. `altitude_alert.h` and `ble_packet.h` are deliberately plain C++ (no Arduino includes) so they can be compiled and tested on a host; keep them free of Arduino dependencies.

## Architecture

- `esp32-T-P.ino`: state, main loop, button gesture handling, display of readings. `loop()` runs every 5 ms; once per `REFRESH_MS` (1 s) it checks the OLED, reads sensors, sends a BLE packet, and redraws.
- `sensors.h`: minimal hand-written AHT20/BMP280 drivers over `Wire` (no Adafruit libs). Return `NAN` on failure; callers must handle NaN.
- `altitude_alert.h`: pure logic. `evaluateDay(DayInput)` -> `Alert` (level 1-5, rest-night suggestion, sea-level advice). Also `TripTracker` (persistent trip state: origin, max altitude, nights >2500 m, accumulated ascent) and `MedianFilter` (altitude smoothing; trip updates only once the filter is full).
- `demo_cases.h`: simulated days used by the "double press" simulation mode. Each case also carries expected level/rest/advice that the (absent) tests verify, so update both when changing the alert rules.
- `alert_screen.h`, `status_icon.h`, `texts.h`: details screen, level icon, and bilingual strings (Spanish default / English) accessed via `texts()`.
- `phone_link.h`: plain C++, tested on the host. A new phone types the random code of the display once; later its 16-byte key identifies it. Also holds the board name. `handlePhoneLink()` in the `.ino` runs it from the main loop and saves `phones` and `name` in `Preferences`. Readings go only to a linked phone.
- `night_history.h`: plain C++, tested on the host. Last 30 nights and their messages. Deleting a night calculates the trip again with the others, from the state before the oldest one. The board has no clock: the app sends the time. `storeNight()` in the `.ino` is the only way to record a night, from BOOT or from the app.
- `ble_packet.h` / `ble_server.h`: fixed 20-byte little-endian notification packet (layout documented at the top of `ble_packet.h`) and the BLE GATT server. The packet format is shared with the mobile app's `SensorPacket.kt`: changing the layout requires bumping `PACKET_VERSION` and updating the app.

## Things to know

- Altitude comes from `altitudeFromPressure()` using the hard-coded `SEA_LEVEL_HPA` (QNH) constant in the `.ino`; it must be recalibrated by hand for accurate altitude (last calibrated 2026-12-29 at 2544 m).
- The only input is the BOOT button (plus an optional external one, see `board_config.h`), handled by an ISR (`onButtonEdge`) that counts presses plus blocking polling in `handleButton()`: short press = alert details, hold 3 s = record a night ("I slept here"), double press = simulation mode, triple press = toggle language. Gesture handling blocks the loop with `delay`.
- Persistence uses `Preferences` namespace `"altitude"` (keys `trip`, `nights`, `language`, `phones`, `name`). `TripState` and `SavedNights` are stored as raw bytes and rejected on size mismatch, so changing the struct resets saved trips. Saves are throttled by `SAVE_STEP_M` to limit flash writes.
- In simulation mode (`demoIndex >= 0`) the display and BLE packet show the simulated day, flagged via `simulatedCase`; nothing is recorded.
- Pins live in `board_config.h`, chosen by chip: ESP32 (SDA 21, SCL 22, BOOT 0), ESP32-C3 Super Mini (SDA 6, SCL 7, BOOT 9, optional external button 3) and ESP32-S3 (untested). `../check.sh --boards` compiles all of them. The C3 uses NimBLE, the ESP32 Bluedroid. OLED at 0x3C, AHT20 at 0x38, BMP280 at 0x76/0x77. The bus runs at 100 kHz deliberately.
