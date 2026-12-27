/*
 * File: ble_accelerometer.ino
 * Author: Michael Beigl with codex / KIT, TECO, Ubiquitous Computing lecture.
 * Date: 2026-11-20
 * Description: Streams acceleration from the XIAO MG24 Sense over Bluetooth LE and USB serial.
 */

// In Arduino IDE, use Silicon Labs 5.0.0 and select the BLE (Arduino) protocol stack.
#include <Wire.h>
#include <LSM6DS3.h>
#include <ArduinoBLE.h>

constexpr char SERVICE_UUID[] = "0715343c-5825-4d30-bb94-2b73ab06af49";
constexpr char ACCEL_UUID[] = "0715343d-5825-4d30-bb94-2b73ab06af49";
constexpr unsigned long SAMPLE_INTERVAL_MS = 100;
constexpr size_t PACKET_SIZE = 6;

LSM6DS3 imu(I2C_MODE, 0x6A);
BLEService accelService(SERVICE_UUID);
BLECharacteristic accelValue(ACCEL_UUID, BLERead | BLENotify, PACKET_SIZE, true);
unsigned long lastSampleMs = 0;
bool ready = false;

// Encode each axis as a signed integer in thousandths of g, low byte first.
void encodeAxis(float acceleration, uint8_t *bytes) {
  const int16_t milliG = static_cast<int16_t>(lroundf(acceleration * 1000.0f));
  const uint16_t bits = static_cast<uint16_t>(milliG);
  bytes[0] = static_cast<uint8_t>(bits);
  bytes[1] = static_cast<uint8_t>(bits >> 8);
}

void publishSample() {
  const float x = imu.readFloatAccelX();
  const float y = imu.readFloatAccelY();
  const float z = imu.readFloatAccelZ();

  uint8_t packet[PACKET_SIZE];
  encodeAxis(x, &packet[0]);
  encodeAxis(y, &packet[2]);
  encodeAxis(z, &packet[4]);
  accelValue.writeValue(packet, sizeof(packet));

  if (Serial) {
    Serial.print("X_g:"); Serial.print(x, 3);
    Serial.print("\tY_g:"); Serial.print(y, 3);
    Serial.print("\tZ_g:"); Serial.println(z, 3);
  }
}

void setup() {
  Serial.begin(115200);
  pinMode(PD5, OUTPUT);  // Enable power to the built-in motion sensor.
  digitalWrite(PD5, HIGH);
  delay(100);
  if (imu.begin() != 0) {
    Serial.println("IMU initialization failed");
    return;
  }
  if (!BLE.begin()) {
    Serial.println("BLE initialization failed");
    return;
  }

  BLE.setLocalName("XIAO-Accel");
  BLE.setAdvertisedService(accelService);
  accelService.addCharacteristic(accelValue);
  BLE.addService(accelService);
  publishSample();
  ready = BLE.advertise();
  if (!ready) {
    Serial.println("Could not start BLE advertising");
  }
}

void loop() {
  if (!ready) {
    delay(100);
    return;
  }
  BLE.poll();
  const unsigned long now = millis();
  if (now - lastSampleMs >= SAMPLE_INTERVAL_MS) {
    lastSampleMs = now;
    publishSample();
  }
}
