package com.uade.estoybien.presentation.inicio

import android.Manifest
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uade.estoybien.data.dispositivo.Permisos
import com.uade.estoybien.domain.model.NumeroEmergencia
import com.uade.estoybien.presentation.alerta.AlertaActivity
import com.uade.estoybien.presentation.componentes.Cargando
import com.uade.estoybien.presentation.componentes.HojaConfirmacion
import com.uade.estoybien.presentation.permisos.ajustesParaResolver
import com.uade.estoybien.presentation.permisos.problemaAlerta
import com.uade.estoybien.presentation.theme.Medidas

/** Diámetro del botón "Pedir ayuda": el elemento más grande de Inicio. */
private val DiametroBotonAyuda = 160.dp

/** Aro alrededor del botón (pantalla 07): lo hace todavía más visible. */
private val DiametroAroAyuda = 184.dp

private val permisosCriticos = listOf(
    Manifest.permission.SEND_SMS,
    Manifest.permission.ACTIVITY_RECOGNITION,
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.CALL_PHONE,
)

/**
 * Inicio (P-54 y P-51, pantallas 07–08 del diseño): el centro de la app.
 *
 * No hay barra inferior: desde acá se llega a todo. ⚙️ abre Configuración, "Cambiar" abre
 * Contactos y "Ver avisos anteriores" abre el Historial.
 *
 * La detección se activa desde acá pero se pausa desde Configuración, para que no se apague
 * por un toque accidental en la pantalla principal.
 */
@Composable
fun InicioScreen(
    onAgregarContacto: () -> Unit,
    onCambiarContactos: () -> Unit,
    onAbrirConfiguracion: () -> Unit,
    onVerHistorial: () -> Unit,
    onVerPermisos: () -> Unit,
    viewModel: InicioViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val alertaEnCurso by viewModel.alertaEnCurso.collectAsStateWithLifecycle()
    val volverALaAlerta = { context.startActivity(Intent(context, AlertaActivity::class.java)) }
    val snackbar = remember { SnackbarHostState() }
    var confirmarAyuda by rememberSaveable { mutableStateOf(false) }
    var refresco by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresco++
        onPauseOrDispose { }
    }
    val faltanPermisos = refresco >= 0 && !Permisos.todosConcedidos(context, permisosCriticos)
    val problemaAlerta = if (refresco >= 0) problemaAlerta(context) else null

    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                EventoInicio.AbrirAlerta -> context.startActivity(Intent(context, AlertaActivity::class.java))
                is EventoInicio.Mensaje -> snackbar.showSnackbar(evento.texto)
            }
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { relleno ->
        when (val actual = estado) {
            InicioUiState.Cargando -> Cargando("Iniciando…", Modifier.padding(relleno))
            is InicioUiState.Contenido -> if (actual.bloqueado) {
                // Sin contactos no se puede detectar caídas, pero sí pedir ayuda:
                // la alerta va directo al número de emergencias (P-12).
                Column(
                    modifier = Modifier
                        .padding(relleno)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Medidas.Margen)
                        .padding(bottom = Medidas.Margen),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Encabezado(saludo = actual.saludo, nombre = actual.nombre, onAbrirConfiguracion = onAbrirConfiguracion)
                    if (alertaEnCurso) TarjetaAlertaEnCurso(onVolver = volverALaAlerta)
                    TarjetaSinContactos(onAgregarContacto = onAgregarContacto)
                    BotonPedirAyuda(onClick = { confirmarAyuda = true })
                }
            } else {
                Column(
                    modifier = Modifier
                        .padding(relleno)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Medidas.Margen)
                        .padding(bottom = Medidas.Margen),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Encabezado(saludo = actual.saludo, nombre = actual.nombre, onAbrirConfiguracion = onAbrirConfiguracion)
                    // Va primero: durante una alerta es lo único importante de esta pantalla.
                    if (alertaEnCurso) TarjetaAlertaEnCurso(onVolver = volverALaAlerta)
                    if (!actual.sensorDisponible) {
                        Aviso("Este teléfono no tiene acelerómetro: no podemos detectar caídas.")
                    }
                    // P-61: va antes que los demás avisos porque sin esto la persona no se entera de la alerta.
                    problemaAlerta?.let { problema ->
                        Aviso(problema.texto, problema.accion) {
                            context.startActivity(ajustesParaResolver(context, problema))
                        }
                    }
                    if (faltanPermisos) {
                        Aviso("Faltan permisos: algunas funciones no van a andar.", "Revisar permisos", onVerPermisos)
                    }
                    actual.avisoSmsFallido?.let { aviso ->
                        Aviso(
                            texto = "En la última alerta no le llegó el SMS a ${aviso.contactos.joinToString(", ")}. " +
                                "Revisá su número o la señal del celular.",
                            accion = "Entendido",
                        ) { viewModel.cerrarAvisoSmsFallido(aviso.eventoId) }
                    }
                    if (actual.sinInternet) BannerSinInternet()
                    TarjetaEstado(activo = actual.monitoreoActivo, onActivar = viewModel::activar)
                    BotonPedirAyuda(onClick = { confirmarAyuda = true })
                    AQuienAvisamos(
                        contactos = actual.contactos.map { it.nombre },
                        numeroEmergencia = actual.numeroEmergencia,
                        onCambiar = onCambiarContactos,
                    )
                    FilledTonalButton(
                        onClick = onVerHistorial,
                        modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                        Text("Ver avisos anteriores")
                    }
                }
            }
        }
    }

    val contenido = estado as? InicioUiState.Contenido
    if (confirmarAyuda && contenido != null) {
        HojaPedirAyuda(
            primerContacto = contenido.primerContacto,
            numeroEmergencia = contenido.numeroEmergencia,
            onConfirmar = {
                confirmarAyuda = false
                viewModel.pedirAyuda()
            },
            onCancelar = { confirmarAyuda = false },
        )
    }
}

/**
 * Alerta en curso: lleva de vuelta a la pantalla de la alerta, con "Ya estoy bien" y "Llamar al 911".
 * Aparece si la persona volvió a la app durante una llamada de la cascada.
 */
@Composable
private fun TarjetaAlertaEnCurso(onVolver: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colores.errorContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Estamos pidiendo ayuda",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colores.onErrorContainer,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Assertive
                },
            )
            Text(
                "Si ya estás bien o querés llamar al 911, volvé a la alerta.",
                style = MaterialTheme.typography.bodyLarge,
                color = colores.onErrorContainer,
            )
            Button(
                onClick = onVolver,
                modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
                colors = ButtonDefaults.buttonColors(containerColor = colores.error, contentColor = colores.onError),
            ) { Text("Volver a la alerta", style = MaterialTheme.typography.titleMedium) }
        }
    }
}

/**
 * P-54: tranquiliza en vez de alarmar. Sin internet la app funciona igual: los avisos salen por
 * SMS y llamada. Por eso es neutro (no rojo) y no ofrece ninguna acción.
 */
@Composable
private fun BannerSinInternet() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Text(
            "Sin internet. No pasa nada: los avisos salen por mensaje de texto y llamada.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(16.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/** Inicio sin contactos: explica qué falta y lleva a cargar el primero. */
@Composable
private fun TarjetaSinContactos(onAgregarContacto: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoCircular(Icons.Filled.Warning, fondo = colores.errorContainer, tinte = colores.error)
                Text(
                    "Todavía no tenés contactos",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            Text(
                "Sin contactos no podemos detectar caídas: no tendríamos a quién avisar. " +
                    "Igual podés pedir ayuda: abrimos el teléfono con el número de emergencias.",
                style = MaterialTheme.typography.bodyMedium,
                color = colores.onSurfaceVariant,
            )
            Button(
                onClick = onAgregarContacto,
                modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
            ) { Text("Agregar contacto") }
        }
    }
}

/** "Buen día, Matías" con el acceso a Configuración a la derecha, como en el diseño. */
@Composable
private fun Encabezado(saludo: String, nombre: String, onAbrirConfiguracion: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (nombre.isNotBlank()) "$saludo, $nombre" else saludo,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        IconButton(onClick = onAbrirConfiguracion, modifier = Modifier.size(Medidas.BotonGrande)) {
            Icon(Icons.Filled.Settings, contentDescription = "Configuración")
        }
    }
}

/**
 * Estado de la detección. Activa: "Te estamos cuidando". Pausada: explica qué pasa y ofrece
 * activarla en un toque. Pausarla, en cambio, solo se puede desde Configuración.
 */
@Composable
private fun TarjetaEstado(activo: Boolean, onActivar: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoCircular(
                    icono = if (activo) Icons.Filled.Check else Icons.Filled.Warning,
                    fondo = if (activo) colores.primary else colores.errorContainer,
                    tinte = if (activo) colores.onPrimary else colores.error,
                )
                Text(
                    if (activo) "Te estamos cuidando" else "Detección pausada",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            Text(
                if (activo) {
                    "Si detectamos una caída, primero te preguntamos si estás bien."
                } else {
                    "No estamos detectando caídas. Igual podés pedir ayuda con el botón."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colores.onSurfaceVariant,
            )
            if (!activo) {
                Button(
                    onClick = onActivar,
                    modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
                ) { Text("Activar la detección") }
            }
        }
    }
}

/**
 * Botón circular grande y rojo con un aro: el elemento más visible de Inicio porque es la acción
 * más urgente. Siempre pide confirmación antes de avisar ([HojaPedirAyuda]).
 */
@Composable
private fun BotonPedirAyuda(onClick: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(DiametroAroAyuda)
                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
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
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(36.dp))
                    Text("Pedir ayuda", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Confirmación de "Pedir ayuda": dice qué va a pasar y a quién se llama primero (en negrita). */
@Composable
private fun HojaPedirAyuda(
    primerContacto: String?,
    numeroEmergencia: NumeroEmergencia,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    HojaConfirmacion(
        titulo = "¿Pedimos ayuda ahora?",
        mensaje = buildAnnotatedString {
            if (primerContacto != null) {
                append("Vamos a mandar un mensaje y llamar a ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(primerContacto) }
                append(".")
            } else {
                append("No tenés contactos cargados: vamos a abrir el teléfono con el ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(numeroEmergencia.etiqueta) }
                append(" para que llames.")
            }
        },
        textoConfirmar = "Sí, pedir ayuda",
        textoCancelar = "No, volver",
        onConfirmar = onConfirmar,
        onCancelar = onCancelar,
        urgente = true,
    )
}

/**
 * Los contactos en el orden en que se los llama y, al final, el número de emergencias.
 * Si nadie atiende, la pantalla final ofrece llamarlo (P-57); el paso automático es P-12.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AQuienAvisamos(
    contactos: List<String>,
    numeroEmergencia: NumeroEmergencia,
    onCambiar: () -> Unit,
) {
    val colores = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        // P-62: con la fuente al máximo, título y botón no entran en una línea y "avisamos" se
        // cortaba por la mitad. FlowRow manda "Cambiar" a la línea de abajo cuando no entra.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "A quién avisamos",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .semantics { heading() },
            )
            TextButton(
                onClick = onCambiar,
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .heightIn(min = Medidas.BotonGrande),
            ) { Text("Cambiar") }
        }
        contactos.forEachIndexed { indice, nombre ->
            FilaAviso(
                circulo = { NumeroCircular(indice + 1) },
                texto = buildAnnotatedString { append(nombre) },
            )
            HorizontalDivider(color = colores.outlineVariant)
        }
        FilaAviso(
            circulo = { IconoCircular(Icons.Filled.Call, fondo = colores.errorContainer, tinte = colores.error) },
            texto = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(numeroEmergencia.etiqueta) }
                append(" si nadie atiende")
            },
        )
    }
}

@Composable
private fun FilaAviso(circulo: @Composable () -> Unit, texto: AnnotatedString) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Medidas.BotonGrande)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        circulo()
        Text(texto, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
    }
}

@Composable
private fun NumeroCircular(numero: Int) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "$numero",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun IconoCircular(icono: ImageVector, fondo: Color, tinte: Color) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .background(fondo, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Icon(icono, contentDescription = null, tint = tinte, modifier = Modifier.size(20.dp)) }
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
                    // P-62: a lo ancho y con altura mínima, así se lee y se toca con cualquier letra o zoom.
                    Button(
                        onClick = onAccion,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .fillMaxWidth()
                            .heightIn(min = Medidas.BotonGrande),
                    ) { Text(accion, textAlign = TextAlign.Center) }
                }
            }
        }
    }
}
