// Format of the Bluetooth message, shared with the mobile app
// (Altitudtracker/.../SensorPacket.kt). Plain C++ so that the tests can run it.
//
// 20 bytes, the most that fits in one notification without negotiating a
// larger size. Numbers are little-endian.
//
//   0  version (1)              8  origin, m, int16
//   1  flags                   10  highest point, m, int16
//   2  level, 0 = unknown      12  sleeping altitude, m, int16
//   3  sea level advice        14  accumulated ascent, m, int16
//   4  temperature, 0.1 C      16  pressure, 0.1 hPa, uint16
//   6  altitude, m, int16      18  nights above 2500 m
//                              19  simulated case, from 1; 0 = real data
//
// The app can send one byte to choose the simulated case, from 1. Zero, or a
// number after the last case, goes back to the real readings.
#pragma once

#include <math.h>
#include <stddef.h>
#include <stdint.h>

#include "altitude_alert.h"

const size_t PACKET_SIZE = 20;
const uint8_t PACKET_VERSION = 1;

enum PacketFlag : uint8_t {
  FLAG_TEMPERATURE = 1 << 0,  // the temperature is valid
  FLAG_ALTITUDE = 1 << 1,     // altitude, pressure and level are valid
  FLAG_ORIGIN = 1 << 2,       // at least one night was recorded
  FLAG_REST_NIGHT = 1 << 3,
  FLAG_NIGHT_OVERDUE = 1 << 4,
};

struct PacketData {
  float temperature;  // NAN if the sensor does not answer
  float altitude;     // NAN if there is no altitude yet
  float pressure;
  DayInput day;
  Alert alert;
  bool hasOrigin;
  bool nightOverdue;
  uint8_t simulatedCase;
};

inline void putInt16(uint8_t *out, long value) {
  if (value > 32767) value = 32767;
  if (value < -32768) value = -32768;
  out[0] = value & 0xFF;
  out[1] = (value >> 8) & 0xFF;
}

inline void encodePacket(const PacketData &data, uint8_t (&out)[PACKET_SIZE]) {
  const bool hasTemperature = !isnan(data.temperature);
  const bool hasAltitude = !isnan(data.altitude);
  const long pressure = isnan(data.pressure) ? 0 : lroundf(data.pressure * 10);

  out[0] = PACKET_VERSION;
  out[1] = (hasTemperature ? FLAG_TEMPERATURE : 0) | (hasAltitude ? FLAG_ALTITUDE : 0) |
           (data.hasOrigin ? FLAG_ORIGIN : 0) |
           (hasAltitude && data.alert.suggestRestNight ? FLAG_REST_NIGHT : 0) |
           (data.nightOverdue ? FLAG_NIGHT_OVERDUE : 0);
  out[2] = hasAltitude ? data.alert.level : 0;
  out[3] = hasAltitude ? data.alert.advice : 0;
  putInt16(out + 4, hasTemperature ? lroundf(data.temperature * 10) : 0);
  putInt16(out + 6, hasAltitude ? lroundf(data.altitude) : 0);
  putInt16(out + 8, data.day.originAltitude);
  putInt16(out + 10, data.day.maxAltitude);
  putInt16(out + 12, data.day.sleepAltitude);
  putInt16(out + 14, data.day.accumulatedAscent);
  putInt16(out + 16, pressure);
  out[18] = data.day.nightsAbove2500 > 255 ? 255 : data.day.nightsAbove2500;
  out[19] = data.simulatedCase;
}
