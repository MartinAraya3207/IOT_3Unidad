# Plan de pruebas — completar antes de entregar

Registra resultado, fecha, modelo/versión Android y evidencia (captura/video). No marcar como aprobado sin ejecutar la prueba.

| ID | Escenario | Procedimiento | Resultado esperado | Resultado real |
|---|---|---|---|---|
| P01 | Login correcto | Iniciar sesión con cuenta creada en Firebase | Acceso al monitor | Pendiente |
| P02 | Login incorrecto | Contraseña errónea | Error visible; no entra | Pendiente |
| P03 | Crear usuario | Crear cuenta nueva con correo válido | Cuenta aparece en Firebase Authentication | Pendiente |
| P04 | Registro de prueba | Pulsar “Guardar prueba 24,5 °C” | Documento en `temperaturas` con fecha, UID, correo y origen simulado | Pendiente |
| P05 | Lectura real | Conectar el Arduino por BLE, ingresar la clave y pulsar “Solicitar lectura ahora” | Temperatura real recibida y guardada en Firestore | Pendiente; requiere hardware |
| P06 | Historial entre teléfonos | Iniciar sesión en dos teléfonos del mismo proyecto | Ambos ven el registro compartido | Pendiente |
| P07 | Último usuario | Crear lecturas desde dos cuentas | Se muestra el correo asociado a la lectura más reciente | Pendiente |
| P08 | Actuador | Enviar LED_ON y LED_OFF | LED cambia de estado y devuelve respuesta | Pendiente; requiere hardware |
| P09 | Bluetooth desconectado | Apagar el Arduino o el Bluetooth durante el uso | App muestra estado/error y no se cierra | Pendiente |
| P10 | Reconexión | Volver a conectar el Arduino (pide la clave otra vez) | Se reciben nuevas lecturas | Pendiente |
| P11 | Sin internet | Desactivar internet y probar sincronización | Error de nube visible; no afirmar que guardó en Firestore | Pendiente |
| P12 | Seguridad Firestore | Probar lectura/escritura sin iniciar sesión | Reglas deniegan acceso | Pendiente |
| P13 | Datos inválidos | Revisar entrada de lectura inválida | No se guarda temperatura no numérica | Pendiente |
| P14 | Uso prolongado | Dejar conectado 10–15 min | Sin bloqueo/cierre; anotar fallos o desconexiones | Pendiente |

## Pruebas de la rúbrica Unidad 3 (TI3042)

| ID | Criterio | Procedimiento | Resultado esperado | Resultado real |
|---|---|---|---|---|
| U01 | 3.1.2.4 / 3.1.3.8 | App envía clave y comandos; mirar el Monitor Serie (9600) | Líneas `Llego: A5 ..` y `ACEPTADA` | Pendiente |
| U02 | 3.1.2.5 / 3.1.3.7 | Con acceso concedido, observar la app | Temperatura, humedad y estado del LED se actualizan cada ~2 s | Pendiente |
| U03 | 3.1.2.6 | Encender y apagar el LED desde la app | LED físico cambia y la app confirma con la trama `0x22` | Pendiente |
| U04 | 3.1.1.2 | En el sketch poner `SIMULAR_RUIDO = true` | La app cuenta tramas descartadas (“la firma no coincide”) y no muestra datos dañados | Pendiente |
| U05 | 3.1.1.3 / 3.1.4.10 | Enviar un comando sin clave (panel de tramas: `30` `01`) | Arduino responde “sin acceso”; el LED no cambia | Pendiente |
| U06 | 3.1.1.3 | Ingresar la clave mal 3 veces | App dice “espera 15 segundos”; clave correcta también falla durante el bloqueo | Pendiente |
| U07 | 3.1.3.9 | Dejar conectado 10 min y anotar el contador “perdidas” | Perdidas cercanas a 0; anotar valores | Pendiente |
| U08 | 3.1.4.11 / 3.1.4.12 | Revisar que la clave no queda en pantalla ni en archivos; cerrar sesión | Campo enmascarado, se borra al enviar; no hay copia local | Pendiente |

## Criterio de aceptación
Registrar evidencia de cada prueba. Si falla, documentar el fallo y la corrección. No declarar estabilidad demostrada hasta completar las pruebas en dispositivos reales.
