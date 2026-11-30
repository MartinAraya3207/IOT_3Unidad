package com.example.monitortemperaturaiot

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class EstadoAcceso { SIN_AUTENTICAR, CONCEDIDO, DENEGADO, BLOQUEADO, REQUERIDO }

/**
 * Logica de la sesion con el Arduino por BLE:
 *  - envia comandos (acceso, LED, pedir lectura) armados con Protocolo.trama()
 *  - recibe tramas, las valida con Entrada.interpretar() y actualiza el estado
 *  - mide la estabilidad: tramas recibidas, validas, descartadas y perdidas
 *
 * La clave de acceso NO se guarda: se envia una vez y se descarta.
 */
class MonitorBle(private val ble: BleIoT) {

    var temperatura by mutableStateOf<Int?>(null); private set
    var humedad by mutableStateOf<Int?>(null); private set
    var ledEncendido by mutableStateOf(false); private set
    var acceso by mutableStateOf(EstadoAcceso.SIN_AUTENTICAR); private set
    var mensaje by mutableStateOf("Sin datos todavía"); private set

    var recibidas by mutableStateOf(0); private set
    var validas by mutableStateOf(0); private set
    var perdidas by mutableStateOf(0); private set
    val descartadas: Int get() = recibidas - validas

    private var ultimaSecuencia = -1

    fun iniciar() {
        ble.alRecibir = { bytes -> procesar(bytes) }
    }

    fun detener() {
        ble.alRecibir = null
    }

    /** Se llama cuando se pierde la conexion: el Arduino tambien exige la clave de nuevo. */
    fun reiniciarSesion() {
        acceso = EstadoAcceso.SIN_AUTENTICAR
        ledEncendido = false
        temperatura = null
        humedad = null
        ultimaSecuencia = -1
        mensaje = "Sin datos todavía"
    }

    fun reiniciarContadores() {
        recibidas = 0
        validas = 0
        perdidas = 0
        ultimaSecuencia = -1
    }

    // ---------------- app -> Arduino ----------------
    fun autenticar(clave: Int) = enviar(Protocolo.CMD_ACCESO, clave)

    fun setLed(encender: Boolean) = enviar(Protocolo.CMD_LED, if (encender) 1 else 0)

    fun pedirLectura() = enviar(Protocolo.CMD_PEDIR_LECTURA, 1)

    private fun enviar(comando: Int, valor: Int): Boolean {
        if (ble.estado != EstadoBle.LISTO) {
            mensaje = "No hay conexión con el Arduino"
            return false
        }
        val trama = Protocolo.trama(comando, valor)
        if (trama == null) {
            mensaje = "Trama no válida: no se envía"
            return false
        }
        ble.enviarBytes(trama)
        return true
    }

    // ---------------- Arduino -> app ----------------
    private fun procesar(bytes: ByteArray) {
        recibidas++
        when (val r = Entrada.interpretar(bytes)) {
            is Lectura.Descartada -> mensaje = "Trama descartada: ${r.motivo}"
            is Lectura.Valida -> {
                validas++
                when (r.tipo) {
                    Entrada.TIPO_TEMPERATURA -> temperatura = r.valor
                    Entrada.TIPO_HUMEDAD -> humedad = r.valor
                    Entrada.TIPO_LED -> ledEncendido = r.valor == 1
                    Entrada.TIPO_ERROR_SENSOR -> mensaje = "El Arduino no pudo leer el DHT11. Revisa el cableado."
                    Entrada.TIPO_SECUENCIA -> contarPerdidas(r.valor)
                    Entrada.TIPO_ACCESO -> when (r.valor) {
                        1 -> { acceso = EstadoAcceso.CONCEDIDO; mensaje = "Acceso concedido" }
                        2 -> { acceso = EstadoAcceso.DENEGADO; mensaje = "Clave incorrecta" }
                        3 -> { acceso = EstadoAcceso.BLOQUEADO; mensaje = "Demasiados intentos: espera 15 segundos" }
                        4 -> { acceso = EstadoAcceso.REQUERIDO; mensaje = "Primero ingresa la clave de acceso" }
                    }
                }
            }
        }
    }

    /** La secuencia sube de a 1 (0..255). Si salta, faltaron tramas por el camino. */
    private fun contarPerdidas(valor: Int) {
        if (ultimaSecuencia >= 0) {
            val esperado = (ultimaSecuencia + 1) and 0xFF
            if (valor != esperado) perdidas += (valor - esperado) and 0xFF
        }
        ultimaSecuencia = valor
    }
}
