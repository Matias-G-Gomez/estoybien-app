package com.uade.estoybien.presentation.historial

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.IntentoAviso
import com.uade.estoybien.domain.model.OrigenAlerta
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.model.TipoAviso
import com.uade.estoybien.presentation.componentes.Cargando
import com.uade.estoybien.presentation.componentes.EstadoVacio
import com.uade.estoybien.presentation.componentes.formatear
import com.uade.estoybien.presentation.componentes.texto
import com.uade.estoybien.presentation.componentes.textoOrigen
import com.uade.estoybien.presentation.componentes.textoResultado
import com.uade.estoybien.presentation.theme.Medidas
import java.time.LocalDate

/**
 * P-58: Historial de eventos (RF04), "Avisos anteriores" en el diseño (pantalla 14).
 * Lista de caídas y falsas alarmas con resumen, estado de aviso y acceso al detalle.
 * Se abre desde Inicio con "Ver avisos anteriores" (P-51).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialScreen(
    onVolver: () -> Unit,
    onVerEvento: (Long) -> Unit,
    viewModel: HistorialViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Avisos anteriores") },
                navigationIcon = {
                    IconButton(onClick = onVolver, modifier = Modifier.size(Medidas.BotonGrande)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
    ) { padding ->
        when (val actual = estado) {
            HistorialUiState.Cargando -> Cargando("Cargando historial…", Modifier.padding(padding))
            HistorialUiState.Vacio -> EstadoVacio(
                mensaje = "Sin eventos registrados todavía.\nLas caídas y falsas alarmas aparecerán aquí.",
                modifier = Modifier.padding(padding),
            )
            is HistorialUiState.Contenido -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = Medidas.Margen),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        ResumenHistorial(
                            total = actual.totalEventos,
                            falsasAlarmas = actual.falsasAlarmas,
                            alertasReales = actual.alertasReales,
                        )
                    }
                    val hoy = LocalDate.now()
                    actual.eventos.agruparPorDia().forEach { (dia, eventosDelDia) ->
                        item(key = "dia-$dia") { TituloDia(tituloDia(dia, hoy)) }
                        items(eventosDelDia, key = { it.id }) { evento ->
                            TarjetaEvento(evento = evento, onClick = { onVerEvento(evento.id) })
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

/**
 * Resumen como en el diseño: "1 aviso enviado · 3 falsas alarmas evitadas".
 * Es una sola frase (no tres columnas) para que entre en cualquier pantalla con texto de 18 sp.
 */
@Composable
private fun ResumenHistorial(
    total: Int,
    falsasAlarmas: Int,
    alertasReales: Int,
) {
    Text(
        text = "${plural(alertasReales, "aviso enviado", "avisos enviados")} · " +
            plural(falsasAlarmas, "falsa alarma evitada", "falsas alarmas evitadas"),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(vertical = 8.dp)
            .semantics { contentDescription = "$total eventos registrados, $alertasReales avisos y $falsasAlarmas falsas alarmas" },
    )
}

private fun plural(cantidad: Int, singular: String, plural: String): String =
    if (cantidad == 1) "1 $singular" else "$cantidad $plural"

/** Encabezado de cada día: "Hoy", "Ayer", "Sábado 28 de noviembre". */
@Composable
private fun TituloDia(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(top = 12.dp)
            .semantics { heading() },
    )
}

/**
 * Un aviso del historial. El resultado va como título (puede ocupar dos renglones sin
 * empujar nada), la hora a la derecha y el resto en una sola línea de detalle.
 * El círculo de color repite el resultado con un ícono, no solo con color.
 */
@Composable
private fun TarjetaEvento(
    evento: EventoCaida,
    onClick: () -> Unit,
) {
    val colores = MaterialTheme.colorScheme
    val estilo = estiloResultado(evento)
    val hora = evento.fechaHora.hora()

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = colores.surface),
        border = BorderStroke(1.dp, colores.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "${evento.textoResultado()}, a las $hora. " +
                    "${evento.detalleCorto(evento.textoOrigen())}. Tocá para ver el detalle."
            },
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(estilo.fondo),
            ) {
                Icon(estilo.icono, contentDescription = null, tint = estilo.texto, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        evento.textoResultado(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (estilo.atencion) colores.error else colores.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        hora,
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    evento.detalleCorto(evento.textoOrigen()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.onSurfaceVariant,
                )
            }
        }
    }
}

/** Colores e ícono de cada resultado; [atencion] marca lo que puede haber necesitado ayuda. */
private data class EstiloResultado(
    val fondo: Color,
    val texto: Color,
    val icono: ImageVector,
    val atencion: Boolean = false,
)

/**
 * Usa colores del tema (funcionan en modo claro y oscuro, P-50):
 * verde para lo que terminó bien, ámbar para una llamada atendida sin confirmar y rojo solo
 * para lo que puede necesitar atención.
 * Las pruebas (P-20) van en gris: no avisaron a nadie.
 */
@Composable
private fun estiloResultado(evento: EventoCaida): EstiloResultado {
    val colores = MaterialTheme.colorScheme
    if (evento.esPrueba) return EstiloResultado(colores.surfaceVariant, colores.onSurfaceVariant, Icons.Default.Info)
    return when (evento.resultado) {
        ResultadoEvento.FALSA_ALARMA, ResultadoEvento.CANCELADA ->
            EstiloResultado(colores.secondaryContainer, colores.onSecondaryContainer, Icons.Default.CheckCircle)
        ResultadoEvento.LLAMADA_ATENDIDA, ResultadoEvento.SMS_ENVIADO ->
            EstiloResultado(colores.primaryContainer, colores.onPrimaryContainer, Icons.Default.Phone)
        // Ámbar: atendió alguien (o el contestador), pero nadie confirmó llamando.
        ResultadoEvento.ATENDIO_SIN_CONFIRMAR ->
            EstiloResultado(colores.tertiaryContainer, colores.onTertiaryContainer, Icons.Default.Phone)
        ResultadoEvento.NADIE_ATENDIO, ResultadoEvento.EMERGENCIAS, ResultadoEvento.AVISO_FALLIDO ->
            EstiloResultado(colores.errorContainer, colores.onErrorContainer, Icons.Default.Warning, atencion = true)
        ResultadoEvento.PENDIENTE ->
            EstiloResultado(colores.surfaceVariant, colores.onSurfaceVariant, Icons.Default.Info)
    }
}

/** Chip con el resultado, en el detalle de la alerta. */
@Composable
private fun ChipResultado(evento: EventoCaida) {
    val estilo = estiloResultado(evento)
    SuggestionChip(
        onClick = {},
        label = { Text(evento.textoResultado(), color = estilo.texto, fontWeight = FontWeight.Medium) },
        icon = { Icon(estilo.icono, contentDescription = null, tint = estilo.texto, modifier = Modifier.size(16.dp)) },
        colors = SuggestionChipDefaults.suggestionChipColors(containerColor = estilo.fondo),
    )
}

/**
 * Pantalla de detalle para un evento puntual en el historial.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleEventoScreen(
    onVolver: () -> Unit,
    viewModel: DetalleEventoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle de la alerta") },
                navigationIcon = {
                    IconButton(onClick = onVolver, modifier = Modifier.size(Medidas.BotonGrande)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
    ) { padding ->
        when (val actual = estado) {
            DetalleEventoUiState.Cargando -> Cargando("Cargando detalle…", Modifier.padding(padding))
            DetalleEventoUiState.NoEncontrado -> EstadoVacio(
                mensaje = "No se encontró el evento solicitado.",
                modifier = Modifier.padding(padding),
                accion = "Volver",
                onAccion = onVolver,
            )
            is DetalleEventoUiState.Contenido -> {
                val evento = actual.evento
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = Medidas.Margen),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Resultado", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                ChipResultado(evento)
                                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                                Text("Fecha y hora: ${evento.fechaHora.formatear()}", style = MaterialTheme.typography.bodyLarge)
                                Spacer(Modifier.height(6.dp))
                                val origen = if (evento.origen == OrigenAlerta.MANUAL) {
                                    "Origen: pediste ayuda con el botón"
                                } else {
                                    "Actividad detectada: ${evento.actividadDetectada.texto()}"
                                }
                                Text(origen, style = MaterialTheme.typography.bodyLarge)
                                if (evento.magnitudImpactoG > 0) {
                                    Spacer(Modifier.height(6.dp))
                                    Text("Impacto estimado: ${"%.1f".format(evento.magnitudImpactoG)} G", style = MaterialTheme.typography.bodyLarge)
                                }
                                if (evento.ubicacion != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "Ubicación: Lat ${evento.ubicacion.latitud}, Lon ${evento.ubicacion.longitud} (precisión: ±${evento.ubicacion.precisionMetros?.toInt() ?: "?"} m)",
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "Intentos de aviso y avisos enviados",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    if (evento.intentos.isEmpty()) {
                        item {
                            Text(
                                "No se realizaron intentos de aviso a contactos (ej. falsa alarma descartada a tiempo).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(evento.intentos, key = { it.id }) { intento ->
                            FilaIntento(intento)
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun FilaIntento(intento: IntentoAviso) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${intento.tipo.texto()}: ${intento.nombreContacto}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = intento.telefonoContacto,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = intento.fechaHora.formatear(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AssistChip(
                onClick = {},
                label = { Text(intento.estado.texto()) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = when (intento.estado) {
                        EstadoAviso.ATENDIDA, EstadoAviso.ENVIADO -> MaterialTheme.colorScheme.primaryContainer
                        EstadoAviso.FALLIDO, EstadoAviso.NO_ATENDIDA -> MaterialTheme.colorScheme.errorContainer
                        EstadoAviso.PENDIENTE -> MaterialTheme.colorScheme.surfaceVariant
                    },
                ),
            )
        }
    }
}

/** Nombre legible del tipo de aviso para el detalle. */
private fun TipoAviso.texto(): String = when (this) {
    TipoAviso.SMS -> "SMS"
    TipoAviso.LLAMADA -> "Llamada"
    TipoAviso.EMERGENCIA -> "Emergencias"
}
