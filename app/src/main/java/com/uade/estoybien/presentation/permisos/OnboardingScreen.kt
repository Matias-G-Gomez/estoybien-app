package com.uade.estoybien.presentation.permisos

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.uade.estoybien.R
import com.uade.estoybien.data.dispositivo.Permisos
import com.uade.estoybien.presentation.theme.Medidas
import kotlinx.coroutines.launch

/** Ícono de cada paso (pantalla 02 del diseño). */
private val TamanoIcono = 112.dp

/**
 * Un paso del onboarding (P-52). [requeridos] son los que deciden si se muestra "Permiso rechazado":
 * sin "Actividad física" la app igual avisa, así que no frena a la persona.
 */
private data class PasoPermiso(
    val icono: ImageVector,
    val titulo: String,
    val explicacion: String,
    val permisos: List<String>,
    val requeridos: List<String> = emptyList(),
    val consecuencia: String = "",
    val siSeOmite: String? = null,
) {
    val esencial: Boolean get() = requeridos.isNotEmpty()
}

private val pasosPermiso = listOf(
    PasoPermiso(
        icono = Icons.Filled.Person,
        titulo = "Tus contactos",
        explicacion = "Para que elijas de tu agenda a quién avisar. Solo guardamos a quienes elijas.",
        permisos = listOf(Manifest.permission.READ_CONTACTS),
        siSeOmite = "Vas a poder cargar los contactos a mano",
    ),
    PasoPermiso(
        icono = Icons.Filled.Phone,
        titulo = "Teléfono y mensajes",
        explicacion = "Para mandar un mensaje a tus contactos y llamarlos si te caés. No necesitás internet.",
        permisos = listOf(
            Manifest.permission.SEND_SMS,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.ANSWER_PHONE_CALLS,
        ),
        requeridos = listOf(Manifest.permission.SEND_SMS, Manifest.permission.CALL_PHONE),
        consecuencia = "Sin este permiso no podemos avisar a nadie si te caés.",
    ),
    PasoPermiso(
        icono = Icons.Filled.LocationOn,
        titulo = "Tu ubicación (opcional)",
        explicacion = "Para mandarle a tus contactos dónde estás. Solo se usa en una alerta.",
        permisos = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
        siSeOmite = "Avisaremos sin tu ubicación",
    ),
    PasoPermiso(
        icono = Icons.Filled.Notifications,
        titulo = "Avisos y movimiento",
        explicacion = "Para preguntarte si estás bien, aunque el celular esté bloqueado, y no confundir una frenada con una caída.",
        permisos = listOf(Manifest.permission.POST_NOTIFICATIONS, Manifest.permission.ACTIVITY_RECOGNITION),
        requeridos = listOf(Manifest.permission.POST_NOTIFICATIONS),
        consecuencia = "Sin este permiso no vas a ver la alerta con el celular bloqueado ni vas a poder cancelarla.",
    ),
)

/**
 * P-52 (pantallas 01–03 del diseño): Bienvenida, un permiso por pantalla con barra de progreso y
 * "Permiso rechazado" para los esenciales. Siempre se puede seguir: Inicio recuerda lo que falta.
 */
@Composable
fun OnboardingScreen(onTerminar: () -> Unit) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()
    var indice by rememberSaveable { mutableIntStateOf(INDICE_BIENVENIDA) }
    var rechazado by rememberSaveable { mutableStateOf(false) }

    val pedirExclusionBateria = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        onTerminar()
    }

    fun avanzar() {
        rechazado = false
        val siguiente = siguientePasoPendiente(indice, pasosPermiso.size) { candidato ->
            Permisos.todosConcedidos(context, pasosPermiso[candidato].permisos)
        }
        if (siguiente != null) {
            indice = siguiente
        } else if (!pedirNoOptimizarBateria(context) { pedirExclusionBateria.launch(it) }) {
            onTerminar()
        }
    }

    fun resolver(paso: PasoPermiso) {
        if (paso.esencial && !Permisos.todosConcedidos(context, paso.requeridos)) {
            rechazado = true
        } else {
            if (!Permisos.todosConcedidos(context, paso.permisos)) {
                paso.siSeOmite?.let { alcance.launch { snackbar.showSnackbar(it) } }
            }
            avanzar()
        }
    }

    val pedirPermisos = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        pasosPermiso.getOrNull(indice)?.let(::resolver)
    }

    // Vuelve de los ajustes del sistema con el permiso activado: no hace falta tocar nada más.
    LifecycleResumeEffect(rechazado) {
        val paso = pasosPermiso.getOrNull(indice)
        if (rechazado && paso != null && Permisos.todosConcedidos(context, paso.requeridos)) avanzar()
        onPauseOrDispose { }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { relleno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(Medidas.Margen),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val paso = pasosPermiso.getOrNull(indice)
            when {
                paso == null -> Bienvenida(onEmpezar = ::avanzar)
                rechazado -> PermisoRechazado(
                    paso = paso,
                    onAbrirAjustes = { context.startActivity(ajustesDeLaApp(context)) },
                    onVolverAPreguntar = { pedirPermisos.launch(pendientes(context, paso)) },
                    onSeguir = ::avanzar,
                )
                else -> PermisoPaso(
                    paso = paso,
                    numero = indice + 1,
                    onPermitir = { pedirPermisos.launch(pendientes(context, paso)) },
                    onAhoraNo = { resolver(paso) },
                )
            }
        }
    }
}

private fun pendientes(context: Context, paso: PasoPermiso): Array<String> =
    paso.permisos.filterNot { Permisos.concedido(context, it) }.toTypedArray()

/**
 * Los fabricantes cierran apps en segundo plano para ahorrar batería y la detección se corta sin avisar.
 * Devuelve false si no hace falta o no se pudo pedir.
 */
@SuppressLint("BatteryLife")
private fun pedirNoOptimizarBateria(context: Context, lanzar: (Intent) -> Unit): Boolean {
    val energia = context.getSystemService(PowerManager::class.java)
    if (energia.isIgnoringBatteryOptimizations(context.packageName)) return false
    return try {
        lanzar(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}")))
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}

@Composable
private fun ColumnScope.Bienvenida(onEmpezar: () -> Unit) {
    Image(
        painter = painterResource(R.drawable.ic_launcher),
        contentDescription = null,
        modifier = Modifier.size(TamanoIcono).align(Alignment.CenterHorizontally),
    )
    Text(
        "Te cuidamos si te caés",
        style = MaterialTheme.typography.headlineLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().semantics { heading() },
    )
    Text("Si detectamos una caída te preguntamos si estás bien. Si no respondés:", style = MaterialTheme.typography.bodyLarge)
    PasoNumerado(1, "Mandamos un mensaje a tus contactos.")
    PasoNumerado(2, "Los llamamos, uno por uno.")
    PasoNumerado(3, "Si nadie atiende, abrimos el teléfono con el 911.")
    Text("Tus familiares no necesitan instalar nada.", style = MaterialTheme.typography.titleMedium)
    Button(onClick = onEmpezar, modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande)) { Text("Empezar") }
}

@Composable
private fun PasoNumerado(numero: Int, texto: String) {
    val colores = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(40.dp).background(colores.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text("$numero", color = colores.onPrimary, style = MaterialTheme.typography.titleMedium) }
        Text(texto, modifier = Modifier.padding(start = 12.dp).weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ColumnScope.PermisoPaso(paso: PasoPermiso, numero: Int, onPermitir: () -> Unit, onAhoraNo: () -> Unit) {
    BarraProgreso(numero, pasosPermiso.size)
    Text("Paso $numero de ${pasosPermiso.size}", style = MaterialTheme.typography.labelLarge)
    Icon(
        paso.icono,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(TamanoIcono).align(Alignment.CenterHorizontally),
    )
    Text(paso.titulo, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
    Text(paso.explicacion, style = MaterialTheme.typography.bodyLarge)
    Button(onClick = onPermitir, modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande)) { Text("Permitir") }
    OutlinedButton(onClick = onAhoraNo, modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande)) { Text("Ahora no") }
}

@Composable
private fun ColumnScope.PermisoRechazado(paso: PasoPermiso, onAbrirAjustes: () -> Unit, onVolverAPreguntar: () -> Unit, onSeguir: () -> Unit) {
    Icon(
        Icons.Filled.Warning,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(TamanoIcono).align(Alignment.CenterHorizontally),
    )
    Text("Falta este permiso", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
    Text(paso.consecuencia, style = MaterialTheme.typography.bodyLarge)
    Text(
        "Para activarlo: Configuración → Aplicaciones → EstoyBien → Permisos.",
        style = MaterialTheme.typography.bodyLarge,
    )
    Button(onClick = onAbrirAjustes, modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande)) { Text("Abrir Configuración") }
    OutlinedButton(onClick = onVolverAPreguntar, modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande)) { Text("Volver a preguntar") }
    TextButton(onClick = onSeguir, modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande)) { Text("Seguir sin este permiso") }
}

@Composable
private fun BarraProgreso(actual: Int, total: Int) {
    val colores = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "Paso $actual de $total" },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(total) { segmento ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .background(if (segmento < actual) colores.primary else colores.surfaceVariant, CircleShape),
            )
        }
    }
}
