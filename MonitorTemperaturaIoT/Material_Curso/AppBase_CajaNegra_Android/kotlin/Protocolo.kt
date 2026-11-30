package com.example.cajanegra

/*
  Protocolo.kt  --  ESTE ES EL ARCHIVO QUE USTEDES COMPLETAN (Parte D.1 y D.2 de la guia)

  Aqui vive "la fabrica de cartas": arma la trama que entiende la caja.
  Completen los TODO con LO QUE DESCUBRIERON (su bitacora y la tabla de la Parte C).

  Mientras queden TODO sin completar, la app compila y abre, pero al tocar
  "Enviar trama" se detiene con un aviso (NotImplementedError). Es normal:
  quiere decir que todavia falta completar firma() y trama().
*/
object Protocolo {

    // TODO 1-4: completen con SUS hallazgos (valores en hexadecimal, ej: 0x1F)
    const val CABECERA = 0x00
    const val CMD_PANTALLA = 0x00
    const val CMD_PARPADEO = 0x00
    const val CMD_ANIMACION = 0x00

    /** Firma de integridad de una trama (el ultimo byte). */
    fun firma(comando: Int, valor: Int): Int {
        TODO("5: ¿cómo se calcula el último byte?")
    }

    /** true si el valor tiene sentido para ese comando (Parte D.2). */
    fun valorValido(comando: Int, valor: Int): Boolean {
        // TODO 7: según SUS hallazgos, ¿qué rango acepta cada comando?
        return false
    }

    /** Arma la trama lista para enviar, o devuelve null si los datos no son válidos. */
    fun trama(comando: Int, valor: Int): ByteArray? {
        if (comando !in 0..0xFF || valor !in 0..0xFF) return null
        // TODO 7 (parte 2): si !valorValido(comando, valor) devuelvan null
        TODO("6: armar la trama completa en el orden correcto")
    }
}

/** Convierte bytes a texto hexadecimal para mostrarlos: "A5 01 ..." */
fun ByteArray.aHex(): String = joinToString(" ") { "%02X".format(it) }
