// Preventive altitude alerts: risk level for a 24-hour day and the record of
// the nights that the calculation needs. Informative only, not medical advice.
// Plain C++ without Arduino code, so tests/altitude_alert_test.cpp can run it.
#pragma once

#include <math.h>
#include <stdint.h>

// ---------- Risk level ----------

enum AlertLevel : uint8_t {
  LEVEL_OK = 1,
  LEVEL_INFO = 2,
  LEVEL_CAUTION = 3,
  LEVEL_HIGH_RISK = 4,
  LEVEL_CRITICAL = 5,
};

// All values in metres.
struct DayInput {
  int originAltitude;      // where the user slept last night
  int maxAltitude;         // highest point of the day
  int sleepAltitude;       // where the user will sleep tonight
  int accumulatedAscent;   // sleeping altitude gained above 3000 m without rest
  int nightsAbove2500;     // consecutive nights already slept above 2500 m
};

// Extra advice for whoever goes up from sea level in one day. It adds messages
// and does not change the level.
enum SeaLevelAdvice : uint8_t {
  ADVICE_NONE = 0,
  ADVICE_MODERATE,       // such as Tunja, 2820 m
  ADVICE_MODERATE_HIGH,  // such as Vetas, Guachucal or Tuquerres, 3100-3370 m
};

struct Alert {
  AlertLevel level;
  bool suggestRestNight;
  SeaLevelAdvice advice;
};

const int SEA_LEVEL_ORIGIN_MAX = 500;
// Below the 2800 m of the source text: Tunja is only 20 m above that, less than
// the weather can move the reading.
const int ADVICE_MODERATE_MIN = 2750;
const int ADVICE_MODERATE_HIGH_MIN = 3000;  // where the level becomes 3

inline SeaLevelAdvice seaLevelAdvice(const DayInput &day) {
  if (day.originAltitude >= SEA_LEVEL_ORIGIN_MAX) return ADVICE_NONE;
  if (day.sleepAltitude >= 3500) return ADVICE_NONE;  // level 4 or 5 has its own message
  if (day.sleepAltitude >= ADVICE_MODERATE_HIGH_MIN) return ADVICE_MODERATE_HIGH;
  if (day.sleepAltitude >= ADVICE_MODERATE_MIN) return ADVICE_MODERATE;
  return ADVICE_NONE;
}

// Nights above 2500 m needed to count as acclimatized.
const int ACCLIMATIZED_NIGHTS = 3;

// The written rules leave three combinations without a level. They are covered
// here by altitude band, never below what the highest point of the day requires:
//   sleepGain > 500, sleep < 3000, max 2500..3499          -> 2 (Cartagena-Bogota)
//   sleepGain > 500, sleep < 3000, max >= 3500             -> 3
//   sleepGain <= 500, sleep < 3500, max >= 3500, maxGain <= 500 -> 3
// With them, every day that reaches 3500 m is at least level 3.
//
// Added to the written rules: level 2 becomes OK for an acclimatized user who
// does not go more than 500 m above last night. Levels 3 to 5 never go down.
inline Alert evaluateDay(const DayInput &day) {
  const int maxAltitude =
      day.maxAltitude > day.sleepAltitude ? day.maxAltitude : day.sleepAltitude;
  const bool abruptSleepGain = day.sleepAltitude - day.originAltitude > 500;

  Alert alert;
  if (maxAltitude > 5500) {
    alert.level = LEVEL_CRITICAL;
  } else if (day.sleepAltitude >= 3500 && abruptSleepGain) {
    alert.level = LEVEL_HIGH_RISK;
  } else if (maxAltitude >= 3500 || (day.sleepAltitude >= 3000 && abruptSleepGain)) {
    alert.level = LEVEL_CAUTION;
  } else if (maxAltitude >= 2500) {
    const bool acclimatized = day.nightsAbove2500 >= ACCLIMATIZED_NIGHTS &&
                              maxAltitude - day.originAltitude <= 500;
    alert.level = acclimatized ? LEVEL_OK : LEVEL_INFO;
  } else {
    alert.level = LEVEL_OK;
  }
  alert.suggestRestNight = day.sleepAltitude > 3000 && day.accumulatedAscent >= 1000;
  alert.advice = seaLevelAdvice(day);
  return alert;
}

// ---------- Altitude filtering ----------

// Median of the last readings: a wrong reading must not become the day's maximum.
class MedianFilter {
 public:
  float add(float value) {
    values[next] = value;
    next = (next + 1) % SIZE;
    if (count < SIZE) count++;

    float sorted[SIZE];
    for (int i = 0; i < count; i++) {
      int j = i;
      for (; j > 0 && sorted[j - 1] > values[i]; j--) sorted[j] = sorted[j - 1];
      sorted[j] = values[i];
    }
    return sorted[count / 2];
  }

  bool full() const { return count == SIZE; }

 private:
  static const int SIZE = 5;
  float values[SIZE] = {};
  int count = 0;
  int next = 0;
};

// ---------- Nights and highest point ----------

// Saved in flash, so it survives a power cut.
struct TripState {
  bool hasOrigin;             // false until the first night is recorded
  int32_t originAltitude;     // 0 m until then, the most cautious assumption
  int32_t maxAltitude;
  int32_t nightsAbove2500;    // consecutive
  int32_t accumulatedAscent;
};

class TripTracker {
 public:
  // Pressure altitude drifts with the weather. A rise counts at once, but a drop
  // counts only beyond this margin, so an alert does not flicker at a threshold.
  static const int DROP_MARGIN = 30;
  // Two nights within this distance count as the same sleeping altitude.
  static const int SAME_NIGHT_MARGIN = 100;

  TripState state = {};

  void update(float altitude) {
    measured = (int)lroundf(altitude);
    if (!hasAltitude || measured > steady) steady = measured;
    else if (measured < steady - DROP_MARGIN) steady = measured + DROP_MARGIN;
    if (!hasAltitude && !state.hasOrigin && state.maxAltitude == 0) state.maxAltitude = steady;
    hasAltitude = true;
    if (steady > state.maxAltitude) state.maxAltitude = steady;
  }

  bool ready() const { return hasAltitude; }
  int currentAltitude() const { return measured; }

  // Tonight's sleeping altitude is unknown, so it is taken as the current one:
  // the alert answers "what if I sleep here?".
  DayInput today() const {
    return {(int)state.originAltitude, (int)state.maxAltitude, steady,
            state.hasOrigin ? accumulatedAt(state, steady) : 0, (int)state.nightsAbove2500};
  }

  // "I slept here": closes the day and starts the next one.
  void recordNight() {
    if (!hasAltitude) return;
    state = afterNight(state, measured);
    steady = measured;
  }

  // State after sleeping at that altitude. The history uses it too, to calculate
  // the trip again without a deleted night.
  static TripState afterNight(TripState state, int altitude) {
    if (!state.hasOrigin) {
      state.accumulatedAscent = 0;
    } else {
      const int change = altitude - (int)state.originAltitude;
      const bool sameAltitude = change <= SAME_NIGHT_MARGIN && change >= -SAME_NIGHT_MARGIN;
      state.accumulatedAscent = sameAltitude ? 0 : accumulatedAt(state, altitude);
    }
    state.nightsAbove2500 = altitude > 2500 ? state.nightsAbove2500 + 1 : 0;
    state.hasOrigin = true;
    state.originAltitude = altitude;
    state.maxAltitude = altitude;
    return state;
  }

 private:
  bool hasAltitude = false;
  int measured = 0;
  int steady = 0;

  static int above3000(int altitude) { return altitude > 3000 ? altitude - 3000 : 0; }

  // Net gain: going down to sleep subtracts, down to 0.
  static int accumulatedAt(const TripState &state, int altitude) {
    const int total = (int)state.accumulatedAscent + above3000(altitude) -
                      above3000((int)state.originAltitude);
    return total > 0 ? total : 0;
  }
};
