package com.uade.estoybien.presentation.contactos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.presentation.componentes.Cargando
import com.uade.estoybien.presentation.componentes.EstadoVacio
import com.uade.estoybien.presentation.theme.Medidas

/** RF01: hasta 3 contactos ordenados por prioridad. El contacto 1 es el primero al que se llama. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactosScreen(
    onboarding: Boolean,
    /** P-51: flecha para volver a Inicio. En el primer uso (onboarding) no se muestra. */
    onVolver: () -> Unit,
    onEditar: (Long?) -> Unit,
    onElegirDeAgenda: () -> Unit,
    onTerminarOnboarding: () -> Unit,
    viewModel: ContactosViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var aBorrar by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(mensaje) {
        mensaje?.let {
            snackbar.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Contactos de emergencia") },
                navigationIcon = {
                    if (!onboarding) {
                        IconButton(onClick = onVolver, modifier = Modifier.size(Medidas.BotonGrande)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    }
                },
                actions = {
                    // En el onboarding ya se viene de elegir: acá se llega para cargar a mano.
                    if (!onboarding) {
                        TextButton(
                            onClick = onElegirDeAgenda,
                            modifier = Modifier.heightIn(min = Medidas.BotonGrande),
                        ) { Text("Agenda") }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            val contenido = estado as? ContactosUiState.Contenido
            if (contenido != null && contenido.puedeAgregar && contenido.contactos.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { onEditar(null) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Agregar") },
                )
            }
        },
    ) { relleno ->
        when (val actual = estado) {
            ContactosUiState.Cargando -> Cargando("Leyendo tus contactos…", Modifier.padding(relleno))
            is ContactosUiState.Contenido -> if (actual.contactos.isEmpty()) {
                EstadoVacio(
                    mensaje = "Todavía no agregaste contactos.\nNecesitás al menos uno para activar el monitoreo.",
                    accion = "Agregar contacto",
                    onAccion = { onEditar(null) },
                    modifier = Modifier.padding(relleno),
                )
            } else {
                ListaContactos(
                    contactos = actual.contactos,
                    onboarding = onboarding,
                    relleno = relleno,
                    onEditar = onEditar,
                    onMover = viewModel::mover,
                    onBorrar = { aBorrar = it },
                    onTerminarOnboarding = onTerminarOnboarding,
                )
            }
        }
    }

    aBorrar?.let { id ->
        val nombre = (estado as? ContactosUiState.Contenido)?.contactos?.firstOrNull { it.id == id }?.nombre.orEmpty()
        AlertDialog(
            onDismissRequest = { aBorrar = null },
            title = { Text("¿Borrar a $nombre?") },
            text = { Text("Dejará de recibir tus alertas.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.eliminar(id)
                    aBorrar = null
                }) { Text("Borrar") }
            },
            dismissButton = { TextButton(onClick = { aBorrar = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun ListaContactos(
    contactos: List<ContactoEmergencia>,
    onboarding: Boolean,
    relleno: PaddingValues,
    onEditar: (Long?) -> Unit,
    onMover: (Long, Int) -> Unit,
    onBorrar: (Long) -> Unit,
    onTerminarOnboarding: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(relleno),
        contentPadding = PaddingValues(Medidas.Margen),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                "Si tocás \"Necesito ayuda\" o no respondés, todos reciben un SMS y llamamos en este orden.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        itemsIndexed(contactos, key = { _, contacto -> contacto.id }) { indice, contacto ->
            Card(modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    overlineContent = { Text("Contacto ${indice + 1}") },
                    headlineContent = { Text(contacto.nombre, style = MaterialTheme.typography.titleMedium) },
                    supportingContent = {
                        Column {
                            Text(contacto.telefono)
                            if (contacto.relacion.isNotBlank()) Text(contacto.relacion)
                        }
                    },
                )
                Row(modifier = Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = { onMover(contacto.id, -1) }, enabled = indice > 0) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Subir prioridad de ${contacto.nombre}")
                    }
                    IconButton(onClick = { onMover(contacto.id, 1) }, enabled = indice < contactos.lastIndex) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Bajar prioridad de ${contacto.nombre}")
                    }
                    IconButton(onClick = { onEditar(contacto.id) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Editar a ${contacto.nombre}")
                    }
                    IconButton(onClick = { onBorrar(contacto.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Borrar a ${contacto.nombre}")
                    }
                }
            }
        }
        if (contactos.size >= ContactoEmergencia.MAX_CONTACTOS) {
            item {
                Text(
                    "Llegaste al máximo de ${ContactoEmergencia.MAX_CONTACTOS} contactos.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (onboarding) {
            item {
                Button(
                    onClick = onTerminarOnboarding,
                    modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
                ) { Text("Terminar configuración") }
            }
        }
    }
}
