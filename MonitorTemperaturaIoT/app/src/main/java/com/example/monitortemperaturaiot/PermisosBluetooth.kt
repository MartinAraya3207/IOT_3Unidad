package com.example.monitortemperaturaiot

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

/*
  PermisosBluetooth.kt  --  ARCHIVO YA RESUELTO (no hace falta modificarlo)

  Version simple de la pantalla de permisos de la sesion 8: pide los permisos de
  Bluetooth y, solo cuando estan concedidos, muestra el contenido que se le pase.

    Android 12 o superior -> BLUETOOTH_SCAN y BLUETOOTH_CONNECT
    Android 11 o inferior -> ACCESS_FINE_LOCATION (y la ubicacion del celular activada)
*/

private fun permisosNecesarios(): Array<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

@Composable
fun PermisosBluetooth(contenidoConcedido: @Composable () -> Unit) {
    val context = LocalContext.current
    val permisos = remember { permisosNecesarios() }

    fun todosConcedidos(): Boolean = permisos.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    var concedido by remember { mutableStateOf(todosConcedidos()) }
    var rechazado by remember { mutableStateOf(false) }

    val lanzador = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        concedido = resultado.values.all { it }
        rechazado = !concedido
    }

    if (concedido) {
        contenidoConcedido()
    } else {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Esta app necesita permiso de Bluetooth", style = MaterialTheme.typography.titleMedium)
            Text("Sin él no puede buscar ni conectarse a su Arduino.")
            Button(onClick = { lanzador.launch(permisos) }) { Text("Dar permiso") }

            if (rechazado) {
                Text("El permiso fue rechazado. Si no vuelve a aparecer el diálogo, actívelo desde Ajustes.")
                TextButton(onClick = {
                    val intento = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                    context.startActivity(intento)
                }) { Text("Abrir ajustes de la app") }
            }
        }
    }
}
