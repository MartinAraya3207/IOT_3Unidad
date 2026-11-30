/*
  MI EMISORA BLE  --  UA3 (TI3042 Aplicaciones Moviles para IoT)
  ---------------------------------------------------------------------
  SOLO PARA Arduino UNO R4 WiFi.

  Se rompio el sello. Ahora ustedes escriben la caja que HABLA.
  Objetivo: que su Arduino arme tramas (cabecera, tipo, valor, firma) y las
  ENVIE al celular por notificacion BLE, cada segundo.

  Ya viene resuelto: BLE, el ritmo de envio (1 por segundo), la lectura del
  pin A0 y el mensaje en el Monitor Serie.
  Lo que escriben ustedes: la funcion enviarTrama() (busquen los TODO).
  Usen SU tabla de la Parte C de la guia.

  Monitor Serie: 9600 baudios.
*/

#include <ArduinoBLE.h>

// ====== CAMBIEN SOLO ESTA LINEA: el numero de su dupla ======
const char* NOMBRE_CAJA = "MiEmisora-01";
// ============================================================

// TODO 1 resuelto con los hallazgos de la caja
const uint8_t CABECERA        = 0xA5;
const uint8_t TIPO_ANALOGICO  = 0x10;
const uint8_t TIPO_SECUENCIA  = 0x11;

BLEService servicioCaja("19b10000-e8f2-537e-4f6c-d104768a1214");
BLECharacteristic caracteristicaComando("19b10001-e8f2-537e-4f6c-d104768a1214", BLERead | BLEWrite, 8);
BLECharacteristic caracteristicaEntrada("19b10002-e8f2-537e-4f6c-d104768a1214", BLERead | BLENotify, 4);

uint8_t secuencia = 0;
int numeroEnvio = 0;
unsigned long ultimoEnvio = 0;

// ---------- Lo que escriben ustedes ----------
/*
  Arma una trama de 4 bytes y la envia al celular.
  'corromper' viene en true de vez en cuando para simular ruido:
  si es true, la firma debe quedar MAL a proposito.
*/
void enviarTrama(uint8_t tipo, uint8_t valor, bool corromper) {
  uint8_t t[4];

  t[0] = CABECERA;          // TODO 2 resuelto
  t[1] = tipo;              // TODO 3 resuelto
  t[2] = valor;
  t[3] = tipo ^ valor;      // TODO 4 resuelto: firma = tipo XOR valor

  // Ruido simulado (ya resuelto): si corromper es true, se altera un bit de la firma
  if (corromper) t[3] ^= 0x01;

  caracteristicaEntrada.writeValue(t, 4);   // TODO 5 resuelto

  // Registro en el Monitor Serie (ya resuelto)
  Serial.print("Envie: ");
  for (int i = 0; i < 4; i++) {
    if (t[i] < 0x10) Serial.print("0");
    Serial.print(t[i], HEX);
    Serial.print(" ");
  }
  Serial.println(corromper ? " <- trama danada a proposito" : "");
}

void setup() {
  Serial.begin(9600);

  if (!BLE.begin()) {
    Serial.println("Error al iniciar el modulo BLE.");
    while (1);
  }

  BLE.setLocalName(NOMBRE_CAJA);
  BLE.setAdvertisedService(servicioCaja);
  servicioCaja.addCharacteristic(caracteristicaComando);
  servicioCaja.addCharacteristic(caracteristicaEntrada);
  BLE.addService(servicioCaja);
  BLE.advertise();

  Serial.print("Mi emisora lista: ");
  Serial.println(NOMBRE_CAJA);
}

void loop() {
  BLEDevice central = BLE.central();

  if (central) {
    Serial.print("Conectado a: ");
    Serial.println(central.address());

    while (central.connected()) {
      if (millis() - ultimoEnvio >= 1000) {
        ultimoEnvio = millis();
        numeroEnvio++;

        bool ruido = (numeroEnvio % 6 == 0);

        if (numeroEnvio % 2 == 1) {
          // analogRead entrega 0 a 1023; >> 2 lo reduce a 0 a 255 (cabe en un byte)
          enviarTrama(TIPO_ANALOGICO, analogRead(A0) >> 2, ruido);
        } else {
          enviarTrama(TIPO_SECUENCIA, secuencia++, ruido);
        }
      }
    }

    Serial.println("Celular desconectado.");
  }
}
