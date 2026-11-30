#include <SoftwareSerial.h>

// Arduino UNO + HC-05/HC-06: RX del Arduino en 10, TX del Arduino en 11.
// Conecta TX del módulo a pin 10; conecta pin 11 al RX del módulo mediante divisor de voltaje.
// Sensor TMP36: salida a A0. LED de prueba: pin 8 con resistencia.
SoftwareSerial BT(10, 11); // RX, TX
const int PIN_SENSOR = A0;
const int PIN_LED = 8;

void setup() {
  pinMode(PIN_LED, OUTPUT);
  Serial.begin(9600);
  BT.begin(9600);
  BT.println("Monitor IoT listo");
}

void loop() {
  if (BT.available()) {
    String cmd = BT.readStringUntil('\n');
    cmd.trim();
    if (cmd == "LED_ON") {
      digitalWrite(PIN_LED, HIGH);
      BT.println("LED_ON");
    } else if (cmd == "LED_OFF") {
      digitalWrite(PIN_LED, LOW);
      BT.println("LED_OFF");
    } else if (cmd == "GET_TEMP") {
      int raw = analogRead(PIN_SENSOR);
      float voltage = raw * (5.0 / 1023.0);
      float tempC = (voltage - 0.5) * 100.0; // TMP36: fórmula aproximada
      BT.print("TEMP:");
      BT.println(tempC, 1);
    }
  }
  delay(20);
}
