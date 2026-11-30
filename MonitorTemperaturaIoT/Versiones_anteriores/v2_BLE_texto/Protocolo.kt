package com.example.monitortemperaturaiot

/**
 * Protocolo de texto entre la app y el Arduino.
 *  App -> Arduino : COMANDO*CS\n
 *  Arduino -> App : $CUERPO*CS\n
 * CS = XOR de los caracteres del cuerpo, en 2 digitos hexadecimales (control de integridad).
 */
object Protocolo {
    fun checksum(cuerpo: String): String {
        var x = 0
        for (c in cuerpo) x = x xor c.code
        return String.format("%02X", x and 0xFF)
    }

    /** Arma un comando listo para enviar, por ejemplo "LED_ON*5B\n". */
    fun armar(comando: String): String = comando + "*" + checksum(comando) + "\n"

    /** Devuelve el cuerpo de la trama si el checksum es correcto, o null si esta corrupta. */
    fun validar(linea: String): String? {
        val l = linea.trim()
        if (!l.startsWith("$")) return null
        val i = l.lastIndexOf('*')
        if (i < 0 || l.length != i + 3) return null
        val cuerpo = l.substring(1, i)
        val recibido = l.substring(i + 1)
        return if (checksum(cuerpo).equals(recibido, ignoreCase = true)) cuerpo else null
    }
}
