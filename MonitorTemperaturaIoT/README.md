# Monitor de Temperatura IoT — Arduino UNO R4 WiFi + Android + Firebase

TI3042 Aplicaciones Móviles para IoT, Unidad 3.

La app Android se conecta por **Bluetooth BLE** al Arduino UNO R4 WiFi (BLE integrado, no necesita HC-05). Desde la app puedes ver la temperatura y humedad del **DHT11**, encender y apagar un **LED**, y registrar o eliminar lecturas en **Firebase**.

```
DHT11 + LED ── Arduino UNO R4 WiFi ◄── BLE, tramas de 4 bytes ──► App Android ──► Firebase
              (Arduino IDE)                                        (Android Studio)
```

## Contenido

| Carpeta / archivo | Para qué sirve |
|---|---|
| `Arduino/MonitorTemperaturaIoT/` | **Sketch principal** (BLE, DHT11, LED) |
| `app/` | Proyecto Android (Kotlin + Jetpack Compose) |
| `firebase/firestore.rules` | Reglas de Firestore |
| `DOCUMENTACION_RUBRICA_U3.md` | Dónde se cumple cada criterio 3.1.1 a 3.1.4 |
| `PROMPT_PARA_IA_RUBRICA.md` | Texto para pedirle a una IA que revise o agregue la parte 3 de la rúbrica |
| `PLAN_PRUEBAS.md`, `SEGURIDAD_OT.md` | Pruebas y controles de seguridad |
| `Arduino/MonitorTemperaturaIoT_Serial/` y `Puente/` | **Modo alterno** por USB y comandos, sin celular (versión anterior) |
| `Material_Curso/` | Archivos del curso tal como se entregaron, y `Completados/` con los TODO resueltos |
| `Versiones_anteriores/` | Copias de la Evaluación 2 y de las versiones 2 y 3. No se borró nada |
| `INSTRUCCIONES_PASO_A_PASO.txt`, `README.txt`, `COMPATIBILIDAD_INACAP_API37.txt`, `DOCUMENTACION_RUBRICA.md`, `MOCKUP/` | Archivos originales de la Evaluación 2, sin cambios |

## 1. Hardware

Arduino UNO R4 WiFi, protoboard, módulo DHT11 (3 pines), LED rojo, resistencia de 220 Ω y unos 5 cables. **No se usan** el TMP36, el HC-05 ni las resistencias de 1 kΩ y 2 kΩ.

| Componente | Conexión |
|---|---|
| DHT11, pin `S` (señal) | Pin digital **8** (`DHT_PIN`) |
| DHT11, pin `+` | 5V |
| DHT11, pin `-` | GND |
| LED, pata larga (+) | Resistencia 220 Ω → pin **7** (`LED_PIN`) |
| LED, pata corta (−) | GND |

Si tu cable de señal está en otro pin, cambia `DHT_PIN` en el sketch.

## 2. Arduino IDE

1. **Gestor de placas:** instala **Arduino UNO R4 Boards**.
2. **Gestor de librerías:** instala **ArduinoBLE**, **DHT sensor library** (Adafruit) y **Adafruit Unified Sensor**.
3. Abre `Arduino/MonitorTemperaturaIoT/MonitorTemperaturaIoT.ino`, elige **Arduino UNO R4 WiFi** y el puerto, y pulsa **Subir**.
4. Abre el Monitor Serie a **9600**. Debe decir `Monitor IoT listo: MonitorIoT-01`.
5. Cambia `NOMBRE_DISPOSITIVO` (número de tu dupla) y `CLAVE_ACCESO` (por defecto `0x2A`) antes de entregar.

## 3. Probar el Arduino con nRF Connect (opcional, antes de la app)

1. Escanea y conecta **MonitorIoT-01**. Entra al servicio `19b10000-…`.
2. En la característica `…0002` activa las notificaciones.
3. En la característica `…0001` escribe estos bytes en hexadecimal, uno por vez:

| Bytes | Qué hace |
|---|---|
| `A5 10 2A 3A` | Entrega la clave `2A`; el Arduino responde y empieza a enviar datos |
| `A5 30 01 31` | Enciende el LED |
| `A5 30 00 30` | Apaga el LED |
| `A5 31 01 30` | Pide una lectura inmediata |

4. **Desconéctate de nRF Connect** antes de abrir la app: el Arduino acepta un solo celular a la vez.

## 4. Firebase

El proyecto trae `app/google-services.json` del proyecto `proyecto-android1-a0486`. Si usas otro, reemplázalo.

1. **Authentication → Sign-in method:** habilita **Correo electrónico/contraseña**.
2. **Firestore Database:** créala si no existe.
3. **Firestore → Reglas:** pega `firebase/firestore.rules` y **Publica**. Permiten eliminar lecturas propias.

## 5. Android Studio

1. Copia la carpeta a una ruta corta fuera de OneDrive, por ejemplo `C:\AndroidProjects\MonitorTemperaturaIoT`.
2. **File → Open** y elige la carpeta con `settings.gradle.kts`.
3. **Settings → Build Tools → Gradle → Gradle JDK:** **JDK 17**. Pulsa **Sync Now** (Gradle 8.11.1).
4. Conecta un **celular Android físico** (el emulador no tiene Bluetooth) con Depuración USB y pulsa **Run**.

## 6. Uso de la app

1. Crea una cuenta o inicia sesión.
2. En **Arduino por Bluetooth (BLE)** pulsa **Dar permiso** si lo pide, luego **Buscar dispositivos** y toca **MonitorIoT-01**.
3. Escribe la **clave** (2 dígitos hexadecimales) y pulsa **Autenticar**. Con el valor por defecto es `2A`.
4. Con acceso concedido ves temperatura y humedad. El interruptor **LED** enciende y apaga el actuador, y el estado cambia cuando el Arduino lo confirma.
5. **Registrar lectura en Firebase** guarda la lectura actual. El interruptor “cada 30 s” lo hace solo.
6. En el historial puedes **Eliminar** tus lecturas, una por una o con **Eliminar mis lecturas**.
7. **Estabilidad** muestra tramas recibidas, válidas, descartadas y perdidas. **Panel de tramas (avanzado)** envía cualquier trama para probar el rechazo.

Para la demostración de integridad, pon `SIMULAR_RUIDO = true` en el sketch: cada 6 tramas llega una dañada y la app la descarta.

## 7. Modo alterno: USB y comandos (sin celular)

Sirve para probar con el emulador. Sube `Arduino/MonitorTemperaturaIoT_Serial/`, cierra el Monitor Serie y ejecuta el puente:

```bash
cd Puente
pip install -r requirements.txt
python puente_serial.py
```

La app y el puente deben usar la misma cuenta. Con el puente activo, la app muestra “Fuente: USB vía puente”. Si el BLE está autenticado, tiene prioridad.

## 8. Problemas frecuentes

| Síntoma | Qué revisar |
|---|---|
| No aparece el Arduino | Placa encendida, nRF Connect desconectado, Bluetooth activo y, en Android 11 o menor, la ubicación activada |
| “Clave incorrecta” o “bloqueado” | Que coincida con `CLAVE_ACCESO`; tras 3 fallos espera 15 segundos |
| “No se encontró la característica” | Que el sketch cargado sea el de `Arduino/MonitorTemperaturaIoT/` |
| `ERR` del DHT11 en la app | Cableado, `DHT_PIN` y librería instalada |
| La app muestra “Firebase no está configurado” | Falta `app/google-services.json` |
| Error de permisos de Firestore | Reglas publicadas (paso 4.3) |
| Falla Gradle Sync | JDK 17, internet y no abrir desde OneDrive |

## 9. Lo que no está verificado

El código no se compiló ni se probó con tu hardware aquí. Se verificó la lógica de `Protocolo.kt` y `Entrada.kt` en la JVM, y la sintaxis de los archivos Kotlin. Prueba en tu celular y anota resultados en `PLAN_PRUEBAS.md`.
