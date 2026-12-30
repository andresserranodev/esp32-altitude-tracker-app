// History of the recorded nights, and the messages that share it with the mobile
// app (Altitudtracker/.../HistoryProtocol.kt). Plain C++ so that the tests can run it.
//
// The board has no clock of its own: the app sends the time in every request. A
// night recorded before that gets its date when the app connects, unless the
// board was turned off in between. Then its date stays unknown.
//
// From the app, 5 bytes, numbers in little-endian:
//   0  request (HistoryRequest)
//   1  current time, seconds since 1970, uint32
// REQUEST_DELETE, REQUEST_DATE and REQUEST_ANY_DATE also say which night:
//   5  position, 0 = newest     8  its date now, uint32, 0 = unknown
//   6  its altitude, m, int16
// and the last two end with the new date:
//  12  new date, uint32
// The altitude and the date avoid changing another night if a new one was just recorded.
//
// The board answers with every night, the newest first, one message each:
//   0  HISTORY_NIGHT            5  sleeping altitude, m, int16
//   1  number of nights         7  highest point of that day, m, int16
//   2  position, 0 = newest     9  origin, m, int16
//   3  flags                   11  date, seconds since 1970, uint32, 0 = unknown
//   4  level of that day
// or with a single byte: HISTORY_EMPTY or HISTORY_REJECTED.
#pragma once

#include <stddef.h>
#include <stdint.h>
#include <string.h>

#include "altitude_alert.h"
#include "ble_packet.h"

const uint8_t MAX_NIGHTS = 30;
const size_t HISTORY_REQUEST_SIZE = 5;
const size_t DELETE_REQUEST_SIZE = 12;
const size_t DATE_REQUEST_SIZE = 16;  // the longest one
const size_t NIGHT_MESSAGE_SIZE = 15;
// The app cannot record two nights closer than this: the extra one would count as
// acclimatization.
const uint32_t NIGHT_GAP_S = 12UL * 60 * 60;
const uint32_t OLDEST_VALID_TIME = 1704067200;  // 2024-01-01

enum HistoryRequest : uint8_t { REQUEST_SYNC = 1, REQUEST_RECORD = 2, REQUEST_DELETE = 3, REQUEST_DATE = 4, REQUEST_ANY_DATE = 5 };
enum HistoryAnswer : uint8_t { HISTORY_NIGHT = 1, HISTORY_EMPTY = 2, HISTORY_REJECTED = 3 };
enum NightFlag : uint8_t {
  NIGHT_HAS_ORIGIN = 1 << 0,
  NIGHT_FROM_APP = 1 << 1,
};

inline uint32_t readUint32(const uint8_t *in) {
  return in[0] | (uint32_t)in[1] << 8 | (uint32_t)in[2] << 16 | (uint32_t)in[3] << 24;
}

struct NightRecord {
  uint32_t date;  // 0 if unknown
  int16_t sleepAltitude;
  int16_t maxAltitude;
  int16_t originAltitude;
  uint8_t level;
  uint8_t flags;
};

// Saved in flash.
struct SavedNights {
  uint8_t count;
  TripState base;  // before the oldest night
  NightRecord nights[MAX_NIGHTS];  // the oldest first
};

// uptime: seconds since the board started, from 1.
class NightHistory {
 public:
  SavedNights saved = {};

  // Returns true if a night got its date, which must be saved.
  bool setClock(uint32_t time, uint32_t uptime) {
    if (time < OLDEST_VALID_TIME) return false;
    clockOffset = time - uptime;
    bool changed = false;
    for (uint8_t i = 0; i < saved.count; i++) {
      if (saved.nights[i].date != 0 || recordedAt[i] == 0) continue;
      saved.nights[i].date = clockOffset + recordedAt[i];
      changed = true;
    }
    return changed;
  }

  // Closes the day of the trip. The trip must have an altitude.
  void record(TripTracker &trip, bool fromApp, uint32_t uptime) {
    const DayInput day = trip.today();
    const bool hadOrigin = trip.state.hasOrigin;
    if (saved.count == 0) saved.base = trip.state;
    trip.recordNight();

    if (saved.count == MAX_NIGHTS) {  // forgets the oldest one
      saved.base = TripTracker::afterNight(saved.base, saved.nights[0].sleepAltitude);
      memmove(saved.nights, saved.nights + 1, (MAX_NIGHTS - 1) * sizeof(NightRecord));
      memmove(recordedAt, recordedAt + 1, (MAX_NIGHTS - 1) * sizeof(uint32_t));
      saved.count--;
    }
    NightRecord &night = saved.nights[saved.count];
    night.date = clockOffset != 0 ? clockOffset + uptime : 0;
    night.sleepAltitude = trip.state.originAltitude;
    night.maxAltitude = day.maxAltitude;
    night.originAltitude = day.originAltitude;
    night.level = evaluateDay(day).level;
    night.flags = (hadOrigin ? NIGHT_HAS_ORIGIN : 0) | (fromApp ? NIGHT_FROM_APP : 0);
    recordedAt[saved.count++] = uptime;
  }

  // Deletes a night as if it had never been recorded: its day joins the next one,
  // or today, and the trip is calculated again with the other nights.
  void remove(int index, TripTracker &trip) {
    TripState state = saved.base;  // before each night, without the deleted one
    for (int i = 0; i < index; i++) state = TripTracker::afterNight(state, saved.nights[i].sleepAltitude);
    const NightRecord deleted = saved.nights[index];
    TripState oldState = TripTracker::afterNight(state, deleted.sleepAltitude);

    const int after = saved.count - 1 - index;
    memmove(saved.nights + index, saved.nights + index + 1, after * sizeof(NightRecord));
    memmove(recordedAt + index, recordedAt + index + 1, after * sizeof(uint32_t));
    saved.count--;

    int32_t maxToday = trip.state.maxAltitude;
    if (after == 0 && deleted.maxAltitude > maxToday) maxToday = deleted.maxAltitude;
    for (int i = index; i < saved.count; i++) {
      NightRecord &night = saved.nights[i];
      const uint8_t oldLevel = levelOf(oldState, night);
      if (i == index) {
        if (deleted.maxAltitude > night.maxAltitude) night.maxAltitude = deleted.maxAltitude;
        night.originAltitude = state.originAltitude;
        night.flags = (night.flags & ~NIGHT_HAS_ORIGIN) | (state.hasOrigin ? NIGHT_HAS_ORIGIN : 0);
      }
      const uint8_t level = levelOf(state, night);
      if (level != oldLevel) night.level = level;
      state = TripTracker::afterNight(state, night.sleepAltitude);
      oldState = TripTracker::afterNight(oldState, night.sleepAltitude);
    }
    trip.state = state;
    trip.state.maxAltitude = maxToday;
  }

  // Index of the night that a REQUEST_DELETE or REQUEST_DATE names, or -1.
  int find(const uint8_t *request) const {
    if (request[5] >= saved.count) return -1;
    const int index = saved.count - 1 - request[5];
    const NightRecord &night = saved.nights[index];
    const bool same = night.sleepAltitude == (int16_t)(request[6] | request[7] << 8) &&
                      night.date == readUint32(request + 8);
    return same ? index : -1;
  }

  bool hasRecentNight(uint32_t uptime) const {
    if (saved.count == 0 || clockOffset == 0) return false;
    const uint32_t date = saved.nights[saved.count - 1].date;
    if (date == 0) return false;
    const uint32_t now = clockOffset + uptime;
    // The clocks of two phones can differ, so the date can be ahead.
    return (now > date ? now - date : date - now) < NIGHT_GAP_S;
  }

  // Changes a date with a whole REQUEST_DATE. The nights must stay in order and
  // none can be in the future. Returns false if nothing changed.
  // REQUEST_ANY_DATE, for the debug mode of the app, does not check the order. The
  // alerts do not use the dates: they follow the order in which nights were recorded.
  bool changeDate(const uint8_t *request, uint32_t uptime) {
    const int index = find(request);
    const uint32_t date = readUint32(request + 12);
    if (index < 0 || clockOffset == 0) return false;
    if (date < OLDEST_VALID_TIME || date > clockOffset + uptime) return false;
    for (int i = 0; request[0] != REQUEST_ANY_DATE && i < saved.count; i++) {
      const uint32_t other = saved.nights[i].date;
      if (other != 0 && ((i < index && other > date) || (i > index && other < date))) return false;
    }
    saved.nights[index].date = date;
    return true;
  }

  // position: 0 for the newest night.
  void encodeNight(uint8_t position, uint8_t (&out)[NIGHT_MESSAGE_SIZE]) const {
    const NightRecord &night = saved.nights[saved.count - 1 - position];
    out[0] = HISTORY_NIGHT;
    out[1] = saved.count;
    out[2] = position;
    out[3] = night.flags;
    out[4] = night.level;
    putInt16(out + 5, night.sleepAltitude);
    putInt16(out + 7, night.maxAltitude);
    putInt16(out + 9, night.originAltitude);
    for (int i = 0; i < 4; i++) out[11 + i] = night.date >> (8 * i);
  }

 private:
  static uint8_t levelOf(const TripState &before, const NightRecord &night) {
    return evaluateDay({(int)before.originAltitude, night.maxAltitude, night.sleepAltitude, 0,
                        (int)before.nightsAbove2500}).level;
  }

  uint32_t clockOffset = 0;  // time when the board started, 0 if unknown
  uint32_t recordedAt[MAX_NIGHTS] = {};  // uptime, 0 if it was before the last start
};

inline bool validRequestSize(uint8_t request, size_t size) {
  if (request == REQUEST_DELETE) return size == DELETE_REQUEST_SIZE;
  const bool dates = request == REQUEST_DATE || request == REQUEST_ANY_DATE;
  return size == (dates ? DATE_REQUEST_SIZE : HISTORY_REQUEST_SIZE);
}

inline uint32_t requestTime(const uint8_t *request) { return readUint32(request + 1); }
