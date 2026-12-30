// Icon that shows the altitude alert level. The OLED has one color, so each
// level has its own shape.
#pragma once

#include <U8g2lib.h>
#include "altitude_alert.h"

const uint8_t LEVEL_UNKNOWN = 0;  // no altitude reading

inline void drawFace(U8G2 &display, int x, int y) {
  display.drawCircle(x, y, 17);
  display.drawCircle(x, y, 16);
  display.drawDisc(x - 6, y - 5, 2);
  display.drawDisc(x + 6, y - 5, 2);
}

// Draws the icon centered on (x, y). It takes about 36x36 pixels.
inline void drawStatusIcon(U8G2 &display, int x, int y, uint8_t level) {
  switch (level) {
    case LEVEL_OK:  // smiling face
      drawFace(display, x, y);
      for (int i = -8; i <= 8; i++) display.drawBox(x + i, y + 9 - i * i / 12, 1, 2);
      break;
    case LEVEL_INFO:  // neutral face
      drawFace(display, x, y);
      display.drawBox(x - 7, y + 7, 15, 2);
      break;
    case LEVEL_CAUTION:  // sad face
      drawFace(display, x, y);
      for (int i = -8; i <= 8; i++) display.drawBox(x + i, y + 5 + i * i / 12, 1, 2);
      break;
    case LEVEL_HIGH_RISK:  // warning triangle
      display.drawTriangle(x, y - 18, x - 18, y + 16, x + 18, y + 16);
      display.setDrawColor(0);
      display.drawBox(x - 2, y - 6, 4, 12);
      display.drawBox(x - 2, y + 9, 4, 4);
      display.setDrawColor(1);
      break;
    case LEVEL_CRITICAL:  // skull
      display.drawDisc(x, y - 4, 14);
      display.drawBox(x - 8, y + 6, 17, 11);
      display.setDrawColor(0);
      display.drawDisc(x - 6, y - 3, 3);
      display.drawDisc(x + 6, y - 3, 3);
      display.drawBox(x - 1, y + 3, 3, 4);
      display.drawBox(x - 4, y + 11, 1, 6);
      display.drawBox(x, y + 11, 1, 6);
      display.drawBox(x + 4, y + 11, 1, 6);
      display.setDrawColor(1);
      break;
    default:  // question mark
      display.setFont(u8g2_font_logisoso16_tf);
      display.drawUTF8(x - display.getUTF8Width("?") / 2, y + 8, "?");
  }
}
