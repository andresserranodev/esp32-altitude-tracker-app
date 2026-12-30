// Bluetooth Low Energy: sends the readings and the alert to the mobile app and
// receives from it the case to simulate and the nights to record. One phone at a
// time, and only after it is linked (phone_link.h).
#pragma once

#include <BLE2902.h>
#include <BLEDevice.h>
#include <BLEServer.h>

#include "ble_packet.h"
#include "night_history.h"
#include "phone_link.h"

const char *const BLE_NAME_PREFIX = "AT-Buddy";
const char *const BLE_SERVICE_UUID = "7a1e0001-8d2c-4b6f-9a35-1f0c5e2d7b90";
const char *const BLE_READING_UUID = "7a1e0002-8d2c-4b6f-9a35-1f0c5e2d7b90";
const char *const BLE_SIMULATION_UUID = "7a1e0003-8d2c-4b6f-9a35-1f0c5e2d7b90";
const char *const BLE_LINK_UUID = "7a1e0004-8d2c-4b6f-9a35-1f0c5e2d7b90";
const char *const BLE_HISTORY_UUID = "7a1e0005-8d2c-4b6f-9a35-1f0c5e2d7b90";

// Name of a board until the app changes it: "AT-Buddy-F2A". The code is
// the end of the address that the chip has from the factory. Three digits, because
// the whole name must fit in MAX_NAME_BYTES.
inline void defaultBoardName(char *name, size_t size) {
  const uint64_t mac = ESP.getEfuseMac();  // the first byte of the address is the lowest
  snprintf(name, size, "%s-%X%02X", BLE_NAME_PREFIX, (unsigned)(mac >> 32) & 0x0F,
           (unsigned)(mac >> 40) & 0xFF);
}

class BleLink : public BLEServerCallbacks, public BLECharacteristicCallbacks {
 public:
  // The text of the name must stay in memory: it is read again on each start of
  // the advertising, so that a new name is used from the next connection.
  void begin(const char *boardName) {
    name = boardName;
    BLEDevice::init(name);
    server = BLEDevice::createServer();
    server->setCallbacks(this);

    BLEService *service = server->createService(BLE_SERVICE_UUID);
    reading = service->createCharacteristic(BLE_READING_UUID, BLECharacteristic::PROPERTY_NOTIFY);
    link = service->createCharacteristic(
        BLE_LINK_UUID, BLECharacteristic::PROPERTY_WRITE | BLECharacteristic::PROPERTY_NOTIFY);
    history = service->createCharacteristic(
        BLE_HISTORY_UUID, BLECharacteristic::PROPERTY_WRITE | BLECharacteristic::PROPERTY_NOTIFY);
#if defined(CONFIG_BLUEDROID_ENABLED)
    reading->addDescriptor(new BLE2902());  // NimBLE boards add it by themselves
    link->addDescriptor(new BLE2902());
    history->addDescriptor(new BLE2902());
#endif
    simulation = service->createCharacteristic(BLE_SIMULATION_UUID, BLECharacteristic::PROPERTY_WRITE);
    link->setCallbacks(this);
    simulation->setCallbacks(this);
    history->setCallbacks(this);
    service->start();
    advertise();
  }

  // Sends the reading only to a linked phone.
  void send(const PacketData &data) {
    if (!reading) return;
    if (restartAdvertising) {
      restartAdvertising = false;
      advertise();
    }
    if (!phoneLinked()) return;
    uint8_t packet[PACKET_SIZE];
    encodePacket(data, packet);
    reading->setValue(packet, sizeof(packet));
    reading->notify();
  }

  // True once after each connection or disconnection.
  bool takeSessionChange() {
    if (handledSession == session) return false;
    handledSession = session;
    return true;
  }

  // Copies the next linking message. Returns its size, or 0 if there is none.
  size_t takeLinkMessage(uint8_t *out) {
    const size_t size = inboxSize;
    if (size == 0 || handledSession != session) return 0;  // or from another phone
    memcpy(out, inbox, size);
    inboxSize = 0;
    return size;
  }

  void answerLink(const uint8_t *answer, size_t size, bool linked) {
    linkedSession = linked ? handledSession : 0;
    link->setValue(answer, size);
    if (connected) link->notify();
  }

  // Copies the next request about the nights. Returns false if there is none.
  bool takeHistoryRequest(uint8_t (&out)[DATE_REQUEST_SIZE]) {
    if (!historyRequested || !phoneLinked()) return false;
    memcpy(out, historyInbox, sizeof(historyInbox));
    historyRequested = false;
    return true;
  }

  void sendHistory(const uint8_t *message, size_t size) {
    if (!phoneLinked()) return;
    history->setValue(message, size);
    history->notify();
  }

  bool isConnected() const { return connected; }
  bool phoneLinked() const { return connected && linkedSession != 0 && linkedSession == session; }
  void disconnectPhone() {
    if (connected) server->disconnect(server->getConnId());
  }

  // Returns the case requested by the app since the last call, 0 to end the
  // simulation, or -1 if there is no request.
  int takeSimulationRequest() {
    int request = simulationRequest;
    if (request >= 0) simulationRequest = -1;
    return request;
  }

  void onWrite(BLECharacteristic *characteristic) override {
    const size_t size = characteristic->getLength();
    if (characteristic == simulation) {
      if (size == 1 && phoneLinked()) simulationRequest = characteristic->getData()[0];
    } else if (characteristic == history) {
      if (size == 0 || historyRequested || !phoneLinked()) return;
      if (!validRequestSize(characteristic->getData()[0], size)) return;
      memcpy(historyInbox, characteristic->getData(), size);
      historyRequested = true;  // handled by the main loop
    } else if (size > 0 && size <= sizeof(inbox) && inboxSize == 0) {
      memcpy(inbox, characteristic->getData(), size);
      inboxSize = size;  // handled by the main loop
    }
  }

  void onConnect(BLEServer *) override {
    inboxSize = 0;
    historyRequested = false;
    session = session + 1;
    connected = true;
    Serial.println("Bluetooth: app connected");
  }

  void onDisconnect(BLEServer *) override {
    connected = false;
    session = session + 1;
    restartAdvertising = true;  // done from the main loop
    simulationRequest = 0;      // nobody left to end the simulation
    Serial.println("Bluetooth: app disconnected");
  }

 private:
  const char *name = "";
  BLEServer *server = nullptr;
  BLECharacteristic *reading = nullptr;
  BLECharacteristic *link = nullptr;
  BLECharacteristic *simulation = nullptr;
  BLECharacteristic *history = nullptr;
  volatile bool connected = false;
  volatile bool restartAdvertising = false;
  volatile int simulationRequest = -1;

  // Every connection and disconnection starts a session, from 1, so that the
  // permission of one phone never passes to the next one.
  volatile uint32_t session = 0;
  volatile uint32_t linkedSession = 0;
  uint32_t handledSession = 0;
  uint8_t inbox[LINK_MESSAGE_SIZE];
  volatile size_t inboxSize = 0;
  uint8_t historyInbox[DATE_REQUEST_SIZE];
  volatile bool historyRequested = false;

  void advertise() {
    BLEAdvertising *advertising = BLEDevice::getAdvertising();
    advertising->stop();  // the name cannot change while it is active
    BLEAdvertisementData data;
    data.setFlags(ESP_BLE_ADV_FLAG_GEN_DISC | ESP_BLE_ADV_FLAG_BREDR_NOT_SPT);
    data.setCompleteServices(BLEUUID(BLE_SERVICE_UUID));
    BLEAdvertisementData scanResponse;  // the name does not fit next to the UUID
    scanResponse.setName(name);
    advertising->setAdvertisementData(data);
    advertising->setScanResponseData(scanResponse);
    advertising->start();
  }
};
