# Proyecto base — App de la Caja Negra (Parte D)

Con estos archivos pueden armar la app desde cero y llegar directo a lo que importa: **completar `Protocolo.kt`**.

## Qué trae esta carpeta

| Archivo | ¿Lo tocan? | Para qué sirve |
|---|---|---|
| `kotlin/BleIoT.kt` | No | Controlador Bluetooth de la sesión 9 (escanear, conectar, escribir) + `enviarBytes()` de la Parte D.3 |
| `kotlin/PermisosBluetooth.kt` | No | Pide los permisos de Bluetooth y muestra la app solo si están concedidos |
| `kotlin/PantallaBle.kt` | No | Pantalla: buscar, elegir dispositivo, conectar. Ya incluye el panel de la Parte D.4 |
| `kotlin/PanelProtocolo.kt` | No | Panel para enviar cualquier comando y valor en hexadecimal (Parte D.4) |
| `kotlin/MainActivity.kt` | No | Punto de entrada: reemplaza al `MainActivity.kt` que crea Android Studio |
| `kotlin/Protocolo.kt` | **SÍ** | **Aquí completan los TODO 1 a 7** con lo que descubrieron |
| `AndroidManifest_AGREGAR.xml` | Copiar | Líneas de permisos que se agregan al manifiesto |

## Paso a paso (unos 10 minutos)

1. **Android Studio → New Project → Empty Activity** (la que dice *Compose*).
   - Name: `CajaNegraApp`
   - **Package name: `com.example.cajanegra`** (así los archivos funcionan sin cambios)
   - Minimum SDK: **API 26** (Android 8.0)
2. Esperen a que termine el *Gradle sync*.
3. En el panel izquierdo abran `app > kotlin+java > com.example.cajanegra`. **Arrastren los 6 archivos `.kt`** de la carpeta `kotlin/` hasta ahí. Cuando pregunte por `MainActivity.kt`, elijan **Overwrite** (reemplazar).
4. Abran `app > manifests > AndroidManifest.xml` y peguen el contenido de `AndroidManifest_AGREGAR.xml` **antes** de la etiqueta `<application`.
5. Conecten el **celular físico** (el emulador no tiene Bluetooth) y presionen ▶ **Run**.
6. La app pide permiso de Bluetooth → *Dar permiso* → *Buscar dispositivos* → toquen su caja → debe decir **"Listo para enviar comandos"**.
7. Ahora abran `Protocolo.kt` y completen los TODO.

> **Si usaron otro nombre de paquete:** cambien la primera línea (`package ...`) de cada archivo `.kt` para que coincida con el de su proyecto. Android Studio lo marca en rojo si no coincide.

## ¿Ya tienen el proyecto de la sesión 9 funcionando?

No hace falta empezar de nuevo. Solo:

- Agreguen `Protocolo.kt` y `PanelProtocolo.kt`.
- En su `BleIoT.kt`, reemplacen `enviar(valor)` por `enviarBytes(...)` y `enviar(valor)` (Parte D.3 de la guía).
- Coloquen `PanelProtocolo(ble)` dentro del bloque `if (ble.estado == EstadoBle.LISTO)` de su pantalla.
- Cambien el `package` de los archivos nuevos al de su proyecto.

## Qué esperar mientras completan

- Con `Protocolo.kt` sin terminar, **la app compila y se conecta**, pero al tocar *Enviar trama* se detiene con `NotImplementedError`. Es lo esperado: falta completar `firma()` y `trama()`.
- Cuando estén completos, prueben primero con su **carita**, que ya descubrieron a mano en nRF Connect: la app debe enviar exactamente los mismos bytes y el Monitor Serie debe decir `ACEPTADA`.

## Problemas frecuentes

| Síntoma | Causa probable | Qué hacer |
|---|---|---|
| Rojo en `Protocolo`, `PantallaBle`, etc. | El `package` no coincide | Revisar la primera línea de cada archivo |
| No aparece ningún dispositivo | Caja apagada, nombre ya conectado en nRF Connect, o Bluetooth del celular apagado | Cerrar nRF Connect, reiniciar la placa, activar Bluetooth |
| No aparece nada en Android 11 o menor | Ubicación del celular desactivada | Activar la ubicación del sistema |
| "No se encontró la característica de comando" | UUID distinto entre app y sketch | Verificar que el sketch cargado sea `CajaNegra_BLE` o `MiCaja_BLE` |
| La app se cierra al buscar | Faltan los permisos del manifiesto | Revisar el paso 4 |
| Conecta, pero la caja dice "largo incorrecto" | Está usando `Encender (1 byte)` | Usar *Enviar trama* del panel, no los botones viejos |
