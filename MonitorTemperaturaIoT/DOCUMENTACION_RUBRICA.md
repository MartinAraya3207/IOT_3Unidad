# Monitor de Temperatura IoT — guía de entrega y verificación

## Qué incorpora el código
- Login y creación de cuenta mediante Firebase Authentication (correo/contraseña).
- Pantalla de monitoreo y controles interactivos para solicitar temperatura y encender/apagar un LED por Bluetooth clásico SPP.
- Registro de temperatura en Cloud Firestore con fecha/hora, UID y correo de la persona que generó el registro, y origen de la lectura.
- Historial sincronizado desde Firestore y campo que indica el último correo que registró una temperatura. Instalar la app en dos teléfonos y usar el mismo proyecto Firebase permite ver el historial compartido por Wi-Fi/datos móviles.
- Botón de prueba que guarda explícitamente una lectura SIMULADA de 24,5 °C; no debe presentarse como lectura real del sensor.
- Código Arduino de referencia en `Arduino/MonitorTemperaturaIoT.ino` para TMP36 + HC-05/HC-06 + LED.
- Reglas iniciales de Firestore en `firebase/firestore.rules`, plan de pruebas y controles de seguridad OT.

## Configuración obligatoria de Firebase
Este ZIP no puede contener credenciales de tu proyecto Firebase. Debes completar estos pasos para que la nube funcione:
1. Abre Firebase Console y crea/selecciona el proyecto del equipo.
2. En Authentication > Sign-in method, habilita **Email/Password**.
3. En configuración del proyecto, agrega una aplicación Android con el ID exacto `com.example.monitortemperaturaiot`.
4. Descarga `google-services.json` y cópialo dentro de `MonitorTemperaturaIoT/app/` (junto a `build.gradle.kts`). No lo compartas públicamente.
5. En Firestore Database, crea la base de datos y publica las reglas de `firebase/firestore.rules`. Revisa las reglas con el docente y evita reglas abiertas como `allow read, write: if true`.
6. Abre la carpeta `MonitorTemperaturaIoT` en Android Studio, sincroniza Gradle y ejecuta la app con internet.
7. Crea una cuenta en la pantalla de login o inicia sesión. Repite el inicio de sesión en un segundo teléfono usando una cuenta válida del mismo proyecto Firebase.

Si falta `google-services.json`, Authentication/Firestore no funcionarán. El archivo se omite intencionalmente porque debe corresponder al proyecto real del equipo.

## Esquema de datos de Firestore
Colección `temperaturas`, un documento por lectura:
- `temperatura`: número en grados Celsius.
- `fecha`: timestamp del servidor/registro.
- `usuarioUid`: UID de Firebase Authentication.
- `usuarioEmail`: correo de la cuenta que guardó la lectura.
- `origen`: `Bluetooth` o `Simulación de prueba`.

Colección `usuarios`, documento por UID:
- `email`: correo de la cuenta.
- `creadoEn`: fecha de creación.

La app muestra el usuario del registro más reciente por fecha. Esto es diferente de mostrar quién creó la cuenta más recientemente.

## Relación con los criterios de la rúbrica
- **2.1.1.1 Login:** implementado con Firebase Authentication; verificar tras configurar Firebase.
- **2.1.1.2 Monitor/Activador:** monitor, botones de consulta de temperatura y controles de LED. Revisar la interfaz con el docente y probar los controles con hardware.
- **2.1.2.3 Conectividad segura:** Bluetooth emparejado para el módulo serial y Firebase mediante conexiones HTTPS/TLS gestionadas por el SDK. Bluetooth SPP no se debe considerar cifrado extremo a extremo ni certificado.
- **2.1.2.4 Solución:** monitoreo, control y registro remoto; requiere una prueba real del hardware para demostrar lecturas físicas.
- **2.1.3.5 Seguridad ISO:** la app aplica algunos controles técnicos alineados con buenas prácticas, pero **no implica certificación ni garantiza cumplimiento formal ISO/IEC 27001 o ISO 27400**. La evaluación debe justificar controles y evidencias.
- **2.1.3.6 Seguridad OT:** ver `SEGURIDAD_OT.md`; debe revisarse y aprobarse con el docente.
- **2.1.4.7 Interconexión móvil:** Firestore sincroniza registros entre dos instalaciones conectadas a internet; demostrar en dos teléfonos. El enlace Bluetooth del sensor es teléfono-módulo, no teléfono-teléfono directo.
- **2.1.4.8 Estabilidad:** ejecutar y completar `PLAN_PRUEBAS.md`; el ZIP no afirma que esas pruebas ya hayan sido ejecutadas.

## Importante
El proyecto incluye implementación y documentación orientadas a la rúbrica, pero no se puede afirmar que obtendrá todos los puntos hasta configurar Firebase, compilar en tu entorno, probar en dos teléfonos y validar el hardware/criterios con el docente.
