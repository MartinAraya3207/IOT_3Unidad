# Prompt para pedirle a una IA que agregue la parte 3 de la rúbrica

Copia y pega esto en la IA, adjuntando el proyecto completo (el zip):

---

Eres un asistente de programación para Android (Kotlin, Jetpack Compose) y Arduino. Te adjunto el proyecto **MonitorTemperaturaIoT** de la asignatura TI3042 Aplicaciones Móviles para IoT, Unidad 3.

**Regla principal:** no borres ni renombres ningún archivo existente. Si debes reemplazar algo, deja la copia original en `Versiones_anteriores/`.

**Contexto técnico**
- Arduino UNO R4 WiFi con BLE integrado, sensor DHT11 y un LED.
- Comunicación BLE con tramas de 4 bytes `[0xA5, tipo/comando, valor, firma]` y `firma = tipo XOR valor`. UUID del servicio `19b10000-e8f2-537e-4f6c-d104768a1214`, comando `…0001`, entrada `…0002`.
- La app ya tiene login con Firebase, historial en Firestore y la opción de eliminar lecturas. Mantenlos como están.

**Tarea:** revisa que el proyecto cumpla y, si falta algo, agrégalo, cada uno de estos criterios de la rúbrica (3.1.1 a 3.1.4):

1. 3.1.1.1 Instrucciones de programación que cumplan estándares de envío de información segura (10 pts).
2. 3.1.1.2 Integridad de los datos enviados y recibidos durante la codificación (10 pts).
3. 3.1.1.3 Comunicación serial con cifrado o medidas de seguridad adecuadas (5 pts).
4. 3.1.2.4 Envío de instrucciones desde la app al microcontrolador (10 pts).
5. 3.1.2.5 Recepción en la app de instrucciones del microcontrolador (10 pts).
6. 3.1.2.6 Sensores y actuadores responden a las instrucciones de la app (10 pts).
7. 3.1.3.7 El microcontrolador envía instrucciones a la app (10 pts).
8. 3.1.3.8 El microcontrolador recibe instrucciones de la app (10 pts).
9. 3.1.3.9 Estabilidad de la conexión bidireccional (5 pts).
10. 3.1.4.10 Conexión app–dispositivo IoT que cumple estándares ISO de seguridad (10 pts).
11. 3.1.4.11 Protección de datos personales durante la conexión (5 pts).
12. 3.1.4.12 Gestión segura de credenciales y datos sensibles en la app (5 pts).

**Cómo quiero la respuesta**
- Una tabla con los 12 criterios: dónde se cumple (archivo y función), cómo demostrarlo y qué falta.
- Solo los cambios mínimos necesarios, con el código completo de cada archivo modificado.
- No afirmes que algo está probado ni certificado ISO si no lo está. Dime qué límites tiene cada medida de seguridad (por ejemplo, que la firma XOR no es cifrado).
- Todo en español, con comentarios breves en el código.

---
