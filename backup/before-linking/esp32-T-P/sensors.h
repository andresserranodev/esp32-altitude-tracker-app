// Minimal I2C drivers for the AHT20 (temperature) and BMP280 (pressure).
// Only the Wire library is needed.
#pragma once

#include <Arduino.h>
#include <Wire.h>
#include <math.h>

inline bool i2cWrite(uint8_t address, const uint8_t *data, size_t length) {
  Wire.beginTransmission(address);
  Wire.write(data, length);
  return Wire.endTransmission() == 0;
}

inline bool i2cRead(uint8_t address, uint8_t *data, size_t length) {
  if (Wire.requestFrom(address, (uint8_t)length) != length) return false;
  for (size_t i = 0; i < length; i++) data[i] = Wire.read();
  return true;
}

class Aht20 {
 public:
  bool begin() {
    ready = false;
    uint8_t status;
    if (!i2cRead(ADDRESS, &status, 1)) return false;
    if ((status & 0x18) != 0x18) {  // not calibrated yet
      const uint8_t init[] = {0xBE, 0x08, 0x00};
      if (!i2cWrite(ADDRESS, init, sizeof(init))) return false;
      delay(10);
    }
    ready = true;
    return true;
  }

  // Returns degrees Celsius, or NAN if the sensor does not answer.
  float readTemperature() {
    if (!ready && !begin()) return NAN;
    ready = false;  // set again only after a good reading

    const uint8_t trigger[] = {0xAC, 0x33, 0x00};
    if (!i2cWrite(ADDRESS, trigger, sizeof(trigger))) return NAN;
    delay(85);

    uint8_t d[7];
    if (!i2cRead(ADDRESS, d, sizeof(d))) return NAN;
    if ((d[0] & 0x80) || crc8(d, 6) != d[6]) return NAN;

    ready = true;
    uint32_t raw = ((uint32_t)(d[3] & 0x0F) << 16) | ((uint32_t)d[4] << 8) | d[5];
    return raw * 200.0f / 1048576.0f - 50.0f;
  }

 private:
  static const uint8_t ADDRESS = 0x38;
  bool ready = false;

  static uint8_t crc8(const uint8_t *data, size_t length) {
    uint8_t crc = 0xFF;
    for (size_t i = 0; i < length; i++) {
      crc ^= data[i];
      for (uint8_t bit = 0; bit < 8; bit++) {
        crc = (crc & 0x80) ? (crc << 1) ^ 0x31 : crc << 1;
      }
    }
    return crc;
  }
};

class Bmp280 {
 public:
  // Tries both possible addresses.
  bool begin() {
    ready = beginAt(0x77) || beginAt(0x76);
    return ready;
  }

  // Returns hPa, or NAN if the sensor does not answer.
  float readPressure() {
    if (!ready && !begin()) return NAN;
    ready = false;  // set again only after a good reading

    uint8_t d[6];
    if (!readRegisters(0xF7, d, sizeof(d))) return NAN;
    int32_t rawP = ((int32_t)d[0] << 12) | ((int32_t)d[1] << 4) | (d[2] >> 4);
    int32_t rawT = ((int32_t)d[3] << 12) | ((int32_t)d[4] << 4) | (d[5] >> 4);
    if (rawP == 0x80000 || rawT == 0x80000) return NAN;  // no measurement yet

    float pressure = compensate(rawT, rawP);
    ready = !isnan(pressure);
    return pressure;
  }

 private:
  uint8_t address = 0;
  bool ready = false;
  uint16_t t1 = 0, p1 = 0;
  int16_t t[2] = {};  // dig_T2..dig_T3
  int16_t p[8] = {};  // dig_P2..dig_P9

  bool readRegisters(uint8_t reg, uint8_t *data, size_t length) {
    return i2cWrite(address, &reg, 1) && i2cRead(address, data, length);
  }

  bool writeRegister(uint8_t reg, uint8_t value) {
    const uint8_t data[] = {reg, value};
    return i2cWrite(address, data, sizeof(data));
  }

  bool beginAt(uint8_t candidate) {
    address = candidate;
    uint8_t id;
    if (!readRegisters(0xD0, &id, 1)) return false;
    if (id != 0x58 && id != 0x60) return false;  // BMP280 or BME280

    if (!writeRegister(0xE0, 0xB6)) return false;  // soft reset
    delay(10);

    uint8_t c[24];
    if (!readRegisters(0x88, c, sizeof(c))) return false;
    t1 = c[0] | (c[1] << 8);
    for (int i = 0; i < 2; i++) t[i] = (int16_t)(c[2 + 2 * i] | (c[3 + 2 * i] << 8));
    p1 = c[6] | (c[7] << 8);
    for (int i = 0; i < 8; i++) p[i] = (int16_t)(c[8 + 2 * i] | (c[9 + 2 * i] << 8));

    // 62.5 ms standby with filter x16, then temperature x2, pressure x16, normal mode.
    if (!writeRegister(0xF5, 0x30) || !writeRegister(0xF4, 0x57)) return false;
    delay(100);  // first measurement
    return true;
  }

  // Compensation formulas from the Bosch BMP280 datasheet.
  float compensate(int32_t rawT, int32_t rawP) const {
    double a = (rawT / 16384.0 - t1 / 1024.0) * t[0];
    double b = rawT / 131072.0 - t1 / 8192.0;
    double fine = a + b * b * t[1];

    double v1 = fine / 2.0 - 64000.0;
    double v2 = v1 * v1 * p[4] / 32768.0;
    v2 += v1 * p[3] * 2.0;
    v2 = v2 / 4.0 + p[2] * 65536.0;
    v1 = (p[1] * v1 * v1 / 524288.0 + p[0] * v1) / 524288.0;
    v1 = (1.0 + v1 / 32768.0) * p1;
    if (v1 == 0.0) return NAN;

    double pressure = (1048576.0 - rawP - v2 / 4096.0) * 6250.0 / v1;
    v1 = p[7] * pressure * pressure / 2147483648.0;
    v2 = pressure * p[6] / 32768.0;
    pressure += (v1 + v2 + p[5]) / 16.0;
    return pressure / 100.0;
  }
};
