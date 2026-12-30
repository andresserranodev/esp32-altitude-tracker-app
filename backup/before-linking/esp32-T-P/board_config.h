// Pins of each supported board. This is the only file to change for a new one.
// The chip is detected from the board selected in the Arduino IDE.
#pragma once

#include <stdint.h>
#include "sdkconfig.h"

const int8_t NO_PIN = -1;

#if defined(CONFIG_IDF_TARGET_ESP32)  // ESP32 DevKit V1, 30 pins
const int8_t SDA_PIN = 21;
const int8_t SCL_PIN = 22;
const int8_t BOOT_BUTTON_PIN = 0;
const int8_t EXTRA_BUTTON_PIN = NO_PIN;

#elif defined(CONFIG_IDF_TARGET_ESP32C3)  // ESP32-C3 Super Mini
// Avoids GPIO 2, 8 and 9, which are read at startup. 8 is also the blue LED.
const int8_t SDA_PIN = 6;
const int8_t SCL_PIN = 7;
const int8_t BOOT_BUTTON_PIN = 9;
const int8_t EXTRA_BUTTON_PIN = 3;  // optional button to GND, same as BOOT

#elif defined(CONFIG_IDF_TARGET_ESP32S3)  // ESP32-S3 DevKit, not tested on a board
const int8_t SDA_PIN = 8;
const int8_t SCL_PIN = 9;
const int8_t BOOT_BUTTON_PIN = 0;
const int8_t EXTRA_BUTTON_PIN = NO_PIN;

#else
#error "Board not supported yet: add its pins to board_config.h"
#endif
