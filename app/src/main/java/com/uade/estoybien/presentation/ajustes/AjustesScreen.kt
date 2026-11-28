package com.uade.estoybien.presentation.ajustes

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uade.estoybien.domain.model.Ajustes
import com.uade.estoybien.domain.model.NumeroEmergencia
import com.uade.estoybien.domain.model.Sensibilidad
import com.uade.estoybien.presentation.alerta.AlertaActivity
import com.uade.estoybien.presentation.componentes.Cargando
import com.uade.estoybien.presentation.componentes.HojaConfirmacion
import com.uade.estoybien.presentation.theme.EstoyBienTheme
import com.uade.estoybien.presentation.theme.Medidas

/**
 * Configuración (P-59 y P-51, pantalla 12 del diseño). Se abre con ⚙️ desde Inicio.
 * Conecta la pantalla con su ViewModel y atiende los eventos (abrir la alerta de prueba,
 * mostrar mensajes). [AjustesContenido] solo dibuja.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjustesScreen(
    onVolver: () -> Unit,
    onEditarPerfil: () -> Unit,
    onVerPermisos: () -> Unit,
    viewModel: AjustesViewModel = hiltViewModel(),
) {
    // P-60: pausar deja a la persona sin detección; se confirma antes.
    var confirmarPausa by rememberSaveable { mutableStateOf(false) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                EventoAjustes.AbrirAlerta -> context.startActivity(Intent(context, AlertaActivity::class.java))
                is EventoAjustes.Mensaje -> snackbar.showSnackbar(evento.texto)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configuración") },
                navigationIcon = {
                    // P-51: flecha de 56 dp para volver a Inicio.
                    IconButton(onClick = onVolver, modifier = Modifier.size(Medidas.BotonGrande)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { relleno ->
        when (val actual = estado) {
            AjustesUiState.Cargando -> Cargando("Cargando configuración…", Modifier.padding(relleno))
            is AjustesUiState.Contenido -> AjustesContenido(
                estado = actual,
                modifier = Modifier.padding(relleno),
                onElegirSensibilidad = viewModel::elegirSensibilidad,
                onElegirSegundos = viewModel::elegirSegundos,
                onElegirNumeroEmergencia = viewModel::elegirNumeroEmergencia,
                onCambiarDeteccion = { activar ->
                    if (activar) {
                        viewModel.cambiarDeteccion(true)
                    } else {
                        confirmarPausa = true
                    }
                },
                onCambiarFlash = viewModel::cambiarFlash,
                onProbarAlerta = viewModel::probarAlerta,
                onEditarPerfil = onEditarPerfil,
                onVerPermisos = onVerPermisos,
            )
        }
    }

    if (confirmarPausa) {
        HojaConfirmacion(
            titulo = "¿Pausar la detección?",
            mensaje = "Mientras esté pausada no vamos a detectar caídas. Igual vas a poder pedir ayuda desde Inicio.",
            textoConfirmar = "Sí, pausar",
            textoCancelar = "No, seguir cuidándome",
            onConfirmar = {
                confirmarPausa = false
                viewModel.cambiarDeteccion(false)
            },
            onCancelar = { confirmarPausa = false },
            urgente = true,
        )
    }
}

/** Las secciones de Ajustes, en el orden del diseño. Sin lógica: dibuja [estado] y avisa cada acción. */
@Composable
private fun AjustesContenido(
    estado: AjustesUiState.Contenido,
    modifier: Modifier,
    onElegirSensibilidad: (Sensibilidad) -> Unit,
    onElegirSegundos: (Int) -> Unit,
    onElegirNumeroEmergencia: (NumeroEmergencia) -> Unit,
    onCambiarDeteccion: (Boolean) -> Unit,
    onCambiarFlash: (Boolean) -> Unit,
    onProbarAlerta: () -> Unit,
    onEditarPerfil: () -> Unit,
    onVerPermisos: () -> Unit,
) {
    val ajustes = estado.ajustes
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Medidas.Margen),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Seccion(titulo = "Sensibilidad", descripcion = "Normal es la recomendada para la mayoría.") {
            Selector(
                opciones = Sensibilidad.entries,
                seleccionada = ajustes.sensibilidad,
                etiqueta = { it.texto() },
                onElegir = onElegirSensibilidad,
            )
        }

        Seccion(titulo = "Tiempo para responder", descripcion = "Cuánto esperamos antes de avisar.") {
            Selector(
                opciones = Ajustes.OPCIONES_SEGUNDOS,
                seleccionada = ajustes.segundosCuentaRegresiva,
                etiqueta = { "$it s" },
                onElegir = onElegirSegundos,
            )
        }

        Seccion(titulo = "Si nadie atiende, llamar a") {
            Selector(
                opciones = NumeroEmergencia.entries,
                seleccionada = ajustes.numeroEmergencia,
                etiqueta = { it.etiqueta },
                onElegir = onElegirNumeroEmergencia,
            )
        }

        FilaInterruptor(
            titulo = "Detectar caídas",
            descripcion = if (ajustes.monitoreoActivo) "Activado" else "Desactivado",
            activo = ajustes.monitoreoActivo,
            onCambiar = onCambiarDeteccion,
        )

        FilaInterruptor(
            titulo = "Flash en la alerta",
            descripcion = "Ayuda a encontrarte si está oscuro.",
            activo = ajustes.flashActivo,
            onCambiar = onCambiarFlash,
        )

        Seccion(titulo = "Mensaje que reciben", descripcion = "Así llega el SMS a tus contactos.") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = estado.vistaPreviaSms,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        OutlinedButton(
            onClick = onEditarPerfil,
            modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
        ) { Text("Editar mi perfil") }

        OutlinedButton(
            onClick = onVerPermisos,
            modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
        ) { Text("Revisar permisos") }

        Button(
            onClick = onProbarAlerta,
            modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
        ) { Text("Probar alerta") }
    }
}

/** Tarjeta con título, descripción opcional y contenido. Es el bloque que se repite en Ajustes. */
@Composable
private fun Seccion(
    titulo: String,
    descripcion: String? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            if (descripcion != null) {
                Text(descripcion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            contenido()
        }
    }
}

/**
 * Fila con título y switch. Toda la fila se puede tocar (área grande, ley de Fitts) y
 * TalkBack la lee como un interruptor con su estado.
 */
@Composable
private fun FilaInterruptor(
    titulo: String,
    descripcion: String,
    activo: Boolean,
    onCambiar: (Boolean) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .toggleable(value = activo, role = Role.Switch, onValueChange = onCambiar)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                Text(descripcion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            // onCheckedChange = null: el toque lo maneja la fila completa.
            Switch(checked = activo, onCheckedChange = null)
        }
    }
}

/**
 * Opciones donde se elige una sola (ej.: Baja / Normal / Alta). Genérica para reutilizarla.
 *
 * P-62: si las etiquetas no entran en una fila (letra o zoom del sistema al máximo), las palabras
 * se partían ("Baj / a"). En ese caso se muestran una debajo de la otra, como opciones con círculo.
 */
@Composable
private fun <T> Selector(
    opciones: List<T>,
    seleccionada: T,
    etiqueta: (T) -> String,
    onElegir: (T) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val medidor = rememberTextMeasurer()
        // Se mide en negrita, como se ve la opción elegida, para que ninguna etiqueta se parta.
        val estilo = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        val densidad = LocalDensity.current
        val anchoEtiqueta = opciones.maxOf { opcion ->
            with(densidad) { medidor.measure(etiqueta(opcion), estilo).size.width.toDp() }
        }
        val entraEnUnaFila = (anchoEtiqueta + MARGEN_SEGMENTO) * opciones.size <= maxWidth
        if (entraEnUnaFila) {
            SelectorEnFila(opciones, seleccionada, etiqueta, onElegir)
        } else {
            SelectorEnColumna(opciones, seleccionada, etiqueta, onElegir)
        }
    }
}

/** Relleno a los costados de cada segmento (12 dp + 12 dp) más el borde. */
private val MARGEN_SEGMENTO = 26.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> SelectorEnFila(
    opciones: List<T>,
    seleccionada: T,
    etiqueta: (T) -> String,
    onElegir: (T) -> Unit,
) {
    val colores = MaterialTheme.colorScheme
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        opciones.forEachIndexed { indice, opcion ->
            val elegida = opcion == seleccionada
            SegmentedButton(
                selected = elegida,
                onClick = { onElegir(opcion) },
                shape = SegmentedButtonDefaults.itemShape(index = indice, count = opciones.size),
                // La opción elegida va rellena con el color principal y en negrita, y las demás en
                // blanco: con el fondo apenas más oscuro del diseño no se distinguía (prueba en el
                // celular, P-78). Sin tilde, para que las etiquetas sigan entrando en una fila.
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = colores.primary,
                    activeContentColor = colores.onPrimary,
                    activeBorderColor = colores.primary,
                    inactiveContainerColor = colores.surface,
                    inactiveContentColor = colores.onSurface,
                    inactiveBorderColor = colores.outline,
                ),
                icon = {},
            ) {
                Text(
                    etiqueta(opcion),
                    fontWeight = if (elegida) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun <T> SelectorEnColumna(
    opciones: List<T>,
    seleccionada: T,
    etiqueta: (T) -> String,
    onElegir: (T) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().selectableGroup()) {
        opciones.forEach { opcion ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Medidas.BotonGrande)
                    .selectable(
                        selected = opcion == seleccionada,
                        onClick = { onElegir(opcion) },
                        role = Role.RadioButton,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // onClick = null: el toque lo maneja la fila completa.
                RadioButton(selected = opcion == seleccionada, onClick = null)
                Text(
                    etiqueta(opcion),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
    }
}

private fun Sensibilidad.texto(): String = when (this) {
    Sensibilidad.BAJA -> "Baja"
    Sensibilidad.MEDIA -> "Normal"
    Sensibilidad.ALTA -> "Alta"
}

@Preview(showBackground = true)
@Composable
private fun AjustesContenidoPreview() {
    EstoyBienTheme {
        AjustesContenido(
            estado = AjustesUiState.Contenido(
                ajustes = Ajustes(),
                vistaPreviaSms = "Rosa sufrió una posible caída y no responde.\nHora: 10:30 del 20/10/2026",
            ),
            modifier = Modifier,
            onElegirSensibilidad = {},
            onElegirSegundos = {},
            onElegirNumeroEmergencia = {},
            onCambiarDeteccion = {},
            onCambiarFlash = {},
            onProbarAlerta = {},
            onEditarPerfil = {},
            onVerPermisos = {},
        )
    }
}
