package com.uade.estoybien.presentation.historial

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.IntentoAviso
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.model.TipoAviso
import com.uade.estoybien.presentation.componentes.Cargando
import com.uade.estoybien.presentation.componentes.EstadoVacio
import com.uade.estoybien.presentation.componentes.formatear
import com.uade.estoybien.presentation.componentes.texto
import com.uade.estoybien.presentation.theme.Medidas
import com.uade.estoybien.presentation.theme.RojoAlerta
import com.uade.estoybien.presentation.theme.VerdeOk

/**
 * P-58: Historial de eventos (RF04).
 * Lista de caídas y falsas alarmas con resumen, estado de aviso y acceso al detalle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialScreen(
    onVerEvento: (Long) -> Unit,
    viewModel: HistorialViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Historial de alertas") },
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
                        ResumenHistorialCard(
                            total = actual.totalEventos,
                            falsasAlarmas = actual.falsasAlarmas,
                            alertasReales = actual.alertasReales,
                        )
                    }
                    items(actual.eventos, key = { it.id }) { evento ->
                        TarjetaEvento(evento = evento, onClick = { onVerEvento(evento.id) })
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ResumenHistorialCard(
    total: Int,
    falsasAlarmas: Int,
    alertasReales: Int,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Resumen",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Total registrados: $total", style = MaterialTheme.typography.bodyMedium)
                Text("Alertas: $alertasReales", style = MaterialTheme.typography.bodyMedium, color = RojoAlerta)
                Text("Falsas alarmas: $falsasAlarmas", style = MaterialTheme.typography.bodyMedium, color = VerdeOk)
            }
        }
    }
}

@Composable
private fun TarjetaEvento(
    evento: EventoCaida,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Evento del ${evento.fechaHora.formatear()}, resultado: ${evento.resultado.texto()}" },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    evento.fechaHora.formatear(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                ChipResultado(evento.resultado)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Actividad: ${evento.actividadDetectada.texto()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (evento.ubicacion != null) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Ubicación disponible",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (evento.intentos.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "${evento.intentos.size} intentos de aviso",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChipResultado(resultado: ResultadoEvento) {
    val (colorFondo, colorTexto, icono) = when (resultado) {
        ResultadoEvento.FALSA_ALARMA, ResultadoEvento.CANCELADA ->
            Triple(VerdeOk.copy(alpha = 0.15f), VerdeOk, Icons.Default.CheckCircle)
        ResultadoEvento.LLAMADA_ATENDIDA, ResultadoEvento.SMS_ENVIADO ->
            Triple(Color(0xFF006A6A).copy(alpha = 0.15f), Color(0xFF006A6A), Icons.Default.Phone)
        ResultadoEvento.NADIE_ATENDIO, ResultadoEvento.EMERGENCIAS, ResultadoEvento.AVISO_FALLIDO ->
            Triple(RojoAlerta.copy(alpha = 0.15f), RojoAlerta, Icons.Default.Warning)
        ResultadoEvento.PENDIENTE ->
            Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Default.Info)
    }

    SuggestionChip(
        onClick = {},
        label = { Text(resultado.texto(), color = colorTexto, fontWeight = FontWeight.Medium) },
        icon = { Icon(icono, contentDescription = null, tint = colorTexto, modifier = Modifier.size(16.dp)) },
        colors = androidx.compose.material3.SuggestionChipDefaults.suggestionChipColors(containerColor = colorFondo),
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
                    IconButton(onClick = onVolver) {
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Resultado", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    ChipResultado(evento.resultado)
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                                Text("Fecha y hora: ${evento.fechaHora.formatear()}", style = MaterialTheme.typography.bodyLarge)
                                Spacer(Modifier.height(6.dp))
                                Text("Actividad detectada: ${evento.actividadDetectada.texto()}", style = MaterialTheme.typography.bodyLarge)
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
                    text = "${intento.tipo.name}: ${intento.nombreContacto}",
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
                        com.uade.estoybien.domain.model.EstadoAviso.ATENDIDA, com.uade.estoybien.domain.model.EstadoAviso.ENVIADO -> VerdeOk.copy(alpha = 0.2f)
                        com.uade.estoybien.domain.model.EstadoAviso.FALLIDO, com.uade.estoybien.domain.model.EstadoAviso.NO_ATENDIDA -> RojoAlerta.copy(alpha = 0.15f)
                        com.uade.estoybien.domain.model.EstadoAviso.PENDIENTE -> MaterialTheme.colorScheme.surfaceVariant
                    },
                ),
            )
        }
    }
}
