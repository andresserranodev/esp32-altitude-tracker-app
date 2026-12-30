// Runs on the computer, not on the ESP32:
//   c++ -std=c++17 tests/altitude_alert_test.cpp -o /tmp/alert_test && /tmp/alert_test
#include <cstdio>
#include <initializer_list>
#include "../esp32-T-P/altitude_alert.h"
#include "../esp32-T-P/ble_packet.h"
#include "../esp32-T-P/demo_cases.h"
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

int main() {
  testPhoneLink();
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
