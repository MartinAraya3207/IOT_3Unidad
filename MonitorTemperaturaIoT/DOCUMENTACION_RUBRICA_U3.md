# Rúbrica Unidad 3 (TI3042) — dónde se cumple cada criterio

Aprendizaje esperado 3.1: comunicación inalámbrica segura entre Arduino y app móvil, siguiendo recomendaciones de la familia ISO 27000.

**Medio de comunicación:** Bluetooth Low Energy (BLE), con el Arduino UNO R4 WiFi (BLE integrado). La guía permite Bluetooth o WiFi.
**Protocolo:** el mismo de la Caja Negra y la Caja Emisora del curso. Toda trama mide 4 bytes: `[ 0xA5, tipo/comando, valor, firma ]`, con `firma = tipo XOR valor`.

> Ningún criterio está “aprobado” por existir código. Cada fila indica qué demostrar al docente; los resultados reales se anotan en `PLAN_PRUEBAS.md`.

## 3.1.1 Codificación segura (25 puntos)

| Criterio | Puntos | Dónde está | Qué demostrar |
|---|---|---|---|
| 3.1.1.1 Instrucciones que cumplen estándares de envío seguro | 10 | `Protocolo.kt` y `procesarTrama()` del sketch: cabecera fija, largo exacto, rangos por comando, rechazo de lo desconocido | Enviar una trama con largo, cabecera o valor incorrecto desde el *Panel de tramas* y mostrar `RECHAZADA` en el Monitor Serie |
| 3.1.1.2 Integridad de los datos | 10 | Firma XOR en cada trama, validada en ambos sentidos (`Entrada.interpretar()` y el sketch) | Poner `SIMULAR_RUIDO = true`: la app descarta las tramas dañadas y las cuenta |
| 3.1.1.3 Medidas de seguridad en la comunicación | 5 | Clave de acceso, bloqueo de 15 s tras 3 fallos, sin acceso no hay datos ni control, el LED se apaga al desconectar | Clave incorrecta 3 veces, y comando sin acceso |

**Límite que debes decir en la presentación:** la firma XOR detecta errores de transmisión, pero **no es cifrado**. ArduinoBLE del UNO R4 no ofrece emparejamiento seguro, por eso la protección es de nivel aplicación.

## 3.1.2 Comunicación app → microcontrolador (30 puntos)

| Criterio | Puntos | Dónde está | Qué demostrar |
|---|---|---|---|
| 3.1.2.4 Envía instrucciones desde la app | 10 | `MonitorBle.kt` (`autenticar`, `setLed`, `pedirLectura`) → `BleIoT.enviarBytes()` | Monitor Serie con `Llego: A5 30 01 31` y `ACEPTADA: LED encendido` |
| 3.1.2.5 Recibe instrucciones en la app | 10 | `BleIoT.kt` (notificaciones) → `MonitorBle.procesar()` | Temperatura y humedad cambian en pantalla |
| 3.1.2.6 Sensores y actuadores responden | 10 | DHT11 y LED en el sketch; el estado del LED en la app sale de la confirmación del Arduino (`0x22`) | Encender el LED desde la app y mostrar el LED físico y el estado confirmado |

## 3.1.3 Microcontrolador, envío y recepción inalámbrica (25 puntos)

| Criterio | Puntos | Dónde está | Qué demostrar |
|---|---|---|---|
| 3.1.3.7 Envía al celular | 10 | `enviarTrama()` del sketch (notificaciones `0x20`, `0x21`, `0x22`, `0x11`, `0x23`) | Líneas `Envie: A5 20 18 38` en el Monitor Serie |
| 3.1.3.8 Recibe del celular | 10 | `procesarTrama()` del sketch | Líneas `Llego: ...` al usar la app |
| 3.1.3.9 Estabilidad de la conexión bidireccional | 5 | Trama de secuencia `0x11`; la app muestra recibidas, válidas, descartadas y **perdidas** | Dejar 10 minutos conectado y mostrar los contadores. Desconectar y reconectar |

## 3.1.4 Conexión segura con ISO (20 puntos)

| Criterio | Puntos | Dónde está | Qué demostrar |
|---|---|---|---|
| 3.1.4.10 Cumple estándares ISO de seguridad | 10 | Controles alineados con ISO/IEC 27001/27002: control de acceso (autenticación y bloqueo), integridad, mínimo privilegio (sin acceso no hay control) y registro de eventos (Monitor Serie). Ver `SEGURIDAD_OT.md` | Presentar la tabla de controles. **No afirmar certificación ISO**: es un diseño alineado con buenas prácticas |
| 3.1.4.11 Protege datos personales | 5 | La app no guarda la clave ni datos del Arduino en el teléfono. Firebase solo recibe temperatura, fecha, UID y correo del usuario autenticado. Las reglas limitan quién lee, crea y elimina | Mostrar `firebase/firestore.rules` y que la clave se borra tras enviarse |
| 3.1.4.12 Credenciales y datos sensibles | 5 | Clave en campo enmascarado, no persistente y no registrada. Inicio de sesión con Firebase Authentication. La contraseña del puente se pide por teclado | Mostrar que no hay claves escritas en el código de la app. Solo el Arduino conoce `CLAVE_ACCESO` |

## Seguridad: qué falta para un nivel mayor

- Emparejamiento y cifrado BLE reales (requiere otra placa o librería).
- Clave por desafío-respuesta en vez de un byte fijo.
- Cambiar `CLAVE_ACCESO` por una propia antes de entregar (por defecto `0x2A`, la de la caja del curso).
