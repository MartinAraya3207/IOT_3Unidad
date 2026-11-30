package com.example.cajanegra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier

/*
  MainActivity.kt  --  ARCHIVO YA RESUELTO (reemplaza al MainActivity.kt que crea Android Studio)

  Muestra la pantalla de permisos y, una vez concedidos, la pantalla BLE.
*/
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { margenes ->
                    Box(Modifier.padding(margenes)) {
                        PermisosBluetooth { PantallaBle() }
                    }
                }
            }
        }
    }
}
