package com.example.monitortemperaturaiot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp

/*
  PanelLecturas.kt  --  ARCHIVO YA RESUELTO (no hace falta modificarlo)

  Muestra lo que la app va recibiendo del Arduino: contadores, la ultima
  lectura valida de cada tipo y un registro con los ultimos mensajes.
  Usa Entrada.interpretar(), que es lo que ustedes completan.
*/

@Composable
fun PanelLecturas(ble: BleIoT) {
    var recibidas by remember { mutableStateOf(0) }
    var validas by remember { mutableStateOf(0) }
    var ultimaAnalogica by remember { mutableStateOf<Int?>(null) }
    var ultimaSecuencia by remember { mutableStateOf<Int?>(null) }
    val registro = remember { mutableStateListOf<String>() }

    DisposableEffect(ble) {
        ble.alRecibir = { bytes ->
            recibidas++
            when (val r = Entrada.interpretar(bytes)) {
                is Lectura.Valida -> {
                    validas++
                    if (r.tipo == Entrada.TIPO_ANALOGICO) ultimaAnalogica = r.valor
                    if (r.tipo == Entrada.TIPO_SECUENCIA) ultimaSecuencia = r.valor
                    registro.add(0, "OK          ${bytes.aHex()}")
                }
                is Lectura.Descartada -> {
                    registro.add(0, "DESCARTADA  ${bytes.aHex()}  (${r.motivo})")
                }
            }
            while (registro.size > 8) registro.removeAt(registro.lastIndex)
        }
        onDispose { ble.alRecibir = null }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Tramas recibidas: $recibidas  |  válidas: $validas  |  descartadas: ${recibidas - validas}",
            style = MaterialTheme.typography.titleSmall)
        Text("Lectura analógica (A0): ${ultimaAnalogica ?: "—"}")
        Text("Número de secuencia: ${ultimaSecuencia ?: "—"}")
        registro.forEach { linea ->
            Text(linea, style = MaterialTheme.typography.bodySmall)
        }
    }
}
