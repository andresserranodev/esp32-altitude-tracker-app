// Temperature and altitude on a 0.96" OLED (128x64, I2C) with an ESP32
// and an AHT20 + BMP280 module.
// Required library (Library Manager): "U8g2" by oliver (olikraus).
//
// Wiring, same four pins for the OLED and the sensor module:
//   VCC -> 3V3 | GND -> GND | SDA -> D21 | SCL -> D22

#include <Arduino.h>
#include <Wire.h>
#include <U8g2lib.h>
#include <math.h>
#include "sensors.h"

const uint8_t SDA_PIN = 21;
const uint8_t SCL_PIN = 22;
const uint8_t OLED_ADDRESS = 0x3C;
const uint32_t REFRESH_MS = 1000;

// Current sea-level pressure (QNH) in hPa. It changes with the weather: set it
// to the value reported by a nearby airport to get an accurate altitude.
const float SEA_LEVEL_HPA = 1021.2f;  // calibrated 2026-12-29 at 2544 m

U8G2_SSD1306_128X64_NONAME_F_HW_I2C display(U8G2_R0, U8X8_PIN_NONE, SCL_PIN, SDA_PIN);
Aht20 aht20;
Bmp280 bmp280;

float altitudeFromPressure(float hPa) {
  return 44330.0f * (1.0f - powf(hPa / SEA_LEVEL_HPA, 0.1903f));
}

void drawValue(const char *label, const char *value, int top) {
  display.setFont(u8g2_font_6x12_tf);
  display.drawUTF8(0, top + 9, label);
  display.setFont(u8g2_font_logisoso16_tf);
  display.drawUTF8(128 - display.getUTF8Width(value), top + 29, value);
}

void showReadings(float temperature, float altitude) {
  char temperatureText[16] = "--";
  char altitudeText[16] = "--";
  if (!isnan(temperature)) snprintf(temperatureText, sizeof(temperatureText), "%.1f°C", temperature);
  if (!isnan(altitude)) snprintf(altitudeText, sizeof(altitudeText), "%.0f m", altitude);

  display.clearBuffer();
  drawValue("Temperatura", temperatureText, 0);
  drawValue("Altitud", altitudeText, 33);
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
  if (answers && !displayReady) display.begin();
  displayReady = answers;
}

void setup() {
  Serial.begin(115200);
  delay(200);  // let the sensors power up
  Serial.println();
  scanBus("normal wiring", SDA_PIN, SCL_PIN);
  scanBus("SDA/SCL swapped", SCL_PIN, SDA_PIN);

  display.setBusClock(100000);              // slower bus, more tolerant of long wires
  display.setI2CAddress(OLED_ADDRESS * 2);  // U8g2 expects the address shifted
  display.begin();                          // also starts Wire on SDA_PIN / SCL_PIN
}

void loop() {
  float temperature = aht20.readTemperature();
  float pressure = bmp280.readPressure();
  float altitude = isnan(pressure) ? NAN : altitudeFromPressure(pressure);

  checkDisplay();
  showReadings(temperature, altitude);

  if (isnan(temperature)) Serial.println("AHT20 not responding: check the wiring");
  if (isnan(pressure)) Serial.println("BMP280 not responding: check the wiring");
  Serial.printf("Temperature: %.1f C | Pressure: %.1f hPa | Altitude: %.0f m\n",
                temperature, pressure, altitude);
  delay(REFRESH_MS);
}
