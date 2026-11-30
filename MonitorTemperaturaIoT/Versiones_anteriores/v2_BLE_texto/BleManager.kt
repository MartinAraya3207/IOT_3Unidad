package com.example.monitortemperaturaiot

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.UUID

data class DispositivoBle(val nombre: String, val direccion: String, val rssi: Int)

/**
 * Maneja la conexion BLE con el Arduino UNO R4 WiFi (servicio tipo "UART Nordic").
 * Es un singleton para que la conexion sobreviva a recomposiciones de la pantalla.
 * Los permisos se verifican en la pantalla antes de llamar a estas funciones.
 */
@SuppressLint("MissingPermission")
object BleManager {
    const val NOMBRE_DISPOSITIVO = "MonitorIoT"
    val SERVICE_UUID: UUID = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
    val RX_UUID: UUID = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E") // la app escribe
    val TX_UUID: UUID = UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E") // la app recibe (notify)
    private val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    private var appContext: Context? = null
    private val main = Handler(Looper.getMainLooper())
    private var gatt: BluetoothGatt? = null
    private var rxChar: BluetoothGattCharacteristic? = null
    private val buffer = StringBuilder()
    private val encontrados = mutableMapOf<String, BluetoothDevice>()
    private val detenerRunnable = Runnable { detenerEscaneo() }

    var estado by mutableStateOf("Desconectado")
    var escaneando by mutableStateOf(false)
    var conectado by mutableStateOf(false)
    var autenticado by mutableStateOf(false)
    var ledEncendido by mutableStateOf(false)
    var temperatura by mutableStateOf<Double?>(null)
    var humedad by mutableStateOf<Int?>(null)
    var tramasDescartadas by mutableStateOf(0)
    val dispositivos = mutableStateListOf<DispositivoBle>()
    @Volatile var ultimaLecturaMs: Long = 0L

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private fun adaptador(): BluetoothAdapter? {
        val ctx = appContext ?: return null
        val manager = ctx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    fun tieneBluetooth(): Boolean = adaptador() != null
    fun bluetoothActivo(): Boolean = adaptador()?.isEnabled == true
    fun lecturaReciente(): Boolean = System.currentTimeMillis() - ultimaLecturaMs < 15_000

    // ------------------------------ ESCANEO ------------------------------
    fun iniciarEscaneo() {
        val scanner = adaptador()?.bluetoothLeScanner
        if (scanner == null) {
            estado = "Bluetooth apagado o no disponible"
            return
        }
        if (escaneando) return
        dispositivos.clear()
        encontrados.clear()
        val ajustes = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        try {
            scanner.startScan(null, ajustes, scanCallback)
            escaneando = true
            estado = "Buscando el Arduino..."
            main.removeCallbacks(detenerRunnable)
            main.postDelayed(detenerRunnable, 12_000)
        } catch (e: SecurityException) {
            estado = "Falta el permiso de Bluetooth"
        }
    }

    fun detenerEscaneo() {
        main.removeCallbacks(detenerRunnable)
        if (!escaneando) return
        try {
            adaptador()?.bluetoothLeScanner?.stopScan(scanCallback)
        } catch (_: Exception) {
        }
        escaneando = false
        if (!conectado && dispositivos.isEmpty()) estado = "No se encontro el Arduino. Revisa que este encendido."
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val nombre = result.scanRecord?.deviceName ?: result.device.name
            val anunciaServicio = result.scanRecord?.serviceUuids?.any { it.uuid == SERVICE_UUID } == true
            val porNombre = nombre?.startsWith(NOMBRE_DISPOSITIVO) == true
            if (!anunciaServicio && !porNombre) return
            val dir = result.device.address
            encontrados[dir] = result.device
            val d = DispositivoBle(nombre ?: "Arduino", dir, result.rssi)
            val idx = dispositivos.indexOfFirst { it.direccion == dir }
            if (idx >= 0) dispositivos[idx] = d else dispositivos.add(d)
            estado = "Arduino encontrado. Toca Conectar."
        }

        override fun onScanFailed(errorCode: Int) {
            escaneando = false
            estado = "Error al buscar dispositivos (codigo $errorCode)"
        }
    }

    // ------------------------------ CONEXION ------------------------------
    fun conectar(direccion: String) {
        val ctx = appContext ?: return
        val dispositivo = encontrados[direccion] ?: return
        detenerEscaneo()
        cerrarGatt()
        estado = "Conectando..."
        gatt = dispositivo.connectGatt(ctx, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    fun desconectar() {
        cerrarGatt()
        limpiarConexion("Desconectado")
    }

    private fun cerrarGatt() {
        try {
            gatt?.disconnect()
            gatt?.close()
        } catch (_: Exception) {
        }
        gatt = null
        rxChar = null
    }

    private fun limpiarConexion(mensaje: String) {
        gatt = null
        rxChar = null
        conectado = false
        autenticado = false
        ledEncendido = false
        buffer.setLength(0)
        estado = mensaje
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                main.post { estado = "Conectado. Descubriendo servicios..." }
                g.discoverServices()
            } else {
                try {
                    g.close()
                } catch (_: Exception) {
                }
                main.post {
                    if (gatt === g || gatt == null) limpiarConexion("Desconectado del Arduino")
                }
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            val servicio = g.getService(SERVICE_UUID)
            val rx = servicio?.getCharacteristic(RX_UUID)
            val tx = servicio?.getCharacteristic(TX_UUID)
            val cccd = tx?.getDescriptor(CCCD_UUID)
            if (status != BluetoothGatt.GATT_SUCCESS || rx == null || tx == null || cccd == null) {
                main.post { estado = "El dispositivo no tiene el servicio esperado" }
                g.disconnect()
                return
            }
            rxChar = rx
            g.setCharacteristicNotification(tx, true)
            if (Build.VERSION.SDK_INT >= 33) {
                g.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            } else {
                @Suppress("DEPRECATION")
                cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                g.writeDescriptor(cccd)
            }
        }

        override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            main.post {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    conectado = true
                    estado = "Conectado. Ingresa el PIN para continuar."
                } else {
                    estado = "No se pudo activar las notificaciones (codigo $status)"
                }
            }
        }

        // Android 13 o superior
        override fun onCharacteristicChanged(
            g: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            recibir(value)
        }

        // Android 12 o inferior
        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            val datos = characteristic.value ?: return
            recibir(datos)
        }
    }

    // ------------------------------ RECEPCION ------------------------------
    private fun recibir(datos: ByteArray) {
        val texto = String(datos, Charsets.UTF_8)
        main.post {
            buffer.append(texto)
            if (buffer.length > 200) buffer.setLength(0)
            while (true) {
                val i = buffer.indexOf("\n")
                if (i < 0) break
                val linea = buffer.substring(0, i)
                buffer.delete(0, i + 1)
                procesarLinea(linea)
            }
        }
    }

    private val regexLectura = Regex("^T=(-?\\d+(?:\\.\\d+)?),H=(\\d+)$")

    private fun procesarLinea(linea: String) {
        val cuerpo = Protocolo.validar(linea)
        if (cuerpo == null) {
            tramasDescartadas++
            estado = "Trama descartada: checksum invalido"
            return
        }
        val lectura = regexLectura.matchEntire(cuerpo)
        if (lectura != null) {
            temperatura = lectura.groupValues[1].toDoubleOrNull()
            humedad = lectura.groupValues[2].toIntOrNull()
            ultimaLecturaMs = System.currentTimeMillis()
            return
        }
        when (cuerpo) {
            "OK=AUTH" -> { autenticado = true; estado = "Autenticado. Recibiendo datos." }
            "OK=LED_ON" -> { ledEncendido = true; estado = "LED encendido" }
            "OK=LED_OFF" -> { ledEncendido = false; estado = "LED apagado" }
            "ERR=PIN" -> estado = "PIN incorrecto"
            "ERR=BLOQUEADO" -> estado = "Demasiados intentos: el Arduino cerro la conexion"
            "ERR=NOAUTH" -> estado = "Primero ingresa el PIN"
            "ERR=SENSOR" -> estado = "El Arduino no pudo leer el DHT11. Revisa el cableado."
            "ERR=CHECKSUM" -> estado = "El Arduino rechazo el comando (checksum)"
            "ERR=CMD" -> estado = "Comando desconocido"
            else -> estado = "Mensaje: $cuerpo"
        }
    }

    // ------------------------------ ENVIO ------------------------------
    private fun enviar(comando: String): Boolean {
        val g = gatt ?: return false
        val c = rxChar ?: return false
        val datos = Protocolo.armar(comando).toByteArray(Charsets.UTF_8)
        return try {
            if (Build.VERSION.SDK_INT >= 33) {
                g.writeCharacteristic(c, datos, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) ==
                    BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                c.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                @Suppress("DEPRECATION")
                c.value = datos
                @Suppress("DEPRECATION")
                g.writeCharacteristic(c)
            }
        } catch (e: SecurityException) {
            false
        }
    }

    fun autenticar(pin: String) {
        if (!enviar("AUTH:$pin")) estado = "No se pudo enviar el PIN"
    }

    fun setLed(encender: Boolean) {
        if (!enviar(if (encender) "LED_ON" else "LED_OFF")) estado = "No se pudo enviar el comando"
    }

    fun pedirTemperatura() {
        if (!enviar("GET_TEMP")) estado = "No se pudo solicitar la lectura"
    }
}
