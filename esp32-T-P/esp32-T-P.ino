// Temperature and altitude on a 0.96" OLED (128x64, I2C) with an ESP32
// and an AHT20 + BMP280 module, with preventive altitude alerts.
// Required library (Library Manager): "U8g2" by oliver (olikraus).
//
// Wiring, same four pins for the OLED and the sensor module:
//   VCC -> 3V3 | GND -> GND | SDA and SCL -> see board_config.h
//     ESP32 DevKit V1:     SDA -> D21 | SCL -> D22
//     ESP32-C3 Super Mini: SDA -> 6   | SCL -> 7
//
// BOOT button, or the optional external one:
//   short press      -> show or close the alert details
//   hold 3 seconds   -> "I slept here": do it every morning, before moving
//   triple press     -> switch the display between Spanish and English
//
// The mobile app can record or delete a night too, and shows the recorded ones
// (night_history.h).
//
// The mobile app can simulate days (demo_cases.h). The simulation ends from the
// app, by holding BOOT, when the app disconnects, or after 2 minutes without
// changing the case. Nothing is recorded.

#include <Arduino.h>
#include <Wire.h>
#include <U8g2lib.h>
#include <Preferences.h>
#include <math.h>
#include "board_config.h"
#include "sensors.h"
#include "altitude_alert.h"
#include "alert_screen.h"
#include "ble_server.h"
#include "demo_cases.h"
#include "night_history.h"
#include "phone_link.h"
#include "status_icon.h"
#include "texts.h"

const uint8_t OLED_ADDRESS = 0x3C;
const uint32_t REFRESH_MS = 1000;

const uint32_t USB_WAIT_MS = 2000;               // for the Serial Monitor to reconnect
const uint32_t DEBOUNCE_MS = 50;
const uint32_t HOLD_HINT_MS = 700;               // shows what holding will do
const uint32_t HOLD_MS = 3000;
const uint32_t RESULT_MS = 2000;
const uint32_t NAME_MS = 2500;                   // board name at startup
const uint32_t NEXT_PRESS_MS = 350;              // longest wait for another press
const uint32_t DEMO_HOLD_MS = 1000;              // ends the simulation
const uint32_t DEMO_TIMEOUT_MS = 120000;
const uint32_t LINK_TIMEOUT_MS = 90000;           // to type the code in the app
const uint32_t DAY_MS = 24UL * 60 * 60 * 1000;
const uint32_t NIGHT_MESSAGE_MS = 40;             // between nights sent to the app
const int SAVE_STEP_M = 10;                      // fewer flash writes on the way up

// Current sea-level pressure (QNH) in hPa. It changes with the weather: set it
// to the value reported by a nearby airport to get an accurate altitude.
const float SEA_LEVEL_HPA = 1021.2f;  // calibrated 2026-12-29 at 2544 m

U8G2_SSD1306_128X64_NONAME_F_HW_I2C display(U8G2_R0, U8X8_PIN_NONE, SCL_PIN, SDA_PIN);
Aht20 aht20;
Bmp280 bmp280;

Preferences preferences;
TripTracker trip;
MedianFilter altitudeFilter;
AlertScreen alertScreen(display);
BleLink bleLink;
PhoneLink phoneLink;
NightHistory nightHistory;

float temperature = NAN;
float altitude = NAN;
float pressure = NAN;
Alert currentAlert = {LEVEL_OK, false, ADVICE_NONE};
bool alertVisible = false;
uint32_t lastNightAt = 0;
uint32_t previousNightAt = 0;  // if the last night is deleted
int nextNightToSend = -1;      // -1 when the app already has every night
int32_t savedMaxAltitude = 0;
int demoIndex = -1;  // simulated case on screen, -1 for the real readings
uint32_t demoStartedAt = 0;
uint32_t sessionStartedAt = 0;

volatile int buttonPresses = 0;
volatile uint32_t lastButtonEdge = 0;

float altitudeFromPressure(float hPa) {
  return 44330.0f * (1.0f - powf(hPa / SEA_LEVEL_HPA, 0.1903f));
}

void drawValue(const char *label, const char *value, int top) {
  display.setFont(u8g2_font_6x12_tf);
  display.drawUTF8(0, top + 9, label);
  display.setFont(u8g2_font_logisoso16_tf);
  display.drawUTF8(0, top + 29, value);
}

// Shown instead of the readings while a new phone is being linked.
void showLinkCode() {
  char code[8];
  snprintf(code, sizeof(code), "%04u", (unsigned)phoneLink.shownCode());
  display.clearBuffer();
  display.setFont(u8g2_font_6x12_tf);
  display.drawUTF8(0, 12, texts().linkCodeLabel);
  display.setFont(u8g2_font_logisoso16_tf);
  display.drawStr((128 - display.getStrWidth(code)) / 2, 46, code);
  display.sendBuffer();
}

void showReadings() {
  if (phoneLink.shownCode() != 0) {
    showLinkCode();
    return;
  }
  const bool demo = demoIndex >= 0;
  float shownAltitude = altitude;
  uint8_t level = trip.ready() && !isnan(altitude) ? (uint8_t)currentAlert.level : LEVEL_UNKNOWN;
  char label[24];
  snprintf(label, sizeof(label), "%s", texts().altitude);
  if (demo) {
    const DayInput &day = DEMO_CASES[demoIndex].day;
    shownAltitude = day.sleepAltitude;
    level = evaluateDay(day).level;
    // Always marked, so that a simulated altitude is never taken for a real one.
    snprintf(label, sizeof(label), texts().simulatedFormat, demoIndex + 1, DEMO_CASE_COUNT);
  }

  char temperatureText[16] = "--";
  char altitudeText[16] = "--";
  if (!isnan(temperature)) snprintf(temperatureText, sizeof(temperatureText), "%.1f°C", temperature);
  if (!isnan(shownAltitude)) snprintf(altitudeText, sizeof(altitudeText), "%.0f m", shownAltitude);

  display.clearBuffer();
  drawValue(texts().temperature, temperatureText, 0);
  drawValue(label, altitudeText, 33);
  drawStatusIcon(display, 108, 32, level);
  display.sendBuffer();
}

// Prints every I2C device that answers on the given pins.
// Expected: 0x3C (OLED), 0x38 (AHT20) and 0x77 or 0x76 (BMP280).
void scanBus(const char *label, uint8_t sda, uint8_t scl) {
  Wire.begin(sda, scl, 100000);
  Wire.setTimeOut(5);
  Serial.printf("I2C scan, %s:", label);
  int found = 0;
  for (uint8_t address = 0x08; address < 0x78; address++) {
    Wire.beginTransmission(address);
    if (Wire.endTransmission() == 0) {
      Serial.printf(" 0x%02X", address);
      found++;
    }
  }
  Serial.println(found ? "" : " nothing found");
  Wire.end();
  Wire.setTimeOut(50);  // back to the default, display transfers need it
}

// Starts the display again if it was unplugged and came back.
void checkDisplay() {
  static bool displayReady = true;  // setup() already started it
  Wire.beginTransmission(OLED_ADDRESS);
  bool answers = Wire.endTransmission() == 0;
  if (!answers) Serial.println("OLED not responding: check the wiring");
  if (answers && !displayReady) {
    display.begin();
    alertScreen.redraw();
  }
  displayReady = answers;
}

// True while BOOT or the optional external button is pressed. Both connect to GND.
bool IRAM_ATTR buttonDown() {
  return digitalRead(BOOT_BUTTON_PIN) == LOW ||
         (EXTRA_BUTTON_PIN != NO_PIN && digitalRead(EXTRA_BUTTON_PIN) == LOW);
}

// Catches short presses while the loop is busy with the sensors or the display.
void IRAM_ATTR onButtonEdge() {
  uint32_t now = millis();
  if (buttonDown() && now - lastButtonEdge > DEBOUNCE_MS) {
    buttonPresses = buttonPresses + 1;
  }
  lastButtonEdge = now;
}

void beginButton(int8_t pin) {
  if (pin == NO_PIN) return;
  pinMode(pin, INPUT_PULLUP);
  attachInterrupt(digitalPinToInterrupt(pin), onButtonEdge, CHANGE);
}

void loadTrip() {
  preferences.begin("altitude", false);
  TripState saved;
  if (preferences.getBytesLength("trip") == sizeof(saved) &&
      preferences.getBytes("trip", &saved, sizeof(saved)) == sizeof(saved)) {
    trip.state = saved;
    savedMaxAltitude = saved.maxAltitude;
  }
  SavedNights nights;
  if (preferences.getBytesLength("history") == sizeof(nights) &&
      preferences.getBytes("history", &nights, sizeof(nights)) == sizeof(nights) &&
      nights.count <= MAX_NIGHTS) {
    nightHistory.saved = nights;
  }
  setLanguage((Language)preferences.getUChar("language", SPANISH));

  LinkedPhones phones;
  if (preferences.getBytesLength("phones") == sizeof(phones) &&
      preferences.getBytes("phones", &phones, sizeof(phones)) == sizeof(phones) &&
      phones.count <= MAX_PHONES) {
    phoneLink.phones = phones;
  }
  if (!preferences.isKey("name") ||
      preferences.getString("name", phoneLink.name, sizeof(phoneLink.name)) == 0) {
    defaultBoardName(phoneLink.name, sizeof(phoneLink.name));
  }
}

// Switches the display between Spanish and English and remembers the choice.
void changeLanguage() {
  switchLanguage();
  preferences.putUChar("language", currentLanguage());
  Serial.printf("Language: %s\n", currentLanguage() == ENGLISH ? "English" : "Spanish");
  showMessage(texts().languageLabel, texts().languageName, "");
  delay(RESULT_MS);
  takeButtonPresses();
  updateDetails();
  closeAlert();
}

bool saveTrip() {
  savedMaxAltitude = trip.state.maxAltitude;
  return preferences.putBytes("trip", &trip.state, sizeof(trip.state)) == sizeof(trip.state);
}

bool saveNights() {
  return preferences.putBytes("history", &nightHistory.saved, sizeof(nightHistory.saved)) ==
         sizeof(nightHistory.saved);
}

// Seconds since the board started, from 1.
uint32_t uptimeSeconds() { return esp_timer_get_time() / 1000000 + 1; }

void showAlert() {
  alertVisible = true;
  alertScreen.start(millis());
}

void closeAlert() {
  alertVisible = false;
  showReadings();
}

// Fills the details screen with the simulated day or with the real one.
void updateDetails() {
  if (demoIndex >= 0) {
    const DemoCase &demo = DEMO_CASES[demoIndex];
    const TripState state = {true, demo.day.originAltitude, demo.day.maxAltitude,
                             demo.day.nightsAbove2500, demo.day.accumulatedAscent};
    alertScreen.setContent(evaluateDay(demo.day), demo.day, state, false,
                           demo.names[currentLanguage()]);
  } else {
    alertScreen.setContent(currentAlert, trip.today(), trip.state,
                           millis() - lastNightAt >= DAY_MS, nullptr);
  }
}

// Sends to the app what the display shows: the simulated day or the real one.
void sendToApp() {
  PacketData data = {};
  data.temperature = temperature;
  data.pressure = pressure;
  if (demoIndex >= 0) {
    data.day = DEMO_CASES[demoIndex].day;
    data.altitude = data.day.sleepAltitude;
    data.alert = evaluateDay(data.day);
    data.hasOrigin = true;
    data.simulatedCase = demoIndex + 1;
  } else {
    data.altitude = trip.ready() ? altitude : NAN;
    data.day = trip.today();
    data.alert = currentAlert;
    data.hasOrigin = trip.state.hasOrigin;
    data.nightOverdue = millis() - lastNightAt >= DAY_MS;
  }
  bleLink.send(data);
}

void updateAlert() {
  currentAlert = evaluateDay(trip.today());
  updateDetails();
}

// Shows a simulated case. Past the last one, goes back to the real readings.
void showDemoCase(int index) {
  demoIndex = index < DEMO_CASE_COUNT ? index : -1;
  demoStartedAt = millis();
  if (demoIndex >= 0) {
    const DemoCase &demo = DEMO_CASES[demoIndex];
    Serial.printf("Simulation %d/%d: %s | Slept: %d m | Max: %d m | Sleeps: %d m | Level: %d\n",
                  demoIndex + 1, DEMO_CASE_COUNT, demo.names[ENGLISH], demo.day.originAltitude,
                  demo.day.maxAltitude, demo.day.sleepAltitude, evaluateDay(demo.day).level);
  } else {
    Serial.println("Simulation ended");
  }
  updateDetails();
  closeAlert();
  sendToApp();
}

// Links new phones with the code of the display and changes the name of the board.
void handlePhoneLink() {
  const uint32_t codeBefore = phoneLink.shownCode();
  if (bleLink.takeSessionChange()) {
    phoneLink.startSession();
    sessionStartedAt = millis();
  }

  uint8_t message[LINK_MESSAGE_SIZE];
  const size_t size = bleLink.takeLinkMessage(message);
  if (size > 0) {
    const LinkStatus status = phoneLink.handle(message, size, esp_random());
    if (phoneLink.phonesChanged) {
      phoneLink.phonesChanged = false;
      preferences.putBytes("phones", &phoneLink.phones, sizeof(phoneLink.phones));
      Serial.println("Bluetooth: new phone linked");
    }
    if (phoneLink.nameChanged) {
      phoneLink.nameChanged = false;
      preferences.putString("name", phoneLink.name);
      Serial.printf("Bluetooth name: %s\n", phoneLink.name);
    }
    uint8_t answer[LINK_MESSAGE_SIZE];
    bleLink.answerLink(answer, phoneLink.encodeAnswer(status, answer), phoneLink.linked());
  }

  // A phone that is not linked must not keep the only connection.
  if (bleLink.isConnected() && !phoneLink.linked() && millis() - sessionStartedAt >= LINK_TIMEOUT_MS) {
    sessionStartedAt = millis();
    bleLink.disconnectPhone();
  }

  const uint32_t code = phoneLink.shownCode();
  if (code == codeBefore) return;
  if (codeBefore == 0) closeAlert();  // the code is more urgent than the details
  else showReadings();
}

// "I slept here": closes the day. Returns false if it could not be saved.
bool storeNight(bool fromApp) {
  nightHistory.record(trip, fromApp, uptimeSeconds());
  previousNightAt = lastNightAt;
  lastNightAt = millis();
  return saveNightChange();
}

bool deleteNight(int index) {
  if (index == nightHistory.saved.count - 1) lastNightAt = previousNightAt;
  nightHistory.remove(index, trip);
  return saveNightChange();
}

// Saves a night that was recorded or deleted, and shares it with the app.
bool saveNightChange() {
  const bool tripSaved = saveTrip();
  const bool nightsSaved = saveNights();
  updateAlert();
  nextNightToSend = 0;
  return tripSaved && nightsSaved;
}

bool canRecordFromApp() {
  // A simulated night is never recorded.
  return demoIndex < 0 && trip.ready() && !isnan(altitude) &&
         !nightHistory.hasRecentNight(uptimeSeconds());
}

bool recordFromApp() {
  if (!canRecordFromApp()) return false;
  if (storeNight(true)) return true;
  deleteNight(nightHistory.saved.count - 1);  // it would be lost with the next power cut
  return false;
}

bool deleteFromApp(const uint8_t *request) {
  const int index = nightHistory.find(request);
  return demoIndex < 0 && index >= 0 && deleteNight(index);
}

// Returns false if the night could not be recorded, deleted or dated.
bool applyHistoryRequest(const uint8_t *request) {
  switch (request[0]) {
    case REQUEST_RECORD: return recordFromApp();
    case REQUEST_DELETE: return deleteFromApp(request);
    case REQUEST_DATE:
    case REQUEST_ANY_DATE: return nightHistory.changeDate(request, uptimeSeconds()) && saveNights();
    default: return true;  // it only asks for the history
  }
}

// Records, deletes or dates a night for the app, and sends it the history.
void handleHistoryRequest() {
  uint8_t request[DATE_REQUEST_SIZE];
  if (!bleLink.takeHistoryRequest(request)) return;
  if (nightHistory.setClock(requestTime(request), uptimeSeconds())) saveNights();

  if (!applyHistoryRequest(request)) {
    const uint8_t answer[] = {HISTORY_REJECTED};
    bleLink.sendHistory(answer, sizeof(answer));
  } else if (request[0] == REQUEST_RECORD || request[0] == REQUEST_DELETE) {
    Serial.printf("Night %s from the app\n", request[0] == REQUEST_RECORD ? "recorded" : "deleted");
    sendToApp();
    if (!alertVisible) showReadings();
  }
  nextNightToSend = 0;
}

// One night at a time: many messages at once could be lost.
void sendNights() {
  static uint32_t lastSentAt = 0;
  if (nextNightToSend < 0 || millis() - lastSentAt < NIGHT_MESSAGE_MS) return;
  if (!bleLink.phoneLinked()) {
    nextNightToSend = -1;  // the app asks for them when it connects
    return;
  }
  lastSentAt = millis();
  if (nightHistory.saved.count == 0) {
    const uint8_t answer[] = {HISTORY_EMPTY};
    bleLink.sendHistory(answer, sizeof(answer));
    nextNightToSend = -1;
    return;
  }
  uint8_t message[NIGHT_MESSAGE_SIZE];
  nightHistory.encodeNight(nextNightToSend, message);
  bleLink.sendHistory(message, sizeof(message));
  if (++nextNightToSend >= nightHistory.saved.count) nextNightToSend = -1;
}

void handleSimulationRequest() {
  int request = bleLink.takeSimulationRequest();
  if (request > 0) showDemoCase(request - 1);
  else if (request == 0 && demoIndex >= 0) showDemoCase(DEMO_CASE_COUNT);
}

void readSensors() {
  temperature = aht20.readTemperature();
  pressure = bmp280.readPressure();
  altitude = isnan(pressure) ? NAN : altitudeFromPressure(pressure);

  if (isnan(temperature)) Serial.println("AHT20 not responding: check the wiring");
  if (isnan(pressure)) Serial.println("BMP280 not responding: check the wiring");
  Serial.printf("Temperature: %.1f C | Pressure: %.1f hPa | Altitude: %.0f m\n",
                temperature, pressure, altitude);
  if (isnan(altitude)) return;

  float filtered = altitudeFilter.add(altitude);
  if (!altitudeFilter.full()) return;
  trip.update(filtered);
  if (trip.state.maxAltitude >= savedMaxAltitude + SAVE_STEP_M) saveTrip();

  updateAlert();
  Serial.printf("Alert level: %d | Rest night: %s\n", currentAlert.level,
                currentAlert.suggestRestNight ? "yes" : "no");
}

void showMessage(const char *line1, const char *line2, const char *line3) {
  display.clearBuffer();
  display.setFont(u8g2_font_6x12_tf);
  display.drawUTF8(0, 16, line1);
  display.drawUTF8(0, 36, line2);
  display.drawUTF8(0, 56, line3);
  display.sendBuffer();
}

int takeButtonPresses() {
  noInterrupts();
  int presses = buttonPresses;
  buttonPresses = 0;
  interrupts();
  return presses;
}

// Returns once the gesture ends: one or three presses, or hold.
void handleButton() {
  int presses = takeButtonPresses();
  if (presses == 0) return;
  uint32_t start = millis();
  int shownSeconds = 0;
  while (buttonDown()) {
    uint32_t held = millis() - start;
    if (demoIndex >= 0) {  // a simulated night is never recorded
      if (held >= DEMO_HOLD_MS) {
        showDemoCase(DEMO_CASE_COUNT);
        while (buttonDown()) delay(10);
        return;
      }
      delay(10);
      continue;
    }
    if (held >= HOLD_MS) {
      recordNight();
      return;
    }
    int seconds = (HOLD_MS - held + 999) / 1000;
    if (held >= HOLD_HINT_MS && seconds != shownSeconds) {
      shownSeconds = seconds;
      char text[24];
      snprintf(text, sizeof(text), texts().recordingFormat, seconds);
      showMessage(texts().sleptHereQuestion, text, texts().releaseToCancel);
    }
    delay(10);
  }

  if (shownSeconds > 0) {  // cancelled: back to the same screen
    if (alertVisible) alertScreen.redraw();
    else showReadings();
    return;
  }

  uint32_t lastPress = millis();
  while (presses < 3 && millis() - lastPress < NEXT_PRESS_MS) {
    int more = takeButtonPresses();
    presses += more;
    if (more > 0 || buttonDown()) lastPress = millis();
    delay(5);
  }
  while (buttonDown()) delay(10);

  if (presses >= 3) {
    changeLanguage();
  } else if (presses == 2) {
    return;  // not used, most likely an incomplete triple press
  } else if (alertVisible) {
    closeAlert();
  } else if (demoIndex >= 0 || trip.ready()) {
    showAlert();
  }
}

void recordNight() {
  if (!trip.ready() || isnan(altitude)) {
    showMessage(texts().noAltitude, texts().notRecorded, texts().checkSensor);
  } else {
    const bool saved = storeNight(false);
    char text[24];
    snprintf(text, sizeof(text), texts().sleptAtFormat, trip.currentAltitude());
    showMessage(saved ? texts().nightRecorded : texts().saveFailed, text, texts().newDay);
  }
  delay(RESULT_MS);
  while (buttonDown()) delay(10);
  takeButtonPresses();
  closeAlert();
}

void setup() {
  Serial.begin(115200);
#if ARDUINO_USB_CDC_ON_BOOT
  // The USB port of the chip itself disappears on every reset: without this
  // wait the first messages would be lost. On a charger it only delays startup.
  while (!Serial && millis() < USB_WAIT_MS) delay(10);
#endif
  delay(200);  // let the sensors power up
  Serial.println();
  scanBus("normal wiring", SDA_PIN, SCL_PIN);
  scanBus("SDA/SCL swapped", SCL_PIN, SDA_PIN);

  display.setBusClock(100000);              // slower bus, more tolerant of long wires
  display.setI2CAddress(OLED_ADDRESS * 2);  // U8g2 expects the address shifted
  display.begin();                          // also starts Wire on SDA_PIN / SCL_PIN

  loadTrip();
  bleLink.begin(phoneLink.name);
  beginButton(BOOT_BUTTON_PIN);
  beginButton(EXTRA_BUTTON_PIN);

  // The app lists the boards by this name.
  Serial.printf("Bluetooth name: %s\n", phoneLink.name);
  showMessage(texts().boardLabel, phoneLink.name, "");
  delay(NAME_MS);
}

void loop() {
  static uint32_t lastRead = millis() - REFRESH_MS;

  handleButton();
  handlePhoneLink();
  handleSimulationRequest();
  handleHistoryRequest();
  sendNights();
  if (demoIndex >= 0 && millis() - demoStartedAt >= DEMO_TIMEOUT_MS) showDemoCase(DEMO_CASE_COUNT);
  if (millis() - lastRead >= REFRESH_MS) {
    lastRead = millis();
    checkDisplay();
    readSensors();
    sendToApp();
    if (!alertVisible) showReadings();
  }
  if (alertVisible && phoneLink.shownCode() == 0) {
    alertScreen.draw(millis());
    if (alertScreen.finished()) closeAlert();
  }
  delay(5);
}
