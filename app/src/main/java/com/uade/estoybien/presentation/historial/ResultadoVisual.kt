package com.uade.estoybien.presentation.historial

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.presentation.componentes.texto
import com.uade.estoybien.presentation.componentes.textoResultado

/** Colores e ícono de cada resultado; [atencion] marca lo que puede haber necesitado ayuda. */
internal data class EstiloResultado(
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
internal fun estiloResultado(evento: EventoCaida): EstiloResultado {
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
internal fun ChipResultado(evento: EventoCaida) {
    val estilo = estiloResultado(evento)
    SuggestionChip(
        onClick = {},
        label = { Text(evento.textoResultado(), color = estilo.texto, fontWeight = FontWeight.Medium) },
        icon = { Icon(estilo.icono, contentDescription = null, tint = estilo.texto, modifier = Modifier.size(16.dp)) },
        colors = SuggestionChipDefaults.suggestionChipColors(containerColor = estilo.fondo),
    )
}
