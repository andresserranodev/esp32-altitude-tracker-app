// Alert screen: banner on top, message pages in the middle and the mandatory
// notice running along the bottom. The OLED has one color, so the banner names
// the color of the level.
#pragma once

#include <Arduino.h>
#include <U8g2lib.h>
#include "altitude_alert.h"
#include "texts.h"

class AlertScreen {
 public:
  explicit AlertScreen(U8G2 &display) : display(display) {}

  void start(uint32_t now) {
    page = 0;
    pagesShown = 0;
    tickerOffset = 0;
    pageStart = now;
    tickerNext = now + TICKER_HOLD_MS;
    noticeShown = false;
    dirty = true;
  }

  // simulation: name of the simulated case, or nullptr for real data.
  void setContent(const Alert &newAlert, const DayInput &newDay, const TripState &newState,
                  bool newNightOverdue, const char *newSimulation) {
    alert = newAlert;
    day = newDay;
    state = newState;
    nightOverdue = newNightOverdue;
    simulation = newSimulation;
    buildPages();
  }

  // Draws again from scratch, for example after another screen.
  void redraw() { dirty = true; }

  // True once the whole notice and every page have been on screen.
  bool finished() const { return noticeShown && pagesShown >= pageCount; }

  void draw(uint32_t now) {
    if (now - pageStart >= PAGE_MS) {
      pageStart = now;
      pagesShown++;
      page++;
      dirty = true;
    }
    if (page >= pageCount) page = 0;

    const bool tickerMoved = (int32_t)(now - tickerNext) >= 0;
    if (tickerMoved) advanceTicker(now);

    if (dirty) {
      drawAll();
      display.sendBuffer();
      dirty = false;
    } else if (tickerMoved) {
      drawTicker();
      display.updateDisplayArea(0, 7, 16, 1);  // only the bottom line, it is faster
    }
  }

 private:
  static const int COLUMNS = 25;  // 5-pixel font on 128 pixels
  static const int ROWS = 4;
  static const int MAX_PAGES = 20;
  static const uint32_t PAGE_MS = 5000;
  static const uint32_t TICKER_STEP_MS = 120;
  static const uint32_t TICKER_HOLD_MS = 1500;

  U8G2 &display;
  Alert alert = {LEVEL_OK, false, ADVICE_NONE};
  DayInput day = {};
  TripState state = {};
  bool nightOverdue = false;
  const char *simulation = nullptr;

  String lines[MAX_PAGES][ROWS];
  int pageCount = 1;
  int page = 0;
  int pagesShown = 0;
  uint32_t pageStart = 0;

  int tickerOffset = 0;
  uint32_t tickerNext = 0;
  bool noticeShown = false;
  bool dirty = true;

  static bool startsCharacter(char c) { return (c & 0xC0) != 0x80; }

  static int textLength(const char *text) {
    int length = 0;
    for (; *text; text++) length += startsCharacter(*text);
    return length;
  }

  // Part of a UTF-8 text, counted in characters.
  static String textPart(const char *text, int from, int length) {
    String part;
    int index = -1;
    for (; *text; text++) {
      if (startsCharacter(*text)) index++;
      if (index >= from + length) break;
      if (index >= from) part += *text;
    }
    return part;
  }

  // Splits a text into lines without cutting words. Starts on a new page.
  void addMessage(const char *text) {
    int row = 0;
    String line;
    while (*text && pageCount < MAX_PAGES) {
      String word;
      while (*text && *text != ' ') word += *text++;
      while (*text == ' ') text++;

      if (line.length() > 0 && textLength(line.c_str()) + 1 + textLength(word.c_str()) > COLUMNS) {
        lines[pageCount][row++] = line;
        line = "";
        if (row == ROWS) {
          row = 0;
          pageCount++;
        }
      }
      if (line.length() > 0) line += ' ';
      line += word;
    }
    if (pageCount < MAX_PAGES && line.length() > 0) {
      lines[pageCount][row] = line;
      pageCount++;
    }
  }

  void buildPages() {
    for (auto &pageLines : lines)
      for (String &line : pageLines) line = "";
    pageCount = 0;
    if (simulation) addMessage((String(texts().simulationPrefix) + simulation).c_str());
    addMessage(texts().levels[alert.level - 1].message);
    if (alert.suggestRestNight) addMessage(texts().restNight);
    if (alert.advice != ADVICE_NONE) {
      const bool high = alert.advice == ADVICE_MODERATE_HIGH;
      for (const char *text : high ? texts().adviceModerateHigh : texts().adviceModerate) addMessage(text);
      for (const char *text : texts().adviceCommon) addMessage(text);
    }
    if (pageCount < MAX_PAGES) addDataPage();
  }

  void addDataPage() {
    String *row = lines[pageCount++];
    char text[40];
    if (state.hasOrigin) snprintf(text, sizeof(text), texts().sleptFormat, day.originAltitude);
    else snprintf(text, sizeof(text), "%s", texts().sleptUnknown);
    row[0] = text;
    snprintf(text, sizeof(text), texts().maxAndHereFormat, day.maxAltitude, day.sleepAltitude);
    row[1] = text;
    snprintf(text, sizeof(text), texts().nightsFormat, (int)state.nightsAbove2500);
    row[2] = text;
    if (nightOverdue) snprintf(text, sizeof(text), "%s", texts().nightOverdue);
    else snprintf(text, sizeof(text), texts().accumulatedFormat, day.accumulatedAscent);
    row[3] = text;
  }

  void advanceTicker(uint32_t now) {
    const int lastOffset = textLength(texts().disclaimer) - COLUMNS;
    if (tickerOffset >= lastOffset) {
      noticeShown = true;
      tickerOffset = 0;
    } else {
      tickerOffset++;
    }
    const bool hold = tickerOffset == 0 || tickerOffset == lastOffset;
    tickerNext = now + (hold ? TICKER_HOLD_MS : TICKER_STEP_MS);
  }

  void drawAll() {
    const LevelText &text = texts().levels[alert.level - 1];
    display.clearBuffer();

    display.drawBox(0, 0, 128, 13);
    display.setDrawColor(0);
    display.setFont(u8g2_font_6x12_tf);
    display.drawUTF8(1, 11, text.title);
    display.drawUTF8(127 - display.getUTF8Width(text.color), 11, text.color);
    display.setDrawColor(1);

    display.setFont(u8g2_font_5x8_tf);
    for (int row = 0; row < ROWS; row++) display.drawUTF8(0, 22 + row * 9, lines[page][row].c_str());

    display.drawHLine(0, 53, 128);
    drawTicker();
  }

  void drawTicker() {
    display.setDrawColor(0);
    display.drawBox(0, 56, 128, 8);
    display.setDrawColor(1);
    display.setFont(u8g2_font_5x8_tf);
    display.drawUTF8(0, 63, textPart(texts().disclaimer, tickerOffset, COLUMNS).c_str());
  }
};
