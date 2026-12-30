// Bluetooth Low Energy: sends the readings and the alert to the mobile app and
// receives from it the case to simulate. One phone at a time.
#pragma once

#include <BLE2902.h>
#include <BLEDevice.h>
#include <BLEServer.h>

#include "ble_packet.h"

const char *const BLE_NAME_PREFIX = "AltitudTracker";
const char *const BLE_SERVICE_UUID = "7a1e0001-8d2c-4b6f-9a35-1f0c5e2d7b90";
const char *const BLE_READING_UUID = "7a1e0002-8d2c-4b6f-9a35-1f0c5e2d7b90";
const char *const BLE_SIMULATION_UUID = "7a1e0003-8d2c-4b6f-9a35-1f0c5e2d7b90";

// Name of this board, different on each one: "AltitudTracker-3F2A". The code is
// the end of the address that the chip has from the factory.
inline const char *boardName() {
  static char name[24] = "";
  if (!name[0]) {
    const uint64_t mac = ESP.getEfuseMac();  // the first byte of the address is the lowest
    snprintf(name, sizeof(name), "%s-%02X%02X", BLE_NAME_PREFIX, (unsigned)(mac >> 32) & 0xFF,
             (unsigned)(mac >> 40) & 0xFF);
  }
  return name;
}

class BleLink : public BLEServerCallbacks, public BLECharacteristicCallbacks {
 public:
  void begin() {
    BLEDevice::init(boardName());
    BLEServer *server = BLEDevice::createServer();
    server->setCallbacks(this);

    BLEService *service = server->createService(BLE_SERVICE_UUID);
    reading = service->createCharacteristic(
        BLE_READING_UUID, BLECharacteristic::PROPERTY_READ | BLECharacteristic::PROPERTY_NOTIFY);
#if defined(CONFIG_BLUEDROID_ENABLED)
    reading->addDescriptor(new BLE2902());  // NimBLE boards add it by themselves
#endif
    BLECharacteristic *simulation =
        service->createCharacteristic(BLE_SIMULATION_UUID, BLECharacteristic::PROPERTY_WRITE);
    simulation->setCallbacks(this);
    service->start();

    BLEAdvertising *advertising = BLEDevice::getAdvertising();
    advertising->addServiceUUID(BLE_SERVICE_UUID);
    advertising->setScanResponse(true);  // the name does not fit next to the UUID
    BLEDevice::startAdvertising();
  }

  void send(const PacketData &data) {
    if (!reading) return;
    if (restartAdvertising) {
      restartAdvertising = false;
      BLEDevice::startAdvertising();
    }
    uint8_t packet[PACKET_SIZE];
    encodePacket(data, packet);
    reading->setValue(packet, sizeof(packet));
    if (connected) reading->notify();
  }

  // Returns the case requested by the app since the last call, 0 to end the
  // simulation, or -1 if there is no request.
  int takeSimulationRequest() {
    int request = simulationRequest;
    if (request >= 0) simulationRequest = -1;
    return request;
  }

  void onWrite(BLECharacteristic *characteristic) override {
    if (characteristic->getLength() == 1) simulationRequest = characteristic->getData()[0];
  }

  void onConnect(BLEServer *) override {
    connected = true;
    Serial.println("Bluetooth: app connected");
  }

  void onDisconnect(BLEServer *) override {
    connected = false;
    restartAdvertising = true;  // done from the main loop
    simulationRequest = 0;      // nobody left to end the simulation
    Serial.println("Bluetooth: app disconnected");
  }

 private:
  BLECharacteristic *reading = nullptr;
  volatile bool connected = false;
  volatile bool restartAdvertising = false;
  volatile int simulationRequest = -1;
};
