package com.uade.estoybien.presentation.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.OrigenAlerta
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.presentation.theme.Medidas
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun Cargando(texto: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Text(texto, modifier = Modifier.padding(top = 16.dp), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun EstadoVacio(
    mensaje: String,
    modifier: Modifier = Modifier,
    accion: String? = null,
    onAccion: () -> Unit = {},
) {
    Box(modifier = modifier.fillMaxSize().padding(Medidas.Margen), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(mensaje, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            if (accion != null) {
                Button(
                    onClick = onAccion,
                    modifier = Modifier.padding(top = 24.dp).fillMaxWidth().heightIn(min = Medidas.BotonGrande),
                ) { Text(accion) }
            }
        }
    }
}

private val formatoFechaHora = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

fun Instant.formatear(): String = formatoFechaHora.format(atZone(ZoneId.systemDefault()))

fun ResultadoEvento.texto(): String = when (this) {
    ResultadoEvento.PENDIENTE -> "Pendiente"
    ResultadoEvento.FALSA_ALARMA -> "Falsa alarma"
    ResultadoEvento.SMS_ENVIADO -> "SMS enviado"
    // El contacto devolvió la llamada: la confirmación segura.
    ResultadoEvento.LLAMADA_ATENDIDA -> "Confirmado"
    ResultadoEvento.ATENDIO_SIN_CONFIRMAR -> "Atendió"
    ResultadoEvento.NADIE_ATENDIO -> "Nadie confirmó"
    // La app no llama sola al 911: ofrece el botón. Para la persona, nadie confirmó.
    ResultadoEvento.EMERGENCIAS -> "Nadie confirmó"
    ResultadoEvento.AVISO_FALLIDO -> "No se pudo avisar"
    ResultadoEvento.CANCELADA -> "Cancelada"
}

/** Lo que muestra el chip del historial: una prueba (P-20) no tiene resultado real. */
fun EventoCaida.textoResultado(): String = if (esPrueba) "Prueba" else resultado.texto()

/** Qué disparó la alerta (P-16): la persona con "Pedir ayuda" o el detector. */
fun EventoCaida.textoOrigen(): String = when (origen) {
    OrigenAlerta.MANUAL -> "Pediste ayuda"
    OrigenAlerta.AUTOMATICA -> when (actividadDetectada) {
        Actividad.DESCONOCIDA -> "Caída detectada"
        else -> "Caída detectada (${actividadDetectada.texto().lowercase()})"
    }
}

fun EstadoAviso.texto(): String = when (this) {
    EstadoAviso.PENDIENTE -> "Pendiente"
    EstadoAviso.ENVIADO -> "Enviado"
    EstadoAviso.FALLIDO -> "Falló"
    EstadoAviso.ATENDIDA -> "Atendió"
    EstadoAviso.NO_ATENDIDA -> "No atendió"
}

fun Actividad.texto(): String = when (this) {
    Actividad.QUIETO -> "Quieto"
    Actividad.A_PIE -> "Caminando"
    Actividad.EN_BICICLETA -> "En bicicleta"
    Actividad.EN_VEHICULO -> "En vehículo"
    Actividad.DESCONOCIDA -> "Desconocida"
}
