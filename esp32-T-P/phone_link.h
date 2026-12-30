// Which phones can use this board, and its name. Plain C++ so that the tests can
// run it. Shared with the mobile app (Altitudtracker/.../LinkProtocol.kt).
//
// A new phone must send the random code shown on the display, so whoever links
// it has the board at hand. After that the phone is recognized by its own key.
// It avoids mix-ups between boards. The messages are not encrypted.
//
// From the app, numbers in little-endian:
//   1 + key of the phone (16 bytes)   always first, on every connection
//   2 + code (uint32)
//   3 + new name (UTF-8, up to 19 bytes), only from a linked phone
// The board answers each one with its status (LinkStatus) + its name.
#pragma once

#include <stddef.h>
#include <stdint.h>
#include <string.h>

const size_t PHONE_KEY_SIZE = 16;
const size_t MAX_NAME_BYTES = 19;  // status + name fit in one notification of 20
const size_t LINK_MESSAGE_SIZE = 20;
const uint8_t MAX_PHONES = 4;
const uint8_t CODE_TRIES = 3;  // then the code changes

enum LinkMessage : uint8_t { MESSAGE_HELLO = 1, MESSAGE_CODE = 2, MESSAGE_NAME = 3 };
enum LinkStatus : uint8_t { LINK_CODE_NEEDED = 1, LINK_READY = 2, LINK_WRONG_CODE = 3 };

struct LinkedPhones {
  uint8_t count;
  uint8_t keys[MAX_PHONES][PHONE_KEY_SIZE];  // the oldest first
};

class PhoneLink {
 public:
  LinkedPhones phones = {};
  char name[MAX_NAME_BYTES + 1] = "";
  bool phonesChanged = false;  // to be saved
  bool nameChanged = false;

  // Call it whenever a phone connects or disconnects.
  void startSession() {
    ready = greeted = false;
    code = 0;
    tries = 0;
  }

  bool linked() const { return ready; }

  // Code to show on the display, from 1000 to 9999, or 0 if none is needed.
  uint32_t shownCode() const { return code; }

  // random: a new unpredictable number on every call.
  LinkStatus handle(const uint8_t *message, size_t length, uint32_t random) {
    if (length == 0) return status();
    const uint8_t *body = message + 1;
    const size_t size = length - 1;
    if (message[0] == MESSAGE_HELLO && size == PHONE_KEY_SIZE) {
      memcpy(key, body, PHONE_KEY_SIZE);
      greeted = true;
      ready = known();
      if (ready) code = 0;
      else if (code == 0) newCode(random);
    } else if (message[0] == MESSAGE_CODE && size == 4 && greeted && !ready) {
      const uint32_t typed = body[0] | (uint32_t)body[1] << 8 | (uint32_t)body[2] << 16 | (uint32_t)body[3] << 24;
      if (typed != code) {
        if (++tries >= CODE_TRIES) newCode(random);
        return LINK_WRONG_CODE;
      }
      remember();
      code = 0;
      ready = true;
    } else if (message[0] == MESSAGE_NAME && ready) {
      rename(body, size);
    }
    return status();
  }

  // Returns the size of the answer. The buffer needs LINK_MESSAGE_SIZE bytes.
  size_t encodeAnswer(LinkStatus answer, uint8_t *out) const {
    const size_t size = strlen(name);
    out[0] = answer;
    memcpy(out + 1, name, size);
    return size + 1;
  }

 private:
  uint8_t key[PHONE_KEY_SIZE] = {};
  bool greeted = false;
  bool ready = false;
  uint32_t code = 0;
  uint8_t tries = 0;

  LinkStatus status() const { return ready ? LINK_READY : LINK_CODE_NEEDED; }

  void newCode(uint32_t random) {
    code = 1000 + random % 9000;
    tries = 0;
  }

  bool known() const {
    for (uint8_t i = 0; i < phones.count && i < MAX_PHONES; i++)
      if (memcmp(phones.keys[i], key, PHONE_KEY_SIZE) == 0) return true;
    return false;
  }

  void remember() {
    if (phones.count >= MAX_PHONES) {  // forgets the oldest one
      memmove(phones.keys[0], phones.keys[1], (MAX_PHONES - 1) * PHONE_KEY_SIZE);
      phones.count = MAX_PHONES - 1;
    }
    memcpy(phones.keys[phones.count++], key, PHONE_KEY_SIZE);
    phonesChanged = true;
  }

  void rename(const uint8_t *text, size_t size) {
    if (size == 0 || size > MAX_NAME_BYTES) return;
    for (size_t i = 0; i < size; i++)
      if (text[i] < 0x20 || text[i] == 0x7F) return;
    memcpy(name, text, size);
    name[size] = '\0';
    nameChanged = true;
  }
};
