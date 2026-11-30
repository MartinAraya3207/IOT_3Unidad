package com.example.cajanegra

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.UUID

/*
  BleIoT.kt  --  ARCHIVO YA RESUELTO (no hace falta modificarlo)

  Es el controlador Bluetooth de la sesion 9 (escanear, conectar, escribir),
  mas la funcion enviarBytes() que se pide en la Parte D.3 de la guia.
  Concentra toda la logica BLE y expone su estado a Compose.
*/

enum class EstadoBle { INACTIVO, ESCANEANDO, CONECTANDO, LISTO, DESCONECTADO, ERROR }

// Los permisos se piden ANTES (ver PermisosBluetooth.kt). Aqui asumimos que ya estan concedidos.
@SuppressLint("MissingPermission")
class BleIoT(private val context: Context) {

    companion object {
        // Mismos UUID del sketch del Arduino (CajaNegra_BLE y MiCaja_BLE)
        val SERVICIO: UUID = UUID.fromString("19b10000-e8f2-537e-4f6c-d104768a1214")
        val COMANDO: UUID = UUID.fromString("19b10001-e8f2-537e-4f6c-d104768a1214")
    }

    var estado by mutableStateOf(EstadoBle.INACTIVO); private set
    var mensaje by mutableStateOf("Sin conexión"); private set
    val encontrados = mutableStateListOf<ScanResult>()

    private val adapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    private val handler = Handler(Looper.getMainLooper())
    private var gatt: BluetoothGatt? = null
    private var caracteristica: BluetoothGattCharacteristic? = null

    // ---------- B: ESCANEO ----------
    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            if (encontrados.none { it.device.address == result.device.address }) {
                encontrados.add(result)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            estado = EstadoBle.ERROR
            mensaje = "Falló el escaneo (código $errorCode)"
        }
    }

    fun escanear() {
        if (adapter == null || !adapter.isEnabled) {
            estado = EstadoBle.ERROR
            mensaje = "Active el Bluetooth del celular"
            return
        }
        encontrados.clear()
        val filtro = ScanFilter.Builder().setServiceUuid(ParcelUuid(SERVICIO)).build()
        val ajustes = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        adapter.bluetoothLeScanner.startScan(listOf(filtro), ajustes, scanCallback)
        estado = EstadoBle.ESCANEANDO
        mensaje = "Buscando dispositivos…"
        // Un escaneo no debe quedar abierto: gasta batería. Lo cortamos a los 10 s.
        handler.postDelayed({ detenerEscaneo() }, 10_000)
    }

    fun detenerEscaneo() {
        if (estado == EstadoBle.ESCANEANDO) {
            adapter?.bluetoothLeScanner?.stopScan(scanCallback)
            estado = EstadoBle.INACTIVO
            mensaje = if (encontrados.isEmpty()) "No se encontró ningún dispositivo"
            else "Elija su dispositivo"
        }
    }

    // ---------- C: CONEXIÓN ----------
    private val gattCallback = object : BluetoothGattCallback() {

        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    mensaje = "Conectado. Descubriendo servicios…"
                    g.discoverServices()   // paso obligatorio antes de leer/escribir
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    caracteristica = null
                    estado = EstadoBle.DESCONECTADO
                    mensaje = "Desconectado"
                    g.close()              // libera recursos del sistema
                }
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            val c = g.getService(SERVICIO)?.getCharacteristic(COMANDO)
            if (status == BluetoothGatt.GATT_SUCCESS && c != null) {
                caracteristica = c
                estado = EstadoBle.LISTO
                mensaje = "Listo para enviar comandos"
            } else {
                estado = EstadoBle.ERROR
                mensaje = "No se encontró la característica de comando"
            }
        }
    }

    fun conectar(dispositivo: BluetoothDevice) {
        detenerEscaneo()
        estado = EstadoBle.CONECTANDO
        mensaje = "Conectando…"
        gatt = dispositivo.connectGatt(
            context, false, gattCallback, BluetoothDevice.TRANSPORT_LE
        )
    }

    fun desconectar() {
        gatt?.disconnect()
    }

    fun cerrar() {                       // llamar al salir de la pantalla
        handler.removeCallbacksAndMessages(null)
        adapter?.bluetoothLeScanner?.stopScan(scanCallback)
        gatt?.close()
        gatt = null
    }

    // ---------- D: ESCRITURA ----------
    // Parte D.3 de la guia: envia CUALQUIER arreglo de bytes
    fun enviarBytes(datos: ByteArray) {
        val g = gatt ?: return
        val c = caracteristica ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+: la API nueva recibe el valor directamente
            g.writeCharacteristic(c, datos, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
        } else {
            // Android 12 o menor: API antigua (deprecada, pero necesaria)
            @Suppress("DEPRECATION")
            run {
                c.value = datos
                c.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                g.writeCharacteristic(c)
            }
        }
    }

    // Comportamiento de la sesion 9: un solo byte
    fun enviar(valor: Int) = enviarBytes(byteArrayOf(valor.toByte()))
}
