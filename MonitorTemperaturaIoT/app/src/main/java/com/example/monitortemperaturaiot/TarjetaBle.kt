package com.example.monitortemperaturaiot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

/**
 * Tarjeta de conexion Bluetooth BLE: permisos, busqueda, conexion, clave de acceso
 * y contadores de estabilidad. Reutiliza BleIoT y PermisosBluetooth del curso.
 */
@Composable
internal fun TarjetaBle(ble: BleIoT, monitor: MonitorBle) {
    var clave by remember { mutableStateOf("") }
    var verPanel by remember { mutableStateOf(false) }

    // Si se pierde la conexion, el estado de la sesion se reinicia (el Arduino pide la clave de nuevo)
    LaunchedEffect(ble.estado) {
        if (ble.estado != EstadoBle.LISTO) monitor.reiniciarSesion()
    }

    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Arduino por Bluetooth (BLE)", style = MaterialTheme.typography.titleMedium)
            Text("Estado: ${ble.mensaje}")

            PermisosBluetooth {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (ble.estado != EstadoBle.LISTO) {
                        Button(
                            onClick = { ble.escanear() },
                            enabled = ble.estado in listOf(
                                EstadoBle.INACTIVO, EstadoBle.DESCONECTADO, EstadoBle.ERROR
                            )
                        ) { Text("Buscar dispositivos") }

                        ble.encontrados.forEach { r ->
                            val nombre = r.scanRecord?.deviceName ?: "(sin nombre)"
                            OutlinedButton(onClick = { ble.conectar(r.device) }) {
                                Text("$nombre · ${r.rssi} dBm")
                            }
                        }
                    } else {
                        if (monitor.acceso != EstadoAcceso.CONCEDIDO) {
                            Text("Ingresa la clave de acceso del Arduino (2 dígitos hexadecimales).")
                            OutlinedTextField(
                                value = clave,
                                onValueChange = { v ->
                                    clave = v.filter { it.isDigit() || it.lowercaseChar() in 'a'..'f' }.take(2)
                                },
                                label = { Text("Clave (hex)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    val c = clave.toIntOrNull(16)
                                    if (c != null) monitor.autenticar(c)
                                    clave = ""            // la clave no se conserva
                                },
                                enabled = clave.length == 2,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Autenticar") }
                        } else {
                            Text("Acceso concedido. Recibiendo datos del DHT11.")
                        }

                        Text(monitor.mensaje, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Estabilidad: ${monitor.recibidas} recibidas · ${monitor.validas} válidas · " +
                                "${monitor.descartadas} descartadas · ${monitor.perdidas} perdidas",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row2(
                            onReiniciar = { monitor.reiniciarContadores() },
                            onDesconectar = { ble.desconectar() }
                        )

                        TextButton(onClick = { verPanel = !verPanel }) {
                            Text(if (verPanel) "Ocultar panel de tramas" else "Panel de tramas (avanzado)")
                        }
                        if (verPanel) PanelProtocolo(ble)
                    }
                }
            }
        }
    }
}

@Composable
private fun Row2(onReiniciar: () -> Unit, onDesconectar: () -> Unit) {
    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onReiniciar) { Text("Reiniciar contadores") }
        OutlinedButton(onClick = onDesconectar) { Text("Desconectar") }
    }
}
