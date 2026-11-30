package com.example.monitortemperaturaiot

/*
  Protocolo.kt  --  COMPLETADO (Parte D.1 y D.2 de la guia del curso)

  Aqui vive "la fabrica de cartas": arma las tramas que entiende el Arduino.
  Toda trama mide 4 bytes:  [ CABECERA, COMANDO, VALOR, FIRMA ]
  FIRMA = COMANDO XOR VALOR   (integridad: el Arduino descarta la trama si no coincide)

  Los comandos de la Caja Negra (0x01 a 0x03 y 0x10) se conservan para poder probar
  la app con el sketch del curso; los comandos 0x30 y 0x31 son los del Monitor IoT.
*/
object Protocolo {

    const val CABECERA = 0xA5

    // --- Caja Negra del curso ---
    const val CMD_PANTALLA = 0x01
    const val CMD_PARPADEO = 0x02
    const val CMD_ANIMACION = 0x03
    const val CMD_ACCESO = 0x10          // valor = clave de acceso (1 byte)

    // --- Monitor de temperatura IoT ---
    const val CMD_LED = 0x30             // valor: 0 apaga, 1 enciende
    const val CMD_PEDIR_LECTURA = 0x31   // valor: 1

    /** Firma de integridad de una trama (el ultimo byte): comando XOR valor. */
    fun firma(comando: Int, valor: Int): Int = (comando xor valor) and 0xFF

    /** true si el valor tiene sentido para ese comando (Parte D.2). */
    fun valorValido(comando: Int, valor: Int): Boolean = when (comando) {
        CMD_PANTALLA -> valor in 0..4
        CMD_PARPADEO -> valor in 1..5
        CMD_ANIMACION -> valor in 1..2
        CMD_ACCESO -> valor in 0..0xFF
        CMD_LED -> valor in 0..1
        CMD_PEDIR_LECTURA -> valor == 1
        else -> false
    }

    /** Arma la trama lista para enviar, o devuelve null si los datos no son validos. */
    fun trama(comando: Int, valor: Int): ByteArray? {
        if (comando !in 0..0xFF || valor !in 0..0xFF) return null
        if (!valorValido(comando, valor)) return null
        return byteArrayOf(
            CABECERA.toByte(),
            comando.toByte(),
            valor.toByte(),
            firma(comando, valor).toByte()
        )
    }
}

/** Convierte bytes a texto hexadecimal para mostrarlos: "A5 01 ..." */
fun ByteArray.aHex(): String = joinToString(" ") { "%02X".format(it) }
