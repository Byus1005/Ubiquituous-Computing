/*
 * File: first_program.ino
 * Author: Michael Beigl with codex / KIT, TECO, Ubiquitous Computing lecture.
 * Date: 2026-11-07
 * Description: Toggles the built-in LED of the XIAO MG24 Sense every 500 ms.
 */

// In Arduino IDE, select "Seeed Studio XIAO MG24 (Sense)" from the Silicon Labs package.
// The LED is active-low. LOW turns it on.
constexpr unsigned long BLINK_INTERVAL_MS = 2000;

void setup() {
  pinMode(LED_BUILTIN, OUTPUT);
  digitalWrite(LED_BUILTIN, HIGH);
}

void loop() {
  digitalWrite(LED_BUILTIN, LOW);
  delay(BLINK_INTERVAL_MS);
  digitalWrite(LED_BUILTIN, HIGH);
  delay(BLINK_INTERVAL_MS);
}
