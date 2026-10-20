package com.uade.estoybien.presentation.inicio

import android.Manifest
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uade.estoybien.data.dispositivo.Permisos
import com.uade.estoybien.presentation.alerta.AlertaActivity
import com.uade.estoybien.presentation.componentes.Cargando
import com.uade.estoybien.presentation.componentes.EstadoVacio
import com.uade.estoybien.presentation.theme.Medidas

private val permisosCriticos = listOf(
    Manifest.permission.SEND_SMS,
    Manifest.permission.ACTIVITY_RECOGNITION,
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.CALL_PHONE,
    Manifest.permission.POST_NOTIFICATIONS,
)

/** Inicio: estado del monitoreo siempre visible (feedback constante). */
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
                    if (actual.nombre.isNotBlank()) {
                        Text("Hola, ${actual.nombre}", style = MaterialTheme.typography.headlineSmall)
                    }
                    TarjetaEstado(
                        activo = actual.monitoreoActivo,
                        onCambiar = { activar -> if (activar) viewModel.activar() else confirmarPausa = true },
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
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Tus contactos", style = MaterialTheme.typography.titleMedium)
                            actual.contactos.forEachIndexed { indice, contacto ->
                                Text("${indice + 1}. ${contacto.nombre}", style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = viewModel::probarAlerta,
                        modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
                    ) { Text("Probar alerta (no avisa a nadie)") }
                }
            }
        }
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
                    if (activo) "Monitoreo activo" else "Monitoreo pausado",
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
