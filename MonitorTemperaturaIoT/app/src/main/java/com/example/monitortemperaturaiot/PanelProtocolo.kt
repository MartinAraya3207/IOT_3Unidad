package com.example.monitortemperaturaiot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/*
  PanelProtocolo.kt  --  ARCHIVO YA RESUELTO (no hace falta modificarlo)

  Panel de pruebas de la Parte D.4: permite enviar CUALQUIER comando y valor
  (en hexadecimal) y muestra exactamente qué bytes salieron.
  Usa Protocolo.trama(), que es lo que ustedes completan.
*/

@Composable
fun PanelProtocolo(ble: BleIoT) {
    var comando by remember { mutableStateOf("01") }
    var valor by remember { mutableStateOf("01") }
    var ultimo by remember { mutableStateOf("Aún no se ha enviado nada") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = comando, onValueChange = { comando = it },
                label = { Text("Comando (hex)") },
                singleLine = true, modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = valor, onValueChange = { valor = it },
                label = { Text("Valor (hex)") },
                singleLine = true, modifier = Modifier.weight(1f)
            )
        }

        Button(
            enabled = ble.estado == EstadoBle.LISTO,
            onClick = {
                val c = comando.toIntOrNull(16)
                val v = valor.toIntOrNull(16)
                val datos = if (c != null && v != null) Protocolo.trama(c, v) else null
                if (datos == null) {
                    ultimo = "Trama no válida: no se envía"
                } else {
                    ble.enviarBytes(datos)
                    ultimo = "Enviado: ${datos.aHex()}"
                }
            }
        ) { Text("Enviar trama") }

        Text(ultimo, style = MaterialTheme.typography.bodyMedium)
    }
}
