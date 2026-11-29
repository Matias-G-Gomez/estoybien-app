package com.uade.estoybien.presentation.historial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.IntentoAviso
import com.uade.estoybien.domain.model.OrigenAlerta
import com.uade.estoybien.domain.model.TipoAviso
import com.uade.estoybien.presentation.componentes.Cargando
import com.uade.estoybien.presentation.componentes.EstadoVacio
import com.uade.estoybien.presentation.componentes.formatear
import com.uade.estoybien.presentation.componentes.texto
import com.uade.estoybien.presentation.theme.Medidas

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
