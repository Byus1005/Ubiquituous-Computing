/*
 * File: accelerometer.ino
 * Author: Michael Beigl with codex / KIT, TECO, Ubiquitous Computing lecture.
 * Date: 2026-11-07
 * Description: Reads the three accelerometer axes and reports them in g to Serial Monitor and Serial Plotter.
 */

// Requires Seeed Arduino LSM6DS3 2.0.7 and Silicon Labs 5.0.0.
#include <Wire.h>
#include <LSM6DS3.h>

LSM6DS3 imu(I2C_MODE, 0x6A);
constexpr unsigned long SAMPLE_INTERVAL_MS = 50; // About 20 samples per second

void setup() {
  Serial.begin(115200);
  pinMode(PD5, OUTPUT); // Enable power to the built-in sensor
  digitalWrite(PD5, HIGH);
  delay(100);
  if (imu.begin() != 0) {
    while (true) {
      Serial.println("ERROR: IMU not found. Check the board and library.");
      delay(1000);
    }
  }
}

void loop() {
  // Both serial views accept labeled values separated by tabs.
  Serial.print("X_g:");
  Serial.print(imu.readFloatAccelX(), 3);
  Serial.print('\t');
  Serial.print("Y_g:");
  Serial.print(imu.readFloatAccelY(), 3);
  Serial.print('\t');
  Serial.print("Z_g:");
  Serial.println(imu.readFloatAccelZ(), 3);
  delay(SAMPLE_INTERVAL_MS);
}
