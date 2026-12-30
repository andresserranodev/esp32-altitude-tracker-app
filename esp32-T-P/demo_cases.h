// Simulated days, to see every alert level without travelling.
#pragma once

#include "altitude_alert.h"
#include "texts.h"

struct DemoCase {
  const char *names[LANGUAGE_COUNT];  // Spanish, English
  DayInput day;          // origin, highest point, sleep, accumulated ascent, nights > 2500 m
  int expectedLevel;     // checked by tests/altitude_alert_test.cpp
  bool expectedRestNight;
  SeaLevelAdvice expectedAdvice;
};

// Add or change cases here.
const DemoCase DEMO_CASES[] = {
    {{"Día a 100 m", "A day at 100 m"}, {0, 100, 100, 0, 0}, 1, false, ADVICE_NONE},
    {{"Cartagena a Bogotá", "Cartagena to Bogotá"}, {0, 2600, 2600, 0, 0}, 2, false, ADVICE_NONE},
    {{"Aclimatado a 2.600 m", "Acclimatized at 2,600 m"}, {2600, 2600, 2600, 0, 3}, 1, false, ADVICE_NONE},
    {{"Cartagena a Tunja", "Cartagena to Tunja"}, {2, 2820, 2820, 0, 0}, 2, false, ADVICE_MODERATE},
    {{"Cartagena a Vetas", "Cartagena to Vetas"}, {2, 3350, 3350, 350, 0}, 3, false, ADVICE_MODERATE_HIGH},
    {{"Nevado, ida y vuelta", "Snow peak, round trip"}, {2800, 4900, 2800, 0, 1}, 3, false, ADVICE_NONE},
    {{"Ascenso progresivo", "Gradual ascent"}, {3200, 3600, 3600, 600, 2}, 3, false, ADVICE_NONE},
    {{"Tercera noche subiendo", "Third night going up"}, {3800, 4100, 4100, 1100, 3}, 3, true, ADVICE_NONE},
    {{"Campamento a 4.900 m", "Camp at 4,900 m"}, {2800, 4900, 4900, 1900, 1}, 4, true, ADVICE_NONE},
    {{"Altitud extrema", "Extreme altitude"}, {5300, 5600, 5600, 2600, 9}, 5, true, ADVICE_NONE},
};
const int DEMO_CASE_COUNT = sizeof(DEMO_CASES) / sizeof(DEMO_CASES[0]);
