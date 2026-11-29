package com.uade.estoybien.presentation.alerta

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.AvisoContacto
import com.uade.estoybien.domain.model.EstadoAlerta
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.NumeroEmergencia
import com.uade.estoybien.domain.model.PosibleCaida
import com.uade.estoybien.domain.model.ProgresoAlerta
import com.uade.estoybien.domain.model.RespuestaAlerta
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.presentation.theme.EstoyBienTheme
import com.uade.estoybien.presentation.theme.Medidas
import java.time.Instant

/**
 * Pantallas finales (P-57): "Ayuda en camino", "Nadie atendió", "No pudimos avisar", falsa alarma,
 * cancelada y prueba. El texto lo decide [desenlaceDe]; acá solo se dibuja.
 *
 * Si la persona puede seguir sin ayuda, la pantalla es roja y ofrece abrir el marcador con el
 * número de emergencias configurado. Android no deja llamar solo: la persona confirma la llamada.
 */
@Composable
fun AlertaFinalizadaScreen(
    estado: EstadoAlerta.Finalizada,
    numeroEmergencia: NumeroEmergencia,
    onLlamarEmergencias: () -> Unit,
    onVolver: () -> Unit,
) {
    val desenlace = desenlaceDe(estado)
    val colores = MaterialTheme.colorScheme
    // Rojo claro solo si la persona puede seguir sin ayuda; si no, el fondo normal de la app,
    // que transmite calma ("Ayuda en camino", "Alerta cancelada", "Prueba terminada").
    val fondo = if (desenlace.ofrecerEmergencias) colores.errorContainer else colores.surface
    val texto = if (desenlace.ofrecerEmergencias) colores.onErrorContainer else colores.onSurface
    val colorTitulo = if (desenlace.ofrecerEmergencias) colores.onErrorContainer else colores.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(fondo)
            .safeDrawingPadding()
            .padding(Medidas.Margen),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                desenlace.titulo,
                color = colorTitulo,
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
            )
            if (desenlace.detalle.isNotBlank()) {
                Text(desenlace.detalle, color = texto, style = MaterialTheme.typography.bodyLarge)
            }
            estado.progreso?.smsFallidos?.forEach {
                Text(
                    "No pudimos enviarle el SMS a ${it.contacto.nombre}. Revisá su número o la señal del celular.",
                    color = colores.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        Column(
            modifier = Modifier.padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (desenlace.ofrecerEmergencias) {
                Button(
                    onClick = onLlamarEmergencias,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Medidas.BotonAlerta)
                        .semantics { contentDescription = "Llamar al ${numeroEmergencia.numero}. Abre el teléfono de emergencia, sin desbloquear." },
                    colors = ButtonDefaults.buttonColors(containerColor = colores.error, contentColor = colores.onError),
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    Text("Llamar al ${numeroEmergencia.etiqueta}", style = MaterialTheme.typography.titleLarge)
                }
            }
            OutlinedButton(
                onClick = onVolver,
                modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
                border = BorderStroke(2.dp, texto),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = texto),
            ) { Text("Volver al inicio", style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NadieAtendioPreview() {
    EstoyBienTheme {
        AlertaFinalizadaScreen(
            estado = EstadoAlerta.Finalizada(
                caida = PosibleCaida(Instant.EPOCH, magnitudImpactoG = 3f, actividad = Actividad.QUIETO),
                respuesta = RespuestaAlerta.SIN_RESPUESTA,
                resultado = ResultadoEvento.NADIE_ATENDIO,
                progreso = ProgresoAlerta(
                    eventoId = 1,
                    sms = listOf(AvisoContacto(juanPreview, EstadoAviso.ENVIADO)),
                    llamadas = listOf(AvisoContacto(juanPreview, EstadoAviso.NO_ATENDIDA)),
                    resultado = ResultadoEvento.NADIE_ATENDIO,
                ),
            ),
            numeroEmergencia = NumeroEmergencia.POLICIA_911,
            onLlamarEmergencias = {},
            onVolver = {},
        )
    }
}
