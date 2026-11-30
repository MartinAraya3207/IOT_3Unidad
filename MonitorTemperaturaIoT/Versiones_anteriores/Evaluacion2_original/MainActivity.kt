
package com.example.monitortemperaturaiot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MonitorTemperaturaApp()
                }
            }
        }
    }
}

private data class Lectura(
    val id: String,
    val temperatura: Double,
    val fecha: String,
    val usuario: String,
    val origen: String
)

@Composable
private fun MonitorTemperaturaApp() {
    val auth = remember { FirebaseAuth.getInstance() }
    var usuario by remember { mutableStateOf(auth.currentUser) }
    var error by remember { mutableStateOf("") }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener {
            usuario = it.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    if (usuario == null) {
        PantallaLogin(
            error = error,
            onAccion = { correo, clave, crear ->
                error = ""

                if (correo.isBlank() || clave.length < 6) {
                    error = "Ingresa un correo y una contraseña de al menos 6 caracteres."
                } else {
                    val tarea = if (crear) {
                        auth.createUserWithEmailAndPassword(
                            correo.trim(), clave
                        )
                    } else {
                        auth.signInWithEmailAndPassword(
                            correo.trim(), clave
                        )
                    }

                    tarea.addOnCompleteListener { resultado ->
                        if (!resultado.isSuccessful) {
                            error = resultado.exception?.localizedMessage
                                ?: "No se pudo iniciar sesión. Revisa Firebase."
                        }
                    }
                }
            }
        )
    } else {
        PantallaMonitoreo(
            correo = usuario?.email ?: "Usuario",
            uid = usuario?.uid ?: "",
            onSalir = { auth.signOut() }
        )
    }
}

@Composable
private fun PantallaLogin(
    error: String,
    onAccion: (String, String, Boolean) -> Unit
) {
    var correo by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var crearCuenta by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Monitor de Temperatura IoT",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(Modifier.height(8.dp))
        Text(if (crearCuenta) "Crear cuenta" else "Iniciar sesión")
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = correo,
            onValueChange = { correo = it },
            label = { Text("Correo electrónico") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = clave,
            onValueChange = { clave = it },
            label = { Text("Contraseña (mínimo 6 caracteres)") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = { onAccion(correo, clave, crearCuenta) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (crearCuenta) "Crear cuenta" else "Iniciar sesión")
        }

        TextButton(
            onClick = {
                crearCuenta = !crearCuenta
            }
        ) {
            Text(
                if (crearCuenta) "Ya tengo una cuenta"
                else "Crear cuenta nueva"
            )
        }

        if (error.isNotBlank()) {
            Text(
                error,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "Los usuarios deben estar habilitados en Firebase Authentication.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun PantallaMonitoreo(
    correo: String,
    uid: String,
    onSalir: () -> Unit
) {
    val db = remember { FirebaseFirestore.getInstance() }

    var temperaturaManual by remember { mutableStateOf("24.5") }
    var temperaturaActual by remember { mutableStateOf<Double?>(null) }
    var historial by remember { mutableStateOf<List<Lectura>>(emptyList()) }
    var estado by remember { mutableStateOf("Conectando con Firebase...") }
    var ultimoUsuario by remember { mutableStateOf("Consultando...") }
    var actuadorEncendido by remember { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }

    DisposableEffect(db) {
        val registro = db.collection("temperaturas")
            .orderBy("fecha", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    estado = "Error al consultar Firebase: ${error.localizedMessage}"
                    return@addSnapshotListener
                }

                val documentos = snapshot?.documents.orEmpty()

                historial = documentos.mapNotNull { doc ->
                    val valor = doc.getDouble("temperatura")
                        ?: return@mapNotNull null

                    val fecha = doc.getTimestamp("fecha")?.toDate()
                    val formato = SimpleDateFormat(
                        "dd/MM/yyyy HH:mm:ss",
                        Locale.getDefault()
                    )

                    Lectura(
                        id = doc.id,
                        temperatura = valor,
                        fecha = fecha?.let { formato.format(it) } ?: "Sin fecha",
                        usuario = doc.getString("usuarioEmail") ?: "Desconocido",
                        origen = doc.getString("origen") ?: "Sin especificar"
                    )
                }

                temperaturaActual = historial.firstOrNull()?.temperatura
                ultimoUsuario = historial.firstOrNull()?.usuario
                    ?: "Todavía no hay registros"

                estado = "Sincronizado: ${historial.size} registro(s)"
            }

        onDispose {
            registro.remove()
        }
    }

    fun registrarTemperatura() {
        val valor = temperaturaManual.trim()
            .replace(',', '.')
            .toDoubleOrNull()

        if (valor == null || valor < -50 || valor > 100) {
            estado = "Ingresa un valor válido entre -50 y 100 °C."
            return
        }

        guardando = true
        estado = "Guardando lectura en Firebase..."

        val documento = hashMapOf<String, Any>(
            "temperatura" to valor,
            "fecha" to Timestamp.now(),
            "usuarioUid" to uid,
            "usuarioEmail" to correo,
            "origen" to "Simulación manual",
            "tipoLectura" to "SIMULADA"
        )

        db.collection("temperaturas")
            .add(documento)
            .addOnSuccessListener {
                guardando = false
                estado = "Lectura de prueba guardada correctamente."
            }
            .addOnFailureListener { e ->
                guardando = false
                estado = "No se pudo guardar: ${e.localizedMessage}"
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Monitor Temperatura IoT",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    "Sesión: $correo",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            TextButton(onClick = onSalir) {
                Text("Salir")
            }
        }

        Spacer(Modifier.height(16.dp))

        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(20.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Temperatura actual")
                Text(
                    temperaturaActual?.let { "%.1f °C".format(it) } ?: "-- °C",
                    style = MaterialTheme.typography.displayMedium
                )
                Text("Último usuario: $ultimoUsuario")
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Registrar lectura de prueba",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = temperaturaManual,
                    onValueChange = { temperaturaManual = it },
                    label = { Text("Temperatura en °C") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = { registrarTemperatura() },
                    enabled = !guardando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (guardando) "Guardando..."
                        else "Solicitar / registrar temperatura de prueba"
                    )
                }

                Text(
                    "Esta lectura es simulada. No proviene de un sensor físico.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Control de actuador simulado",
                    style = MaterialTheme.typography.titleMedium
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (actuadorEncendido) "Estado: Encendido"
                        else "Estado: Apagado",
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = actuadorEncendido,
                        onCheckedChange = { nuevoEstado ->
                            actuadorEncendido = nuevoEstado
                            estado = if (nuevoEstado) {
                                "Actuador de demostración encendido."
                            } else {
                                "Actuador de demostración apagado."
                            }
                        }
                    )
                }

                Text(
                    "Este control es visual y local; no activa un dispositivo físico.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Text("Estado: $estado")
        Spacer(Modifier.height(12.dp))

        Text(
            "Historial compartido de Firebase",
            style = MaterialTheme.typography.titleLarge
        )

        if (historial.isEmpty()) {
            Text("No hay lecturas registradas todavía.")
        } else {
            historial.forEach { lectura ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "${"%.1f".format(lectura.temperatura)} °C",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text("Fecha: ${lectura.fecha}")
                        Text("Usuario: ${lectura.usuario}")
                        Text("Origen: ${lectura.origen}")
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Las lecturas se actualizan desde Cloud Firestore cuando hay conexión a Internet.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
