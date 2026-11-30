/*
  MONITOR DE TEMPERATURA IoT (BLE)  --  UA3 (TI3042 Aplicaciones Moviles para IoT)
  ---------------------------------------------------------------------
  SOLO PARA Arduino UNO R4 WiFi (BLE integrado). No necesita modulo HC-05.
  Sensor: DHT11 (temperatura y humedad)   Actuador: LED   Comunicacion: BLE bidireccional.

  Libreria (Herramientas > Administrar bibliotecas):
    - ArduinoBLE
    - DHT sensor library (Adafruit)  +  Adafruit Unified Sensor
  Placa: Herramientas > Placa > Arduino UNO R4 Boards > Arduino UNO R4 WiFi
  Monitor Serie: 9600 baudios.

  CONEXIONES
    DHT11 (modulo de 3 pines):  S -> pin DHT_PIN | + -> 5V | - -> GND
    LED rojo: pin LED_PIN -> resistencia 220 ohm -> pata larga; pata corta -> GND

  PROTOCOLO (el mismo de la Caja Negra / Caja Emisora del curso)
    Toda trama mide 4 bytes:   [ CABECERA, TIPO/COMANDO, VALOR, FIRMA ]
    FIRMA = TIPO/COMANDO XOR VALOR   (integridad: si no coincide, se descarta)

    App -> Arduino  (caracteristica ...0001, escritura)
      0x10 ACCESO         valor = clave de acceso (1 byte)
      0x30 LED            valor = 0 apaga, 1 enciende        (requiere acceso)
      0x31 PEDIR_LECTURA  valor = 1                          (requiere acceso)

    Arduino -> App  (caracteristica ...0002, notificacion, cada 500 ms una trama)
      0x20 TEMPERATURA    valor = grados Celsius (entero)
      0x21 HUMEDAD        valor = % de humedad
      0x22 LED            valor = estado real del LED (0 o 1)
      0x11 SECUENCIA      valor = contador 0..255 (la app detecta tramas perdidas)
      0x23 ACCESO         valor = 1 concedido, 2 denegado, 3 bloqueado, 4 requiere acceso
      0x2F ERROR_SENSOR   valor = 1 (el DHT11 no respondio)

  SEGURIDAD
    - Cabecera + firma XOR en cada trama (integridad) y validacion de largo y rangos.
    - Clave de acceso de 1 byte; 3 fallos bloquean el acceso 15 segundos.
    - Sin acceso: no se envian datos ni se acepta ningun comando de control.
    - Al desconectarse el celular: el LED se apaga y se exige la clave de nuevo.
    - Limite honesto: la firma XOR detecta errores, NO es cifrado.
*/

#include <ArduinoBLE.h>
#include <DHT.h>

// ====== CONFIGURACION: cambia aqui lo que sea distinto en tu montaje ======
#define DHT_PIN   8                    // pin de senal del DHT11
#define DHT_TYPE  DHT11
#define LED_PIN   7                     // LED externo con resistencia de 220 ohm
const char*   NOMBRE_DISPOSITIVO = "MonitorIoT-01";   // numero de tu dupla
const uint8_t CLAVE_ACCESO       = 0x2A;              // CAMBIALA antes de la entrega
const bool    SIMULAR_RUIDO      = false;             // true: cada 6 tramas sale una con firma mala (demo de integridad)
// ==========================================================================

const uint8_t CABECERA = 0xA5;

// App -> Arduino
const uint8_t CMD_ACCESO        = 0x10;
const uint8_t CMD_LED           = 0x30;
const uint8_t CMD_PEDIR_LECTURA = 0x31;

// Arduino -> App
const uint8_t TIPO_SECUENCIA    = 0x11;
const uint8_t TIPO_TEMPERATURA  = 0x20;
const uint8_t TIPO_HUMEDAD      = 0x21;
const uint8_t TIPO_LED          = 0x22;
const uint8_t TIPO_ACCESO       = 0x23;
const uint8_t TIPO_ERROR_SENSOR = 0x2F;

const int           MAX_FALLOS        = 3;
const unsigned long BLOQUEO_MS        = 15000;
const unsigned long INTERVALO_TRAMA   = 500;

// Mismos UUID de la sesion 9 y de las cajas del curso
BLEService servicioCaja("19b10000-e8f2-537e-4f6c-d104768a1214");
BLECharacteristic caracteristicaComando("19b10001-e8f2-537e-4f6c-d104768a1214", BLERead | BLEWrite, 8);
BLECharacteristic caracteristicaEntrada("19b10002-e8f2-537e-4f6c-d104768a1214", BLERead | BLENotify, 4);

DHT dht(DHT_PIN, DHT11);

bool accesoConcedido = false;
bool ledEncendido = false;
bool errorSensor = false;
float ultimaTemp = 0;
float ultimaHum = 0;
uint8_t secuencia = 0;
uint8_t turno = 0;
int fallosClave = 0;
int contadorEnvios = 0;
int aceptadas = 0;
int rechazadas = 0;
unsigned long bloqueadoHasta = 0;
unsigned long ultimoEnvio = 0;

// ---------- Envio de tramas (Arduino -> app) ----------
void enviarTrama(uint8_t tipo, uint8_t valor) {
  uint8_t t[4];
  t[0] = CABECERA;
  t[1] = tipo;
  t[2] = valor;
  t[3] = tipo ^ valor;                         // firma de integridad
  contadorEnvios++;
  bool corrompida = SIMULAR_RUIDO && (contadorEnvios % 6 == 0);
  if (corrompida) t[3] ^= 0x01;                // ruido simulado a proposito
  caracteristicaEntrada.writeValue(t, 4);

  Serial.print("Envie: ");
  for (int i = 0; i < 4; i++) {
    if (t[i] < 0x10) Serial.print("0");
    Serial.print(t[i], HEX);
    Serial.print(" ");
  }
  Serial.println(corrompida ? " <- firma danada a proposito" : "");
}

void ponerLed(bool encendido) {
  ledEncendido = encendido;
  digitalWrite(LED_PIN, encendido ? HIGH : LOW);
  digitalWrite(LED_BUILTIN, encendido ? HIGH : LOW);
}

void enviarSiguiente() {
  switch (turno) {
    case 0: {                                   // leer el sensor y enviar temperatura
      float t = dht.readTemperature();
      float h = dht.readHumidity();
      if (isnan(t) || isnan(h)) {
        errorSensor = true;
        enviarTrama(TIPO_ERROR_SENSOR, 1);
      } else {
        errorSensor = false;
        ultimaTemp = t;
        ultimaHum = h;
        enviarTrama(TIPO_TEMPERATURA, (uint8_t)constrain((int)round(t), 0, 255));
      }
      break;
    }
    case 1:
      if (!errorSensor) enviarTrama(TIPO_HUMEDAD, (uint8_t)constrain((int)round(ultimaHum), 0, 100));
      break;
    case 2:
      enviarTrama(TIPO_LED, ledEncendido ? 1 : 0);
      break;
    case 3:
      enviarTrama(TIPO_SECUENCIA, secuencia++);
      break;
  }
  turno = (turno + 1) % 4;
}

// ---------- Recepcion de tramas (app -> Arduino) ----------
void rechazar(const char* motivo) {
  rechazadas++;
  Serial.print("RECHAZADA: ");
  Serial.println(motivo);
}

void aceptar(const char* queHizo) {
  aceptadas++;
  Serial.print("ACEPTADA: ");
  Serial.println(queHizo);
}

void procesarTrama() {
  uint8_t t[8];
  int largo = caracteristicaComando.valueLength();
  if (largo > 8) largo = 8;
  caracteristicaComando.readValue(t, largo);

  Serial.print("Llego: ");
  for (int i = 0; i < largo; i++) {
    if (t[i] < 0x10) Serial.print("0");
    Serial.print(t[i], HEX);
    Serial.print(" ");
  }
  Serial.println();

  // 1) largo, 2) cabecera, 3) integridad: si algo falla se descarta sin responder
  if (largo != 4) { rechazar("largo incorrecto"); return; }
  if (t[0] != CABECERA) { rechazar("cabecera incorrecta"); return; }
  if (t[3] != (uint8_t)(t[1] ^ t[2])) { rechazar("la firma no coincide"); return; }

  uint8_t comando = t[1];
  uint8_t valor = t[2];

  // 4) comando y valor
  switch (comando) {
    case CMD_ACCESO:
      if (millis() < bloqueadoHasta) {
        rechazar("caja BLOQUEADA temporalmente");
        enviarTrama(TIPO_ACCESO, 3);
        return;
      }
      if (valor == CLAVE_ACCESO) {
        fallosClave = 0;
        accesoConcedido = true;
        turno = 0;
        ultimoEnvio = 0;
        aceptar("ACCESO CONCEDIDO");
        enviarTrama(TIPO_ACCESO, 1);
      } else {
        fallosClave++;
        if (fallosClave >= MAX_FALLOS) {
          bloqueadoHasta = millis() + BLOQUEO_MS;
          fallosClave = 0;
          rechazar("ACCESO DENEGADO -- BLOQUEADO 15 s");
          enviarTrama(TIPO_ACCESO, 3);
        } else {
          rechazar("ACCESO DENEGADO");
          enviarTrama(TIPO_ACCESO, 2);
        }
      }
      break;

    case CMD_LED:
      if (!accesoConcedido) { rechazar("sin acceso"); enviarTrama(TIPO_ACCESO, 4); return; }
      if (valor > 1) { rechazar("valor fuera de rango"); return; }
      ponerLed(valor == 1);
      aceptar(valor == 1 ? "LED encendido" : "LED apagado");
      enviarTrama(TIPO_LED, valor);          // confirmacion del estado real
      break;

    case CMD_PEDIR_LECTURA:
      if (!accesoConcedido) { rechazar("sin acceso"); enviarTrama(TIPO_ACCESO, 4); return; }
      if (valor != 1) { rechazar("valor fuera de rango"); return; }
      aceptar("lectura inmediata");
      turno = 0;
      ultimoEnvio = 0;
      break;

    default:
      rechazar("comando desconocido");
      break;
  }
}

void setup() {
  Serial.begin(9600);
  pinMode(LED_PIN, OUTPUT);
  pinMode(LED_BUILTIN, OUTPUT);
  ponerLed(false);
  dht.begin();

  if (!BLE.begin()) {
    Serial.println("Error al iniciar el modulo BLE (la placa debe ser UNO R4 WiFi).");
    while (1);
  }

  BLE.setLocalName(NOMBRE_DISPOSITIVO);
  BLE.setAdvertisedService(servicioCaja);
  servicioCaja.addCharacteristic(caracteristicaComando);
  servicioCaja.addCharacteristic(caracteristicaEntrada);
  BLE.addService(servicioCaja);
  BLE.advertise();

  Serial.print("Monitor IoT listo: ");
  Serial.println(NOMBRE_DISPOSITIVO);
  Serial.println("Esperando conexion del celular...");
}

void loop() {
  BLEDevice central = BLE.central();

  if (central) {
    Serial.print("Conectado a: ");
    Serial.println(central.address());
    accesoConcedido = false;
    secuencia = 0;
    turno = 0;

    while (central.connected()) {
      if (caracteristicaComando.written()) {
        procesarTrama();
      }
      if (accesoConcedido && caracteristicaEntrada.subscribed() &&
          millis() - ultimoEnvio >= INTERVALO_TRAMA) {
        ultimoEnvio = millis();
        enviarSiguiente();
      }
    }

    // Seguridad: al perder la conexion se apaga el actuador y se exige la clave otra vez
    accesoConcedido = false;
    ponerLed(false);
    Serial.println("Celular desconectado.");
    BLE.advertise();
  }
}
