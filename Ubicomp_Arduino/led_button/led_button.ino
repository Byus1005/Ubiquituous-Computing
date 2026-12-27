/*
 * File: led_button.ino
 * Author: Michael Beigl with Claude / KIT, TECO, Ubiquitous Computing lecture.
 * Date: 2026-11-20
 * Description: Breadboard kit for Arduino beginners – an external LED on D0 follows a push button on D1.
 *
 * Wiring on the breadboard (XIAO MG24 Sense, 3.3 V logic):
 *   D0  -> 220 ohm resistor -> LED anode (long leg); LED cathode (short leg, flat side) -> GND
 *   D1  -> one side of the push button; other side of the button -> GND
 *   No resistor is needed for the button: the internal pull-up keeps D1 HIGH until the button pulls it to GND.
 *
 * In Arduino IDE, select "Seeed Studio XIAO MG24 (Sense)" and Protocol Stack "None".
 * Open Serial Monitor at 115200 baud to see the button state.
 */

constexpr int LED_PIN = D0;
constexpr int BUTTON_PIN = D1;

bool lastPressed = false;

void setup() {
  Serial.begin(115200);
  pinMode(LED_PIN, OUTPUT);
  pinMode(BUTTON_PIN, INPUT_PULLUP);  // HIGH = released, LOW = pressed
  digitalWrite(LED_PIN, LOW);         // external LED: HIGH turns it on
}

void loop() {
  const bool pressed = (digitalRead(BUTTON_PIN) == LOW);
  digitalWrite(LED_PIN, pressed ? HIGH : LOW);

  if (pressed != lastPressed) {       // print only when the state changes
    Serial.println(pressed ? "Button pressed - LED on" : "Button released - LED off");
    lastPressed = pressed;
    delay(20);                        // simple debounce
  }
}
