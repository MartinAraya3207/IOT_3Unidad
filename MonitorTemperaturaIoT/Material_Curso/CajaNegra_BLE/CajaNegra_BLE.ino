/*
  CAJA NEGRA BLE  --  UA3 (TI3042 Aplicaciones Moviles para IoT)
  ---------------------------------------------------------------------
  SOLO PARA Arduino UNO R4 WiFi (BLE integrado + matriz LED de 12x8).

  SELLO DE LA CAJA: carguen este sketch tal como esta y NO LO LEAN.
  Hoy la placa es una "caja negra": solo conocen lo que entra (bytes que
  envian desde el celular) y lo que sale (la pantalla de puntos y el
  Monitor Serie). Mas adelante abrimos la caja y ustedes escriben la suya.

  Libreria: ArduinoBLE (Herramientas > Administrar bibliotecas).
  Monitor Serie: 9600 baudios (es su "instrumento de laboratorio").
  Si la trama es rechazada, la pantalla muestra una X un instante.
*/

#include <ArduinoBLE.h>
#include "Arduino_LED_Matrix.h"

// ====== CAMBIEN SOLO ESTA LINEA: el numero de su dupla ======
const char* NOMBRE_CAJA = "CajaNegra-01";
// ============================================================

// --- Parametros del protocolo (secretos hasta que se abre la caja) ---
const uint8_t CABECERA       = 0xA5;
const uint8_t CMD_PANTALLA   = 0x01;
const uint8_t CMD_PARPADEO   = 0x02;
const uint8_t CMD_ANIMACION  = 0x03;
const uint8_t CMD_ACCESO     = 0x10;
const uint8_t CLAVE_ACCESO   = 0x2A;
const int MAX_FALLOS = 3;
const unsigned long BLOQUEO_MS = 15000;

// Mismos UUID de la sesion 9 para que su app siga encontrando la placa.
BLEService servicioCaja("19b10000-e8f2-537e-4f6c-d104768a1214");
BLECharacteristic caracteristicaTrama("19b10001-e8f2-537e-4f6c-d104768a1214", BLERead | BLEWrite, 8);

ArduinoLEDMatrix matriz;
uint32_t actual[3] = {0, 0, 0};   // lo que la pantalla muestra "de fondo"

int aceptadas = 0;
int rechazadas = 0;
int fallosClave = 0;
unsigned long bloqueadoHasta = 0;

// ---------- Dibujos de 12 columnas x 8 filas ----------
const char* const CARITA[8] = {
  "............",
  "...##..##...",
  "...##..##...",
  "............",
  ".#........#.",
  "..#......#..",
  "...######...",
  "............"};
const char* const CORAZON[8] = {
  "............",
  "..##....##..",
  ".####..####.",
  ".##########.",
  ".##########.",
  "..########..",
  "...######...",
  "....####...."};
const char* const CORAZON_CHICO[8] = {
  "............",
  "............",
  "....##.##...",
  "....#####...",
  ".....###....",
  "......#.....",
  "............",
  "............"};
const char* const CHECK[8] = {
  "............",
  "..........#.",
  ".........##.",
  "#.......##..",
  "##.....##...",
  ".##...##....",
  "..##.##.....",
  "...###......"};
const char* const EQUIS[8] = {
  "............",
  "...#....#...",
  "....#..#....",
  ".....##.....",
  ".....##.....",
  "....#..#....",
  "...#....#...",
  "............"};
const char* const LLENA[8] = {
  "############","############","############","############",
  "############","############","############","############"};

// Convierte un dibujo de texto a los 3 numeros que entiende la matriz
void empaquetar(const char* const f[8], uint32_t out[3]) {
  out[0] = out[1] = out[2] = 0;
  for (int r = 0; r < 8; r++) {
    for (int c = 0; c < 12; c++) {
      if (f[r][c] == '#') {
        int idx = r * 12 + c;
        out[idx / 32] |= (uint32_t)1 << (31 - (idx % 32));
      }
    }
  }
}

void pintarFondo(const char* const f[8]) {
  empaquetar(f, actual);
  matriz.loadFrame(actual);
}

void destello(const char* const f[8], int ms) {
  uint32_t tmp[3];
  empaquetar(f, tmp);
  matriz.loadFrame(tmp);
  delay(ms);
  matriz.loadFrame(actual);
}

void marcador() {
  Serial.print("   [aceptadas: ");
  Serial.print(aceptadas);
  Serial.print(" | rechazadas: ");
  Serial.print(rechazadas);
  Serial.println("]");
}

void rechazar(const char* motivo) {
  rechazadas++;
  Serial.print("RECHAZADA: ");
  Serial.println(motivo);
  marcador();
  destello(EQUIS, 400);
}

void aceptar(const char* queHizo) {
  aceptadas++;
  Serial.print("ACEPTADA: ");
  Serial.println(queHizo);
  marcador();
}

void parpadeoPantalla(int veces) {
  uint32_t llena[3];
  empaquetar(LLENA, llena);
  uint32_t vacia[3] = {0, 0, 0};
  for (int i = 0; i < veces; i++) {
    matriz.loadFrame(llena);
    delay(200);
    matriz.loadFrame(vacia);
    delay(200);
  }
  matriz.loadFrame(actual);
}

void animacionLatido() {
  for (int i = 0; i < 3; i++) {
    destello(CORAZON_CHICO, 200);
    delay(100);
    destello(CORAZON, 250);
    delay(100);
  }
}

void animacionBarrido() {
  for (int c = 0; c < 12; c++) {
    uint32_t tmp[3] = {0, 0, 0};
    for (int r = 0; r < 8; r++) {
      int idx = r * 12 + c;
      tmp[idx / 32] |= (uint32_t)1 << (31 - (idx % 32));
    }
    matriz.loadFrame(tmp);
    delay(90);
  }
  matriz.loadFrame(actual);
}

void procesarTrama() {
  uint8_t t[8];
  int largo = caracteristicaTrama.valueLength();
  if (largo > 8) largo = 8;
  caracteristicaTrama.readValue(t, largo);

  Serial.print("Llego: ");
  for (int i = 0; i < largo; i++) {
    if (t[i] < 0x10) Serial.print("0");
    Serial.print(t[i], HEX);
    Serial.print(" ");
  }
  Serial.println();

  // 1) largo
  if (largo != 4) { rechazar("largo incorrecto"); return; }
  // 2) cabecera
  if (t[0] != CABECERA) { rechazar("cabecera incorrecta"); return; }
  // 3) integridad
  uint8_t firma = t[1] ^ t[2];
  if (t[3] != firma) { rechazar("la firma no coincide"); return; }

  uint8_t comando = t[1];
  uint8_t valor = t[2];

  // 4) comando y valor
  switch (comando) {
    case CMD_PANTALLA:
      if (valor > 4) { rechazar("valor fuera de rango"); return; }
      if (valor == 0) {
        aceptar("pantalla apagada");
        actual[0] = actual[1] = actual[2] = 0;
        matriz.loadFrame(actual);
      } else if (valor == 1) { aceptar("carita"); pintarFondo(CARITA); }
      else if (valor == 2)   { aceptar("corazon"); pintarFondo(CORAZON); }
      else if (valor == 3)   { aceptar("check"); pintarFondo(CHECK); }
      else                   { aceptar("equis"); pintarFondo(EQUIS); }
      break;

    case CMD_PARPADEO:
      if (valor < 1 || valor > 5) { rechazar("valor fuera de rango"); return; }
      aceptar("parpadeo");
      parpadeoPantalla(valor);
      break;

    case CMD_ANIMACION:
      if (valor < 1 || valor > 2) { rechazar("valor fuera de rango"); return; }
      aceptar(valor == 1 ? "animacion 1" : "animacion 2");
      if (valor == 1) animacionLatido(); else animacionBarrido();
      break;

    case CMD_ACCESO:
      if (millis() < bloqueadoHasta) {
        rechazar("caja BLOQUEADA temporalmente (demasiados intentos)");
        return;
      }
      if (valor == CLAVE_ACCESO) {
        fallosClave = 0;
        aceptar("ACCESO CONCEDIDO (check 3 s)");
        destello(CHECK, 3000);
      } else {
        fallosClave++;
        if (fallosClave >= MAX_FALLOS) {
          bloqueadoHasta = millis() + BLOQUEO_MS;
          fallosClave = 0;
          rechazar("ACCESO DENEGADO -- caja BLOQUEADA 15 s");
        } else {
          rechazar("ACCESO DENEGADO");
        }
      }
      break;

    default:
      rechazar("comando desconocido");
      break;
  }
}

void setup() {
  Serial.begin(9600);
  matriz.begin();

  if (!BLE.begin()) {
    Serial.println("Error al iniciar el modulo BLE.");
    while (1);
  }

  BLE.setLocalName(NOMBRE_CAJA);
  BLE.setAdvertisedService(servicioCaja);
  servicioCaja.addCharacteristic(caracteristicaTrama);
  BLE.addService(servicioCaja);
  BLE.advertise();

  Serial.print("Caja negra lista: ");
  Serial.println(NOMBRE_CAJA);
  Serial.println("Esperando tramas...");
}

void loop() {
  BLEDevice central = BLE.central();

  if (central) {
    Serial.print("Conectado a: ");
    Serial.println(central.address());

    while (central.connected()) {
      if (caracteristicaTrama.written()) {
        procesarTrama();
      }
    }

    Serial.println("Celular desconectado.");
  }
}
