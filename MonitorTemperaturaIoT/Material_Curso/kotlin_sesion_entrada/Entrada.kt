package com.example.cajanegra

/*
  Entrada.kt  --  ESTE ES EL ARCHIVO QUE USTEDES COMPLETAN (Parte D de la guia)

  Aqui vive "el cartero que abre la carta": recibe los 4 bytes que llegaron
  del Arduino y decide si la trama sirve o se descarta, igual que hizo
  su Arduino en la sesion anterior, pero ahora en la app.

  Mientras queden TODO sin completar, la app compila y abre, pero TODAS las
  tramas apareceran como "DESCARTADA". Es normal: falta completar interpretar().

  Usan lo que ya completaron en Protocolo.kt (CABECERA y firma()).
*/

sealed class Lectura {
    data class Valida(val tipo: Int, val valor: Int) : Lectura()
    data class Descartada(val motivo: String) : Lectura()
}

object Entrada {

    // TODO 1: completen con lo que descubrieron en la Parte B (valores en hexadecimal)
    const val TIPO_ANALOGICO = 0x00
    const val TIPO_SECUENCIA = 0x00

    /**
     * Revisa una trama recibida. Orden recomendado: largo -> cabecera -> firma -> tipo.
     * Pista: un Byte de Kotlin va de -128 a 127. Para tratarlo como 0 a 255 usen
     *        bytes[i].toInt() and 0xFF
     */
    fun interpretar(bytes: ByteArray): Lectura {
        // TODO 2: si el largo no es el correcto -> return Lectura.Descartada("largo incorrecto")

        // TODO 3: si el primer byte no es Protocolo.CABECERA -> return Lectura.Descartada("cabecera incorrecta")

        // TODO 4: calcular Protocolo.firma(tipo, valor) y compararla con el ultimo byte.
        //         Si no coincide -> return Lectura.Descartada("la firma no coincide")

        // TODO 5: si el tipo no es TIPO_ANALOGICO ni TIPO_SECUENCIA -> return Lectura.Descartada("tipo desconocido")

        // TODO 6: si todo esta bien -> return Lectura.Valida(tipo, valor)

        return Lectura.Descartada("interpretar() sin completar")
    }
}
