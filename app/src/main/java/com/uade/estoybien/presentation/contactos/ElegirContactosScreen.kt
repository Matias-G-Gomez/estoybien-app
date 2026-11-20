package com.uade.estoybien.presentation.contactos

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uade.estoybien.data.dispositivo.Permisos
import com.uade.estoybien.domain.model.ContactoAgenda
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.presentation.componentes.Cargando
import com.uade.estoybien.presentation.theme.Medidas

/** Fila de 80 dp (pantalla 06 del diseño): se toca con facilidad aunque cueste apuntar. */
private val AltoFila = 80.dp
private val DiametroOrden = 48.dp

/**
 * P-53 (pantallas 04–06 del diseño): la persona toca a quién avisar y ese es el orden de las llamadas.
 * La carga manual siempre queda disponible: sin permiso o con la agenda vacía nadie queda bloqueado.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElegirContactosScreen(
    onboarding: Boolean,
    onVolver: () -> Unit,
    onCargarAMano: () -> Unit,
    onListo: () -> Unit,
    viewModel: ElegirContactosViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var refresco by remember { mutableIntStateOf(0) }
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresco++ }
    LifecycleResumeEffect(Unit) {
        refresco++
        onPauseOrDispose { }
    }
    val conPermiso = refresco >= 0 && Permisos.concedido(context, Manifest.permission.READ_CONTACTS)
    LaunchedEffect(refresco) { viewModel.cargar() }

    LaunchedEffect(mensaje) {
        mensaje?.let {
            snackbar.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }
    val guardado = (estado as? ElegirContactosUiState.Contenido)?.guardado == true
    LaunchedEffect(guardado) { if (guardado) onListo() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Elegí a quién avisar") },
                navigationIcon = {
                    if (!onboarding) {
                        IconButton(onClick = onVolver, modifier = Modifier.size(Medidas.BotonGrande)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { relleno ->
        when (val actual = estado) {
            ElegirContactosUiState.Cargando -> Cargando("Buscando tus contactos…", Modifier.padding(relleno))
            is ElegirContactosUiState.Contenido -> when {
                actual.contactos.isEmpty() && !conPermiso -> SinLista(
                    titulo = "Para elegir de tu agenda necesitamos permiso",
                    detalle = "Solo leemos los contactos que elijas. También podés cargarlos a mano.",
                    accion = "Permitir",
                    onAccion = { pedirPermiso.launch(Manifest.permission.READ_CONTACTS) },
                    onCargarAMano = onCargarAMano,
                    modifier = Modifier.padding(relleno),
                )
                actual.contactos.isEmpty() -> SinLista(
                    titulo = "Tu agenda está vacía",
                    detalle = "Agregá a un familiar o cargalo a mano. Tus familiares no necesitan instalar nada.",
                    accion = "Agregar contacto",
                    onAccion = {
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_INSERT).setType(ContactsContract.Contacts.CONTENT_TYPE),
                            )
                        } catch (e: ActivityNotFoundException) {
                            onCargarAMano()
                        }
                    },
                    onCargarAMano = onCargarAMano,
                    modifier = Modifier.padding(relleno),
                )
                else -> ListaAgenda(
                    estado = actual,
                    onBuscar = viewModel::buscar,
                    onTocar = viewModel::alternar,
                    onCargarAMano = onCargarAMano,
                    onListo = viewModel::guardar,
                    modifier = Modifier.padding(relleno),
                )
            }
        }
    }
}

@Composable
private fun SinLista(
    titulo: String,
    detalle: String,
    accion: String,
    onAccion: () -> Unit,
    onCargarAMano: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(Medidas.Margen),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text(titulo, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(detalle, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Button(onClick = onAccion, modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande)) { Text(accion) }
        OutlinedButton(onClick = onCargarAMano, modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande)) {
            Text("Cargar a mano")
        }
    }
}

@Composable
private fun ListaAgenda(
    estado: ElegirContactosUiState.Contenido,
    onBuscar: (String) -> Unit,
    onTocar: (ContactoAgenda) -> Unit,
    onCargarAMano: () -> Unit,
    onListo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().padding(horizontal = Medidas.Margen)) {
        Text(
            "Hasta ${ContactoEmergencia.MAX_CONTACTOS} personas. Las llamamos en el orden en que las tocás.",
            style = MaterialTheme.typography.bodyLarge,
        )
        OutlinedTextField(
            value = estado.busqueda,
            onValueChange = onBuscar,
            label = { Text("Buscar") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(estado.visibles, key = { it.telefono }) { contacto ->
                FilaContacto(contacto, orden = estado.seleccion.orden(contacto), onTocar = { onTocar(contacto) })
            }
            item {
                OutlinedButton(
                    onClick = onCargarAMano,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).heightIn(min = Medidas.BotonGrande),
                ) { Text("No está en la lista: cargar a mano") }
            }
        }
        val cantidad = estado.seleccion.elegidos.size
        Button(
            onClick = onListo,
            enabled = cantidad > 0,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).heightIn(min = Medidas.BotonGrande),
        ) { Text("Listo ($cantidad)") }
    }
}

@Composable
private fun FilaContacto(contacto: ContactoAgenda, orden: Int?, onTocar: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    val descripcion = contacto.nombre + if (orden != null) ", elegido, se llama en el lugar $orden" else ", sin elegir"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AltoFila)
            .clickable(role = Role.Checkbox, onClick = onTocar)
            .semantics(mergeDescendants = true) { contentDescription = descripcion },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(DiametroOrden)
                .then(
                    if (orden != null) {
                        Modifier.background(colores.primary, CircleShape)
                    } else {
                        Modifier.border(2.dp, colores.outline, CircleShape)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (orden != null) Text("$orden", color = colores.onPrimary, style = MaterialTheme.typography.titleLarge)
        }
        Column(modifier = Modifier.padding(start = 16.dp).weight(1f)) {
            Text(contacto.nombre, style = MaterialTheme.typography.titleMedium)
            Text(contacto.telefono, style = MaterialTheme.typography.bodyMedium, color = colores.onSurfaceVariant)
        }
    }
}
