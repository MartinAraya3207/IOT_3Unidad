package com.example.monitortemperaturaiot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/*
  PantallaBle.kt  --  ARCHIVO YA RESUELTO (no hace falta modificarlo)

  Pantalla de la sesion 9 (buscar, listar, conectar) con el PanelProtocolo
  de la Parte D.4 ya colocado dentro del bloque "LISTO".
  Se dejan los botones Encender/Apagar de la sesion 9 para el "experimento rapido".
*/

@Composable
fun PantallaBle() {
    val context = LocalContext.current
    val ble = remember { BleIoT(context.applicationContext) }

    // Al salir de la pantalla, cerramos escaneo y conexión
    DisposableEffect(Unit) { onDispose { ble.cerrar() } }

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Estado: ${ble.mensaje}", style = MaterialTheme.typography.titleMedium)

        Button(
            onClick = { ble.escanear() },
            enabled = ble.estado in listOf(
                EstadoBle.INACTIVO, EstadoBle.DESCONECTADO, EstadoBle.ERROR
            )
        ) { Text("Buscar dispositivos") }

        // Lista de dispositivos encontrados
        ble.encontrados.forEach { r ->
            val nombre = r.scanRecord?.deviceName ?: "(sin nombre)"
            OutlinedButton(onClick = { ble.conectar(r.device) }) {
                Text("$nombre · ${r.rssi} dBm")
            }
        }

        if (ble.estado == EstadoBle.LISTO) {
            // Parte D.4: panel para enviar cualquier comando y valor
            PanelProtocolo(ble)

            // Experimento rápido de la Parte D.3: el viejo envío de 1 byte de la sesión 9
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { ble.enviar(1) }) { Text("Encender (1 byte)") }
                Button(onClick = { ble.enviar(0) }) { Text("Apagar (1 byte)") }
            }
            TextButton(onClick = { ble.desconectar() }) { Text("Desconectar") }
        }
    }
}
