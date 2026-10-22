package com.uade.estoybien.presentation.inicio

import android.Manifest
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uade.estoybien.data.dispositivo.Permisos
import com.uade.estoybien.presentation.alerta.AlertaActivity
import com.uade.estoybien.presentation.componentes.Cargando
import com.uade.estoybien.presentation.componentes.EstadoVacio
import com.uade.estoybien.presentation.theme.Medidas

/** Diámetro del botón "Pedir ayuda": el elemento más grande de Inicio. */
private val DiametroBotonAyuda = 160.dp

private val permisosCriticos = listOf(
    Manifest.permission.SEND_SMS,
    Manifest.permission.ACTIVITY_RECOGNITION,
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.CALL_PHONE,
    Manifest.permission.POST_NOTIFICATIONS,
)

/**
 * Inicio (P-54, pantallas 07–08 del diseño): saludo, estado del monitoreo siempre visible,
 * botón "Pedir ayuda" (P-16) y a quién se avisa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    onAgregarContacto: () -> Unit,
    onEditarPerfil: () -> Unit,
    onVerPermisos: () -> Unit,
    viewModel: InicioViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmarPausa by rememberSaveable { mutableStateOf(false) }
    var confirmarAyuda by rememberSaveable { mutableStateOf(false) }
    var refresco by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresco++
        onPauseOrDispose { }
    }
    val faltanPermisos = refresco >= 0 && !Permisos.todosConcedidos(context, permisosCriticos)

    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                EventoInicio.AbrirAlerta -> context.startActivity(Intent(context, AlertaActivity::class.java))
                is EventoInicio.Mensaje -> snackbar.showSnackbar(evento.texto)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("EstoyBien") },
                actions = {
                    IconButton(onClick = onEditarPerfil) {
                        Icon(Icons.Filled.AccountCircle, contentDescription = "Editar perfil")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { relleno ->
        when (val actual = estado) {
            InicioUiState.Cargando -> Cargando("Iniciando…", Modifier.padding(relleno))
            is InicioUiState.Contenido -> if (actual.bloqueado) {
                EstadoVacio(
                    mensaje = "Sin contactos el monitoreo está bloqueado: no tendríamos a quién avisar.",
                    accion = "Agregar contacto",
                    onAccion = onAgregarContacto,
                    modifier = Modifier.padding(relleno),
                )
            } else {
                Column(
                    modifier = Modifier
                        .padding(relleno)
                        .verticalScroll(rememberScrollState())
                        .padding(Medidas.Margen),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        if (actual.nombre.isNotBlank()) "${actual.saludo}, ${actual.nombre}" else actual.saludo,
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    if (!actual.sensorDisponible) {
                        Aviso("Este teléfono no tiene acelerómetro: no podemos detectar caídas.")
                    }
                    if (faltanPermisos) {
                        Aviso("Faltan permisos: algunas funciones no van a andar.", "Revisar permisos", onVerPermisos)
                    }
                    actual.contactosConFalla.forEach { nombre ->
                        Aviso("No pudimos avisar a $nombre: revisá su número.")
                    }
                    TarjetaEstado(
                        activo = actual.monitoreoActivo,
                        onCambiar = { activar -> if (activar) viewModel.activar() else confirmarPausa = true },
                    )
                    BotonPedirAyuda(onClick = { confirmarAyuda = true })
                    TarjetaAQuienAvisamos(contactos = actual.contactos.map { it.nombre })
                    OutlinedButton(
                        onClick = viewModel::probarAlerta,
                        modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
                    ) { Text("Probar alerta (no avisa a nadie)") }
                }
            }
        }
    }

    val contenido = estado as? InicioUiState.Contenido
    if (confirmarAyuda && contenido != null) {
        HojaPedirAyuda(
            primerContacto = contenido.primerContacto,
            onConfirmar = {
                confirmarAyuda = false
                viewModel.pedirAyuda()
            },
            onCancelar = { confirmarAyuda = false },
        )
    }

    if (confirmarPausa) {
        AlertDialog(
            onDismissRequest = { confirmarPausa = false },
            title = { Text("¿Pausar el monitoreo?") },
            text = { Text("Mientras esté pausado no vamos a detectar caídas ni avisar a tus contactos.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.desactivar()
                    confirmarPausa = false
                }) { Text("Pausar") }
            },
            dismissButton = { TextButton(onClick = { confirmarPausa = false }) { Text("Seguir activo") } },
        )
    }
}

/**
 * Botón circular grande y rojo, el elemento más visible de Inicio: es la acción más urgente.
 * Siempre pide confirmación antes de avisar ([HojaPedirAyuda]) para evitar toques por error.
 */
@Composable
private fun BotonPedirAyuda(onClick: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Button(
            onClick = onClick,
            modifier = Modifier
                .size(DiametroBotonAyuda)
                .semantics { contentDescription = "Pedir ayuda. Avisa a tus contactos." },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(40.dp))
                Text("Pedir ayuda", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Confirmación de "Pedir ayuda": dice qué va a pasar y a quién se llama primero. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaPedirAyuda(
    primerContacto: String?,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onCancelar) {
        Column(
            modifier = Modifier
                .padding(horizontal = Medidas.Margen)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("¿Pedimos ayuda ahora?", style = MaterialTheme.typography.headlineSmall)
            Text(
                if (primerContacto != null) {
                    "Vamos a mandar un mensaje a tus contactos y llamar a $primerContacto."
                } else {
                    "Vamos a avisar a tus contactos."
                },
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(
                onClick = onConfirmar,
                modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) { Text("Sí, pedir ayuda") }
            OutlinedButton(
                onClick = onCancelar,
                modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
            ) { Text("No, volver") }
        }
    }
}

/**
 * Los contactos en el orden en que se los llama.
 * TODO(P-12): agregar al final "911 si nadie atiende" cuando exista el escalamiento.
 */
@Composable
private fun TarjetaAQuienAvisamos(contactos: List<String>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("A quién avisamos", style = MaterialTheme.typography.titleMedium)
            contactos.forEachIndexed { indice, nombre ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${indice + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                    Text(nombre, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun TarjetaEstado(activo: Boolean, onCambiar: (Boolean) -> Unit) {
    val colores = if (activo) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    }
    Card(modifier = Modifier.fillMaxWidth(), colors = colores) {
        Row(
            modifier = Modifier.padding(20.dp).heightIn(min = 96.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (activo) "Te estamos cuidando" else "Detección pausada",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    if (activo) "Te cuidamos aunque la app esté cerrada." else "No estamos detectando caídas.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Switch(
                checked = activo,
                onCheckedChange = onCambiar,
                modifier = Modifier.semantics {
                    contentDescription = "Monitoreo de caídas"
                    stateDescription = if (activo) "Activo" else "Pausado"
                },
            )
        }
    }
}

@Composable
private fun Aviso(texto: String, accion: String? = null, onAccion: () -> Unit = {}) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                Text(texto, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
                if (accion != null) {
                    Button(onClick = onAccion, modifier = Modifier.padding(top = 8.dp)) { Text(accion) }
                }
            }
        }
    }
}
