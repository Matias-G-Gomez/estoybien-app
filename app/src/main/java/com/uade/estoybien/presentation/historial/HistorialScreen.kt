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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.presentation.componentes.Cargando
import com.uade.estoybien.presentation.componentes.EstadoVacio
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
