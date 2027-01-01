// Runs on the computer, not on the ESP32:
//   c++ -std=c++17 tests/altitude_alert_test.cpp -o /tmp/alert_test && /tmp/alert_test
#include <cstdio>
#include <initializer_list>
#include "../esp32-T-P/altitude_alert.h"
#include "../esp32-T-P/ble_packet.h"
#include "../esp32-T-P/demo_cases.h"
#include "../esp32-T-P/night_history.h"
#include "../esp32-T-P/phone_link.h"

static int failures = 0;
#define CHECK(condition) \
  do { if (!(condition)) { failures++; printf("FAIL line %d: %s\n", __LINE__, #condition); } } while (0)

// The rules exactly as written in the requirement. 0 means no rule applies.
static int writtenRules(int origin, int max, int sleep) {
  int ds = sleep - origin, dm = max - origin;
  if (max > 5500 || sleep > 5500) return 5;
  if (sleep >= 3500 && ds > 500) return 4;
  if ((sleep >= 3000 && ds > 500) || (max >= 3500 && dm > 500 && ds <= 500) ||
      (sleep >= 3500 && ds <= 500)) return 3;
  if (max >= 2500 && max < 3500 && ds <= 500) return 2;
  if (max < 2500) return 1;
  return 0;
}

static int level(int origin, int max, int sleep) { return evaluateDay({origin, max, sleep, 0, 0}).level; }
static int levelAfter(int nights, int origin, int max, int sleep) {
  return evaluateDay({origin, max, sleep, 0, nights}).level;
}

// Linking of phones. LinkProtocolTest.kt in the app checks these same bytes.
static LinkStatus hello(PhoneLink &link, uint8_t phone, uint32_t random = 234) {
  uint8_t message[17] = {MESSAGE_HELLO};
  for (int i = 1; i <= 16; i++) message[i] = phone;
  return link.handle(message, sizeof(message), random);
}
static LinkStatus typeCode(PhoneLink &link, uint32_t code, uint32_t random = 1) {
  const uint8_t message[5] = {MESSAGE_CODE, (uint8_t)code, (uint8_t)(code >> 8), (uint8_t)(code >> 16), (uint8_t)(code >> 24)};
  return link.handle(message, sizeof(message), random);
}
static LinkStatus rename(PhoneLink &link, const char *name) {
  uint8_t message[40] = {MESSAGE_NAME};
  memcpy(message + 1, name, strlen(name));
  return link.handle(message, strlen(name) + 1, 0);
}

static void testPhoneLink() {
  PhoneLink link;
  strcpy(link.name, "AT-Buddy-F2A Andrea");  // the longest name: 19 bytes
  link.startSession();
  CHECK(!link.linked() && link.shownCode() == 0);
  CHECK(typeCode(link, 0) == LINK_CODE_NEEDED && !link.linked());  // before saying hello
  CHECK(rename(link, "Intruder") == LINK_CODE_NEEDED && !link.nameChanged);

  CHECK(hello(link, 7) == LINK_CODE_NEEDED && link.shownCode() == 1234);
  CHECK(rename(link, "Intruder") == LINK_CODE_NEEDED && !link.nameChanged);
  CHECK(typeCode(link, 1111) == LINK_WRONG_CODE && link.shownCode() == 1234);
  const uint8_t good[] = {0x02, 0xD2, 0x04, 0x00, 0x00};  // 1234
  CHECK(link.handle(good, sizeof(good), 1) == LINK_READY);
  CHECK(link.linked() && link.shownCode() == 0 && link.phonesChanged && link.phones.count == 1);

  uint8_t answer[LINK_MESSAGE_SIZE];
  CHECK(link.encodeAnswer(LINK_READY, answer) == 20 && answer[0] == 2 && answer[1] == 'A' && answer[19] == 'a');
  CHECK(rename(link, "Mi sensor") == LINK_READY && link.nameChanged && !strcmp(link.name, "Mi sensor"));
  for (const char *bad : {"", "12345678901234567890", "two\nlines"}) {
    rename(link, bad);
    CHECK(!strcmp(link.name, "Mi sensor"));
  }

  // The next time it needs no code, and another phone does.
  link.startSession();
  CHECK(!link.linked());
  CHECK(hello(link, 7) == LINK_READY && link.shownCode() == 0);
  link.startSession();
  CHECK(hello(link, 8) == LINK_CODE_NEEDED && !link.linked());

  // The code changes after three mistakes, and disappears when the phone leaves.
  typeCode(link, 1); typeCode(link, 1);
  CHECK(link.shownCode() == 1234);
  CHECK(typeCode(link, 1, 5) == LINK_WRONG_CODE && link.shownCode() == 1005);
  CHECK(typeCode(link, 1234) == LINK_WRONG_CODE);
  link.startSession();
  CHECK(link.shownCode() == 0);

  // The fifth phone replaces the oldest one.
  for (uint8_t phone = 8; phone <= 11; phone++) {
    link.startSession();
    hello(link, phone);
    CHECK(typeCode(link, 1234) == LINK_READY);
  }
  CHECK(link.phones.count == MAX_PHONES);
  link.startSession();
  CHECK(hello(link, 8) == LINK_READY && hello(link, 7) == LINK_CODE_NEEDED && !link.linked());
}

static const uint32_t NOW = 1767092400;  // 2025-12-30 11:00 UTC
static const int SLEPT[] = {2400, 2600, 3200, 2700, 2750, 2800, 3300, 3900, 3950, 2600, 2650, 2700, 2720};
static const int SLEPT_COUNT = sizeof(SLEPT) / sizeof(SLEPT[0]);

// Recorded nights. HistoryProtocolTest.kt in the app checks these same bytes.
static void testRecordedNight() {
  TripTracker trip;
  NightHistory history;
  trip.state = {true, 2541, 2541, 1, 0};
  trip.update(2612); trip.update(2560);

  // Recorded with the button before the board knew the time.
  history.record(trip, false, 100);
  CHECK(trip.state.originAltitude == 2560 && trip.state.nightsAbove2500 == 2);
  CHECK(history.saved.count == 1 && history.saved.nights[0].date == 0);
  CHECK(!history.hasRecentNight(150));
  CHECK(!history.setClock(5, 150));  // a phone without a valid time
  CHECK(history.setClock(NOW + 200, 300) && history.saved.nights[0].date == NOW);
  CHECK(!history.setClock(NOW + 200, 300));
  CHECK(history.hasRecentNight(300));

  uint8_t message[NIGHT_MESSAGE_SIZE];
  history.encodeNight(0, message);
  const uint8_t expected[NIGHT_MESSAGE_SIZE] = {0x01, 0x01, 0x00, 0x01, 0x02, 0x00, 0x0A, 0x34, 0x0A,
                                                0xED, 0x09, 0xB0, 0xB0, 0x53, 0x69};
  for (size_t i = 0; i < NIGHT_MESSAGE_SIZE; i++) CHECK(message[i] == expected[i]);
  const uint8_t request[HISTORY_REQUEST_SIZE] = {REQUEST_RECORD, 0xB0, 0xB0, 0x53, 0x69};
  CHECK(requestTime(request) == NOW);

  // Deleting the last night goes back to the same day and keeps what was climbed since.
  trip.update(2700);
  history.remove(0, trip);
  CHECK(trip.state.originAltitude == 2541 && trip.state.maxAltitude == 2700);
  CHECK(trip.state.nightsAbove2500 == 1 && history.saved.count == 0);
}

// The first night has no origin, and it is recent for 12 hours.
static void testFirstNight() {
  TripTracker first;
  NightHistory nights;
  nights.setClock(NOW, 1);
  first.update(100);
  nights.record(first, true, 1);
  CHECK(nights.saved.nights[0].flags == NIGHT_FROM_APP && nights.saved.nights[0].date == NOW);
  CHECK(nights.hasRecentNight(NIGHT_GAP_S) && !nights.hasRecentNight(NIGHT_GAP_S + 1));
}

// Records the nights of SLEPT after nightsBefore equal ones, except the one in skipped.
static void recordNights(NightHistory &history, TripTracker &trip, int nightsBefore, int skipped) {
  for (int i = -nightsBefore; i < SLEPT_COUNT; i++) {
    const int altitude = i < 0 ? 2550 : SLEPT[i];
    for (int j = 0; j < 2; j++) { trip.update(altitude + 200); trip.update(altitude); }
    if (i < 0 || i != skipped) history.record(trip, false, 1);
  }
}

static void checkSameTrip(const TripState &a, const TripState &b) {
  CHECK(a.originAltitude == b.originAltitude);
  CHECK(a.nightsAbove2500 == b.nightsAbove2500);
  CHECK(a.accumulatedAscent == b.accumulatedAscent);
  CHECK(a.maxAltitude == b.maxAltitude);
}

static void checkSameNight(const NightRecord &a, const NightRecord &b) {
  CHECK(a.sleepAltitude == b.sleepAltitude && a.maxAltitude == b.maxAltitude);
  CHECK(a.originAltitude == b.originAltitude && a.flags == b.flags && a.level == b.level);
}

// Without a night, everything is as if it had never been recorded: the trip, and
// the day, origin and level of the other nights. Also after forgetting the oldest.
static void testDeletedNight(int nightsBefore, int skipped) {
  TripTracker with, without;
  NightHistory all, expectedNights;
  recordNights(all, with, nightsBefore, -1);
  recordNights(expectedNights, without, nightsBefore, skipped);
  all.remove(all.saved.count - SLEPT_COUNT + skipped, with);
  checkSameTrip(with.state, without.state);
  for (int i = 1; i <= all.saved.count; i++) {
    checkSameNight(all.saved.nights[all.saved.count - i],
                   expectedNights.saved.nights[expectedNights.saved.count - i]);
  }
}

static void testDeletedNights() {
  for (int skipped = 0; skipped < SLEPT_COUNT; skipped++) {
    for (int nightsBefore : {0, MAX_NIGHTS - 6}) testDeletedNight(nightsBefore, skipped);
  }
}

// A night from before a power cut never gets a wrong date.
static void testRestart() {
  TripTracker trip;
  trip.update(100);
  NightHistory restarted;
  NightHistory undated;
  undated.record(trip, false, 50);
  restarted.saved = undated.saved;
  CHECK(!restarted.setClock(NOW, 10) && restarted.saved.nights[0].date == 0);
}

static const uint8_t dating[DATE_REQUEST_SIZE] = {REQUEST_DATE, 0xB0, 0xB0, 0x53, 0x69, 0x00, 0x00, 0x0A,
                                                  0x00, 0x00, 0x00, 0x00, 0x00, 0x5F, 0x52, 0x69};

static void testRequestSizes() {
  CHECK(validRequestSize(REQUEST_DELETE, 12) && !validRequestSize(REQUEST_DELETE, 5));
  CHECK(validRequestSize(REQUEST_DATE, 16) && !validRequestSize(REQUEST_DATE, 5) && validRequestSize(REQUEST_SYNC, 5));
  CHECK(validRequestSize(REQUEST_ANY_DATE, 16) && !validRequestSize(REQUEST_ANY_DATE, 5));
}

// Two nights, the last one without a date.
static NightHistory nightsToDate() {
  NightHistory dated;
  dated.saved.count = 2;
  dated.saved.nights[0] = {NOW - 200000, 2310, 2680, 2560, 2, 0};
  dated.saved.nights[1] = {0, 2560, 2612, 2541, 2, 0};
  return dated;
}

// The app adds the unknown date, without breaking the order of the nights.
static void testDating() {
  NightHistory dated = nightsToDate();
  CHECK(!dated.changeDate(dating, 10));  // before knowing the time
  dated.setClock(requestTime(dating), 10);
  CHECK(dated.find(dating) == 1);
  uint8_t wrong[DATE_REQUEST_SIZE];
  for (int byte : {5, 6, 8, 15}) {  // another position, altitude or date, and a date in the future
    memcpy(wrong, dating, sizeof(wrong));
    wrong[byte]++;
    CHECK(!dated.changeDate(wrong, 10));
  }
  dated.saved.nights[0].date = NOW - 1000;
  CHECK(!dated.changeDate(dating, 10));  // older than the night before
  dated.saved.nights[0].date = NOW - 200000;
  CHECK(dated.changeDate(dating, 10) && dated.saved.nights[1].date == 1767005952);
  CHECK(!dated.changeDate(dating, 10));  // it already has another date
}

// The debug mode can leave them out of order, but not in the future.
static void testDatingInAnyOrder() {
  NightHistory dated = nightsToDate();
  dated.setClock(requestTime(dating), 10);
  dated.saved.nights[0].date = 1767005952 + 1;
  CHECK(!dated.changeDate(dating, 10));
  uint8_t anyDate[DATE_REQUEST_SIZE];
  memcpy(anyDate, dating, sizeof(dating));
  anyDate[0] = REQUEST_ANY_DATE;
  anyDate[15] = 0x7F;
  CHECK(!dated.changeDate(anyDate, 10));
  anyDate[15] = dating[15];
  CHECK(dated.changeDate(anyDate, 10) && dated.saved.nights[1].date == 1767005952);
  CHECK(dated.find(dating) == -1);
}

// The oldest nights make room for the new ones, also for their dates.
static void testFullHistory() {
  TripTracker trip;
  NightHistory full;
  for (int night = 0; night < MAX_NIGHTS + 5; night++) {
    trip.update(1000 + night * 100);
    full.record(trip, false, 1000 + night);
  }
  CHECK(full.saved.count == MAX_NIGHTS && full.saved.nights[0].sleepAltitude == 1500);
  full.setClock(NOW, 2000);
  CHECK(full.saved.nights[0].date == NOW - 2000 + 1005);
  CHECK(full.saved.nights[MAX_NIGHTS - 1].date == NOW - 2000 + 1034);
}

static void testNightHistory() {
  testRecordedNight();
  testFirstNight();
  testDeletedNights();
  testRestart();
  testRequestSizes();
  testDating();
  testDatingInAnyOrder();
  testFullHistory();
}

int main() {
  testPhoneLink();
  testNightHistory();
  // Acceptance cases.
  CHECK(level(0, 2600, 2600) == 2);
  CHECK(level(2800, 4900, 2800) == 3);
  CHECK(level(2800, 4900, 4900) == 4);
  CHECK(level(3200, 3600, 3600) == 3);
  // Simulated cases of the demo mode.
  for (const DemoCase &demo : DEMO_CASES) {
    Alert alert = evaluateDay(demo.day);
    CHECK(alert.level == demo.expectedLevel && alert.suggestRestNight == demo.expectedRestNight &&
          alert.advice == demo.expectedAdvice);
  }
  // Combinations without a written level.
  CHECK(level(3400, 3600, 3400) == 3);
  CHECK(level(0, 3600, 2900) == 3);
  CHECK(level(4000, 4000, 2400) == 3);

  // Every combination: same level as the written rules, or a known gap.
  long total = 0, gaps[4] = {};
  for (int o = 0; o <= 6000; o += 20)
    for (int s = 0; s <= 6000; s += 20)
      for (int m = s; m <= 6000; m += 20) {
        total++;
        int written = writtenRules(o, m, s), actual = level(o, m, s);
        if (written) { CHECK(actual == written); continue; }
        int ds = s - o, dm = m - o;
        if (ds > 500 && s < 3000 && m < 3500) { gaps[0]++; CHECK(actual == 2); }
        else if (ds > 500 && s < 3000) { gaps[1]++; CHECK(actual == 3); }
        else if (ds <= 500 && s < 3500 && m >= 3500 && dm <= 500) { gaps[2]++; CHECK(actual == 3); }
        else { gaps[3]++; CHECK(false); }
      }
  printf("%ld combinations, gaps: %ld / %ld / %ld, unexplained: %ld\n",
         total, gaps[0], gaps[1], gaps[2], gaps[3]);

  // Acclimatization only turns level 2 into 1, and only without a big climb.
  CHECK(levelAfter(2, 2544, 2544, 2544) == 2 && levelAfter(3, 2544, 2544, 2544) == 1);
  CHECK(levelAfter(3, 2544, 3044, 2544) == 1 && levelAfter(3, 2544, 3045, 2544) == 2);
  for (int o = 0; o <= 6000; o += 50)
    for (int s = 0; s <= 6000; s += 50)
      for (int m = s; m <= 6000; m += 50) {
        int before = level(o, m, s), after = levelAfter(30, o, m, s);
        CHECK(after == before || (before == 2 && after == 1 && m - o <= 500));
      }
  // At home: three recorded mornings, and the count restarts after a low night.
  TripTracker home;
  for (int night = 1; night <= 3; night++) {
    home.update(2544);
    CHECK(evaluateDay(home.today()).level == 2);
    home.recordNight();
  }
  CHECK(evaluateDay(home.today()).level == 1);
  home.update(100); home.recordNight();
  home.update(2544);
  CHECK(evaluateDay(home.today()).level == 2);

  // Advice for trips from sea level.
  auto advice = [](int origin, int sleep) { return evaluateDay({origin, sleep, sleep, 0, 0}).advice; };
  CHECK(advice(2, 2600) == ADVICE_NONE);          // Bogota keeps its own message
  CHECK(advice(2, 2790) == ADVICE_MODERATE);      // Tunja with a low reading
  CHECK(advice(2, 2999) == ADVICE_MODERATE && advice(2, 3000) == ADVICE_MODERATE_HIGH);
  for (int altitude : {3100, 3350, 3370, 3499}) {
    CHECK(advice(2, altitude) == ADVICE_MODERATE_HIGH && level(2, altitude, altitude) == 3);
  }
  CHECK(advice(2, 3500) == ADVICE_NONE && level(2, 3500, 3500) == 4);
  CHECK(advice(2640, 2820) == ADVICE_NONE);       // after a night in Bogota
  CHECK(advice(2300, 3350) == ADVICE_NONE && level(2300, 3350, 3350) == 3);

  // Exact limits.
  CHECK(level(0, 2499, 2499) == 1 && level(0, 2500, 0) == 2);
  CHECK(level(3000, 3500, 3500) == 3 && level(2999, 3500, 3500) == 4);
  CHECK(level(5400, 5500, 5400) == 3 && level(5400, 5501, 5400) == 5);
  CHECK(!evaluateDay({3000, 3000, 3000, 1000}).suggestRestNight);
  CHECK(evaluateDay({3001, 3001, 3001, 1000}).suggestRestNight);
  CHECK(!evaluateDay({3001, 3001, 3001, 999}).suggestRestNight);

  // First use, without a recorded night.
  TripTracker trip;
  trip.update(2544);
  CHECK(evaluateDay(trip.today()).level == 2);

  // Round trip: high while up there, caution once back.
  trip.state = {true, 2800, 2800, 1, 0};
  trip.update(4900);
  CHECK(evaluateDay(trip.today()).level == 4);
  trip.update(2800);
  CHECK(evaluateDay(trip.today()).level == 3);
  trip.recordNight();
  CHECK(evaluateDay(trip.today()).level == 2);

  // Several nights: 3400, 3800, 4100 add up to 1100 m, a repeated night resets it.
  TripTracker climb;
  climb.state = {true, 2900, 2900, 0, 0};
  climb.update(3400); climb.recordNight();
  climb.update(3800); climb.recordNight();
  CHECK(climb.state.accumulatedAscent == 800);
  climb.update(4100);
  CHECK(evaluateDay(climb.today()).suggestRestNight);
  climb.recordNight();
  CHECK(climb.state.accumulatedAscent == 1100 && climb.state.nightsAbove2500 == 3);
  CHECK(evaluateDay(climb.today()).suggestRestNight);  // stays until the extra night
  climb.update(4130); climb.recordNight();
  CHECK(climb.state.accumulatedAscent == 0);
  CHECK(!evaluateDay(climb.today()).suggestRestNight);

  // Weather drift around a threshold does not make the level flicker.
  TripTracker drift;
  drift.state = {true, 2950, 2950, 0, 0};
  drift.update(3505);
  for (int a : {3490, 3502, 3480, 3504}) {
    drift.update(a);
    CHECK(evaluateDay(drift.today()).level == 4);
  }

  // Bluetooth message. SensorPacketTest.kt in the app decodes these same bytes.
  PacketData data = {};
  data.temperature = -10.5f; data.altitude = 4900; data.pressure = 554.3f;
  data.day = {2800, 4900, 4900, 1900, 1};
  data.alert = evaluateDay(data.day);
  data.hasOrigin = true; data.simulatedCase = 9;
  uint8_t packet[PACKET_SIZE];
  encodePacket(data, packet);
  const uint8_t expected[PACKET_SIZE] = {0x01, 0x0F, 0x04, 0x00, 0x97, 0xFF, 0x24, 0x13, 0xF0, 0x0A,
                                         0x24, 0x13, 0x24, 0x13, 0x6C, 0x07, 0xA7, 0x15, 0x01, 0x09};
  for (size_t i = 0; i < PACKET_SIZE; i++) CHECK(packet[i] == expected[i]);
  data.temperature = data.altitude = data.pressure = NAN;
  encodePacket(data, packet);
  CHECK((packet[1] & (FLAG_TEMPERATURE | FLAG_ALTITUDE | FLAG_REST_NIGHT)) == 0);
  CHECK(packet[2] == 0 && packet[3] == 0);

  // One wrong reading is ignored.
  MedianFilter filter;
  for (int i = 0; i < 5; i++) filter.add(2544);
  CHECK(filter.add(8000) == 2544);

  puts(failures ? "FAILED" : "All tests passed");
  return failures != 0;
}
