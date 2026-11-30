/*
  CAJA EMISORA BLE  --  UA3 (TI3042 Aplicaciones Moviles para IoT)
  ---------------------------------------------------------------------
  SOLO PARA Arduino UNO R4 WiFi.

  >>> SELLO: carguen este sketch SIN LEERLO. <<<
  Hoy la caja HABLA: cada segundo envia una trama al celular.
  Ustedes descubren que dice y despues escriben la app que la entiende.

  Monitor Serie: 9600 baudios (solo muestra que la caja esta viva).
*/

#include <ArduinoBLE.h>

// ====== CAMBIEN SOLO ESTA LINEA: el numero de su dupla ======
const char* NOMBRE_CAJA = "Emisora-01";
// ============================================================

const uint8_t CABECERA        = 0xA5;
const uint8_t TIPO_ANALOGICO  = 0x10;   // lectura del pin A0 (0 a 255)
const uint8_t TIPO_SECUENCIA  = 0x11;   // contador de tramas (0 a 255)

// Mismos UUID de la sesion 9 y de la sesion anterior (+ uno nuevo para lo que la caja envia)
BLEService servicioCaja("19b10000-e8f2-537e-4f6c-d104768a1214");
BLECharacteristic caracteristicaComando("19b10001-e8f2-537e-4f6c-d104768a1214", BLERead | BLEWrite, 8);
BLECharacteristic caracteristicaEntrada("19b10002-e8f2-537e-4f6c-d104768a1214", BLERead | BLENotify, 4);

uint8_t secuencia = 0;
int numeroEnvio = 0;
unsigned long ultimoEnvio = 0;

void enviarTrama(uint8_t tipo, uint8_t valor, bool corromper) {
  uint8_t t[4];
  t[0] = CABECERA;
  t[1] = tipo;
  t[2] = valor;
  t[3] = tipo ^ valor;
  if (corromper) t[3] ^= 0x01;      // ruido simulado: la firma queda mala
  caracteristicaEntrada.writeValue(t, 4);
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

  Serial.print("Caja emisora lista: ");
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

        bool ruido = (numeroEnvio % 6 == 0);   // cada 6 envios la trama llega danada

        if (numeroEnvio % 2 == 1) {
          enviarTrama(TIPO_ANALOGICO, analogRead(A0) >> 2, ruido);
        } else {
          enviarTrama(TIPO_SECUENCIA, secuencia++, ruido);
        }

        Serial.print("Trama enviada n.o ");
        Serial.println(numeroEnvio);
      }
    }

    Serial.println("Celular desconectado.");
  }
}
