package com.uade.estoybien.presentation.alerta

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.uade.estoybien.domain.model.AvisoContacto
import com.uade.estoybien.domain.model.EstadoAlerta
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.ModoAlerta
import com.uade.estoybien.domain.model.ProgresoAlerta
import com.uade.estoybien.domain.model.RespuestaAlerta
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.usecase.ConstruirMensajeSms
import com.uade.estoybien.presentation.componentes.texto
import com.uade.estoybien.presentation.theme.EstoyBienTheme
import com.uade.estoybien.presentation.theme.FondoAlerta
import com.uade.estoybien.presentation.theme.Medidas

private val TextoClaro = Color.White
private val TextoSecundario = Color(0xFFE0E0E0)

// P-55 (pantalla 09 del diseño): alturas de los botones de "¿Estás bien?".
/** El botón principal es el más grande de la app: es el que la persona más probablemente toque. */
private val AltoBotonEstoyBien = 120.dp
private val AltoBotonNecesitoAyuda = 72.dp

/**
 * "¿Estás bien?" (RF03, P-55): una sola pregunta, la cuenta regresiva en números grandes y
 * dos acciones de distinto peso.
 *
 * - Fondo `errorContainer`: transmite urgencia sin la oscuridad de las demás pantallas de la alerta.
 * - "Estoy bien" (120 dp, relleno) es la acción más probable y la más fácil de tocar (ley de Fitts):
 *   la mayoría de las detecciones son falsas alarmas.
 * - "Necesito ayuda" (72 dp, con borde) es secundaria para no tocarla por error.
 */
@Composable
fun EstasBienScreen(
    segundosRestantes: Int,
    segundosTotales: Int,
    esPrueba: Boolean,
    onEstoyBien: () -> Unit,
    onNecesitoAyuda: () -> Unit,
) {
    val colores = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colores.errorContainer)
            .safeDrawingPadding()
            .padding(Medidas.Margen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (esPrueba) {
                Text(
                    "Modo prueba: no se avisa a nadie",
                    color = colores.onErrorContainer,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                "¿Estás bien?",
                color = colores.onErrorContainer,
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                "Detectamos una posible caída.",
                color = colores.onErrorContainer,
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        CuentaRegresiva(segundosRestantes = segundosRestantes, segundosTotales = segundosTotales)

        Text(
            "Si no respondés, avisamos a tus contactos.",
            color = colores.onErrorContainer,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(
                onClick = onEstoyBien,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = AltoBotonEstoyBien)
                    .semantics { contentDescription = "Estoy bien. Cancela la alerta." },
            ) { Text("Estoy bien", style = MaterialTheme.typography.headlineMedium) }

            OutlinedButton(
                onClick = onNecesitoAyuda,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = AltoBotonNecesitoAyuda)
                    .semantics { contentDescription = "Necesito ayuda. Avisa a tus contactos ahora." },
                border = BorderStroke(2.dp, colores.error),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colores.error),
            ) { Text("Necesito ayuda", style = MaterialTheme.typography.titleLarge) }
        }
    }
}

/** Anillo que se vacía con el número de segundos en el centro. TalkBack lee el tiempo que queda. */
@Composable
private fun CuentaRegresiva(segundosRestantes: Int, segundosTotales: Int) {
    val colores = MaterialTheme.colorScheme
    Box(contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { if (segundosTotales > 0) segundosRestantes / segundosTotales.toFloat() else 0f },
            modifier = Modifier.size(220.dp),
            color = colores.error,
            trackColor = colores.error.copy(alpha = 0.2f),
            strokeWidth = 14.dp,
        )
        Text(
            text = segundosRestantes.toString(),
            color = colores.onErrorContainer,
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.semantics {
                contentDescription = "Quedan $segundosRestantes segundos"
                liveRegion = LiveRegionMode.Polite
            },
        )
    }
}

/** Llamando en cascada / enviando SMS: muestra qué está pasando con cada contacto. */
@Composable
fun AvisandoScreen(
    respuesta: RespuestaAlerta,
    progreso: ProgresoAlerta?,
    onCancelar: () -> Unit,
) {
    PantallaOscura {
        val titulo = when {
            progreso == null -> "Preparando el aviso…"
            progreso.modo == ModoAlerta.LLAMADA && progreso.llamadaActual != null -> {
                val indice = progreso.llamadaActual
                "Llamando a ${progreso.llamadas[indice].contacto.nombre}… ${indice + 1} de ${progreso.llamadas.size}"
            }
            progreso.modo == ModoAlerta.LLAMADA -> "Terminando de avisar…"
            else -> "Avisando a tus contactos por SMS…"
        }
        Text(
            titulo,
            color = TextoClaro,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (progreso != null) {
            Text(
                when {
                    progreso.buscandoUbicacion -> "Buscando tu ubicación…"
                    progreso.ubicacion != null -> "Ubicación incluida en el SMS."
                    else -> "Sin GPS: el SMS dice \"${ConstruirMensajeSms.UBICACION_NO_DISPONIBLE}\"."
                },
                color = TextoSecundario,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (progreso.llamadas.isNotEmpty()) {
                Seccion("Llamadas")
                progreso.llamadas.forEachIndexed { i, aviso -> FilaAviso(aviso, enCurso = i == progreso.llamadaActual) }
            }
            Seccion("SMS")
            progreso.sms.forEach { FilaAviso(it, enCurso = false) }
        }
        Spacer(Modifier.height(16.dp))
        if (respuesta == RespuestaAlerta.ME_CAI) {
            OutlinedButton(
                onClick = onCancelar,
                modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonAlerta),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            ) { Text("Ya estoy bien, cancelar", style = MaterialTheme.typography.titleLarge) }
        }
    }
}

/** Resumen final: falsa alarma, SMS enviados, alguien atendió o nadie atendió. */
@Composable
fun AlertaFinalizadaScreen(estado: EstadoAlerta.Finalizada, onVolver: () -> Unit) {
    val progreso = estado.progreso
    PantallaOscura {
        val (titulo, detalle) = when {
            estado.caida.esPrueba -> "Prueba terminada" to when (estado.respuesta) {
                RespuestaAlerta.ESTOY_BIEN -> "En una caída real, \"Estoy bien\" cancela todo."
                RespuestaAlerta.ME_CAI -> "En una caída real llamaríamos a tus contactos en orden."
                RespuestaAlerta.SIN_RESPUESTA -> "En una caída real enviaríamos un SMS a todos tus contactos."
            }
            else -> when (estado.resultado) {
                ResultadoEvento.FALSA_ALARMA -> "Qué bueno que estés bien" to "No avisamos a nadie. Quedó en el historial."
                ResultadoEvento.SMS_ENVIADO -> "Alerta enviada" to "Enviamos el SMS a ${progreso?.smsEnviados ?: 0} contactos."
                ResultadoEvento.LLAMADA_ATENDIDA ->
                    "${progreso?.contactoQueAtendio?.nombre ?: "Tu contacto"} atendió" to "Además, todos recibieron el SMS."
                ResultadoEvento.NADIE_ATENDIO -> "Nadie atendió" to "El SMS con tu ubicación ya fue enviado."
                ResultadoEvento.AVISO_FALLIDO -> "No pudimos avisar" to "No hay señal. Si podés, pedí ayuda de otra forma."
                ResultadoEvento.CANCELADA -> "Alerta cancelada" to "Dejamos de llamar."
                ResultadoEvento.PENDIENTE, null -> "Alerta registrada" to ""
            }
        }
        Text(titulo, color = TextoClaro, style = MaterialTheme.typography.headlineLarge)
        if (detalle.isNotBlank()) Text(detalle, color = TextoSecundario, style = MaterialTheme.typography.bodyLarge)

        if (progreso != null) {
            progreso.ubicacion?.let {
                Text("Ubicación enviada: ${it.linkMapa}", color = TextoSecundario, style = MaterialTheme.typography.bodyMedium)
            }
            progreso.smsFallidos.forEach {
                Text("No pudimos avisar a ${it.contacto.nombre}: revisá su número.", color = Color(0xFFFFB4AB))
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onVolver,
            modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonAlerta),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF004F4F)),
        ) { Text("Volver al inicio", style = MaterialTheme.typography.titleLarge) }
    }
}

@Composable
private fun PantallaOscura(contenido: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoAlerta)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(Medidas.Margen),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { contenido() }
}

@Composable
private fun Seccion(titulo: String) {
    Text(
        titulo,
        color = TextoClaro,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 12.dp).semantics { heading() },
    )
}

@Composable
private fun FilaAviso(aviso: AvisoContacto, enCurso: Boolean) {
    val estadoTexto = when {
        enCurso -> "Llamando…"
        aviso.estado == EstadoAviso.PENDIENTE && aviso.reintentos > 0 -> "Sin señal, reintentando (${aviso.reintentos})"
        else -> aviso.estado.texto()
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(aviso.contacto.nombre, color = TextoClaro, style = MaterialTheme.typography.bodyLarge)
        Text(
            estadoTexto,
            color = if (aviso.estado == EstadoAviso.FALLIDO) Color(0xFFFFB4AB) else TextoSecundario,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (enCurso) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EstasBienPreview() {
    EstoyBienTheme {
        EstasBienScreen(segundosRestantes = 14, segundosTotales = 20, esPrueba = false, onEstoyBien = {}, onNecesitoAyuda = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun EstasBienModoPruebaPreview() {
    EstoyBienTheme {
        EstasBienScreen(segundosRestantes = 20, segundosTotales = 20, esPrueba = true, onEstoyBien = {}, onNecesitoAyuda = {})
    }
}
