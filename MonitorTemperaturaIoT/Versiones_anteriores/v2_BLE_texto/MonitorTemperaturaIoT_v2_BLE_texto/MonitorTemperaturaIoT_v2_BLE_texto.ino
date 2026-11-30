/*
  Monitor de Temperatura IoT - Arduino UNO R4 WiFi (Bluetooth BLE integrado)
  Sensor: DHT11 (temperatura y humedad)   Actuador: LED

  Librerias (Arduino IDE > Gestor de librerias):
    - ArduinoBLE
    - DHT sensor library (Adafruit)  + Adafruit Unified Sensor
  Placa: Herramientas > Placa > Arduino UNO R4 Boards > Arduino UNO R4 WiFi

  Conexiones:
    DHT11 modulo de 3 pines:  S (senal) -> pin DHT_PIN | VCC (+) -> 5V | GND (-) -> GND
    LED rojo: pin LED_PIN -> resistencia 220 ohm -> pata larga del LED; pata corta -> GND
    (el LED integrado de la placa, LED_BUILTIN, tambien se enciende/apaga)

  Protocolo (texto ASCII, por BLE tipo "UART Nordic"):
    App -> Arduino :  COMANDO*CS       Ej: AUTH:1234*XX  LED_ON*XX  LED_OFF*XX  GET_TEMP*XX
    Arduino -> App :  $CUERPO*CS\n     Ej: $T=24.0,H=45*XX   $OK=LED_ON*XX   $ERR=PIN*XX
    CS = XOR de todos los caracteres del cuerpo, en 2 digitos hexadecimales (integridad).

  Prueba con nRF Connect: se puede enviar el comando sin "*CS" mientras
  REQUIRE_CHECKSUM sea false. Primero envia AUTH:1234.
*/
#include <ArduinoBLE.h>
#include <DHT.h>

// ---------- CONFIGURACION (cambia aqui si tu cableado es distinto) ----------
#define DHT_PIN   8          // pin donde esta el cable de senal del DHT11
#define DHT_TYPE  DHT11
#define LED_PIN   7          // LED externo con resistencia de 220 ohm
const char*         NOMBRE_BLE       = "MonitorIoT";
const char*         PIN_ACCESO       = "1234";   // cambialo; la app lo pide al conectar
const bool          REQUIRE_CHECKSUM = false;    // true = exige *CS en cada comando
const unsigned long INTERVALO_MS     = 3000;     // envio automatico de lecturas
const uint8_t       MAX_INTENTOS     = 3;        // intentos de PIN antes de desconectar
// -----------------------------------------------------------------------------

BLEService servicio("6E400001-B5A3-F393-E0A9-E50E24DCCA9E");
// RX: la app escribe aqui | TX: el Arduino notifica aqui (maximo 20 bytes por mensaje)
BLEStringCharacteristic rxChar("6E400002-B5A3-F393-E0A9-E50E24DCCA9E", BLEWrite | BLEWriteWithoutResponse, 20);
BLEStringCharacteristic txChar("6E400003-B5A3-F393-E0A9-E50E24DCCA9E", BLERead | BLENotify, 20);

DHT dht(DHT_PIN, DHT_TYPE);

bool autenticado = false;
uint8_t intentos = 0;
unsigned long ultimoEnvio = 0;

String checksum(const String &cuerpo) {
  uint8_t x = 0;
  for (unsigned int i = 0; i < cuerpo.length(); i++) x ^= (uint8_t)cuerpo[i];
  char buf[3];
  snprintf(buf, sizeof(buf), "%02X", x);
  return String(buf);
}

void enviar(const String &cuerpo) {
  String trama = "$" + cuerpo + "*" + checksum(cuerpo) + "\n";
  txChar.writeValue(trama);
  Serial.print("TX: "); Serial.print(trama);
}

void ponerLed(bool encendido) {
  digitalWrite(LED_PIN, encendido ? HIGH : LOW);
  digitalWrite(LED_BUILTIN, encendido ? HIGH : LOW);
}

void enviarLectura() {
  float t = dht.readTemperature();
  float h = dht.readHumidity();
  if (isnan(t) || isnan(h)) {
    enviar("ERR=SENSOR");
    return;
  }
  enviar("T=" + String(t, 1) + ",H=" + String((int)round(h)));
}

void manejarComando(String texto) {
  texto.trim();
  if (texto.length() == 0) return;
  Serial.print("RX: "); Serial.println(texto);

  String cmd = texto;
  int pos = texto.lastIndexOf('*');
  if (pos >= 0) {
    cmd = texto.substring(0, pos);
    String recibido = texto.substring(pos + 1);
    recibido.trim();
    if (!recibido.equalsIgnoreCase(checksum(cmd))) {
      enviar("ERR=CHECKSUM");
      return;
    }
  } else if (REQUIRE_CHECKSUM) {
    enviar("ERR=CHECKSUM");
    return;
  }

  if (cmd.startsWith("AUTH:")) {
    if (cmd.substring(5) == String(PIN_ACCESO)) {
      autenticado = true;
      intentos = 0;
      ultimoEnvio = 0;
      enviar("OK=AUTH");
    } else {
      intentos++;
      enviar("ERR=PIN");
      if (intentos >= MAX_INTENTOS) {
        enviar("ERR=BLOQUEADO");
        delay(200);
        BLE.disconnect();
      }
    }
    return;
  }

  if (!autenticado) {
    enviar("ERR=NOAUTH");
    return;
  }

  if (cmd == "LED_ON") {
    ponerLed(true);
    enviar("OK=LED_ON");
  } else if (cmd == "LED_OFF") {
    ponerLed(false);
    enviar("OK=LED_OFF");
  } else if (cmd == "GET_TEMP") {
    enviarLectura();
  } else {
    enviar("ERR=CMD");
  }
}

void setup() {
  Serial.begin(115200);
  unsigned long inicio = millis();
  while (!Serial && millis() - inicio < 2000) { }   // no se queda esperando sin USB

  pinMode(LED_PIN, OUTPUT);
  pinMode(LED_BUILTIN, OUTPUT);
  ponerLed(false);
  dht.begin();

  if (!BLE.begin()) {
    Serial.println("ERROR: no se pudo iniciar BLE (revisa que la placa sea UNO R4 WiFi).");
    while (true) { delay(1000); }
  }
  BLE.setLocalName(NOMBRE_BLE);
  BLE.setDeviceName(NOMBRE_BLE);
  BLE.setAdvertisedService(servicio);
  servicio.addCharacteristic(rxChar);
  servicio.addCharacteristic(txChar);
  BLE.addService(servicio);
  BLE.advertise();
  Serial.println("Listo. Anunciando como MonitorIoT...");
}

void loop() {
  BLEDevice central = BLE.central();
  if (central) {
    Serial.print("Conectado: "); Serial.println(central.address());
    autenticado = false;
    intentos = 0;

    while (central.connected()) {
      if (rxChar.written()) {
        manejarComando(rxChar.value());
      }
      if (autenticado && millis() - ultimoEnvio >= INTERVALO_MS) {
        ultimoEnvio = millis();
        enviarLectura();
      }
    }

    // Seguridad: al perder la conexion se apaga el actuador y se pide PIN de nuevo.
    autenticado = false;
    ponerLed(false);
    Serial.println("Desconectado. Anunciando de nuevo...");
    BLE.advertise();
  }
}
