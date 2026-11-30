package com.example.monitortemperaturaiot

/*
  Entrada.kt  --  COMPLETADO (Parte D de la guia del curso)

  "El cartero que abre la carta": recibe los 4 bytes que llegaron del Arduino y
  decide si la trama sirve o se descarta. Orden: largo -> cabecera -> firma -> tipo.
*/

sealed class Lectura {
    data class Valida(val tipo: Int, val valor: Int) : Lectura()
    data class Descartada(val motivo: String) : Lectura()
}

object Entrada {

    // Tipos de la Caja Emisora del curso
    const val TIPO_ANALOGICO = 0x10
    const val TIPO_SECUENCIA = 0x11

    // Tipos del Monitor de temperatura IoT
    const val TIPO_TEMPERATURA = 0x20
    const val TIPO_HUMEDAD = 0x21
    const val TIPO_LED = 0x22
    const val TIPO_ACCESO = 0x23
    const val TIPO_ERROR_SENSOR = 0x2F

    private val TIPOS_CONOCIDOS = setOf(
        TIPO_ANALOGICO, TIPO_SECUENCIA, TIPO_TEMPERATURA,
        TIPO_HUMEDAD, TIPO_LED, TIPO_ACCESO, TIPO_ERROR_SENSOR
    )

    /**
     * Revisa una trama recibida. Un Byte de Kotlin va de -128 a 127; para tratarlo
     * como 0 a 255 se usa  bytes[i].toInt() and 0xFF
     */
    fun interpretar(bytes: ByteArray): Lectura {
        if (bytes.size != 4) return Lectura.Descartada("largo incorrecto")

        val cabecera = bytes[0].toInt() and 0xFF
        if (cabecera != Protocolo.CABECERA) return Lectura.Descartada("cabecera incorrecta")

        val tipo = bytes[1].toInt() and 0xFF
        val valor = bytes[2].toInt() and 0xFF
        val firma = bytes[3].toInt() and 0xFF
        if (firma != Protocolo.firma(tipo, valor)) return Lectura.Descartada("la firma no coincide")

        if (tipo !in TIPOS_CONOCIDOS) return Lectura.Descartada("tipo desconocido")

        return Lectura.Valida(tipo, valor)
    }
}
