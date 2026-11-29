package com.uade.estoybien.presentation.alerta

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.AvisoContacto
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.model.EstadoAlerta
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.NumeroEmergencia
import com.uade.estoybien.domain.model.PasoEscalamiento
import com.uade.estoybien.domain.model.PosibleCaida
import com.uade.estoybien.domain.model.ProgresoAlerta
import com.uade.estoybien.domain.model.RespuestaAlerta
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.usecase.EscalarAlertaUseCase
import com.uade.estoybien.presentation.componentes.HojaConfirmacion
import com.uade.estoybien.presentation.theme.EstoyBienTheme
import com.uade.estoybien.presentation.theme.Medidas
import java.time.Instant
import kotlinx.coroutines.delay

/**
 * "¿Estás bien?" (RF03, P-55): una sola pregunta, la cuenta regresiva en números grandes y
 * dos acciones de distinto peso.
 *
 * - Fondo `errorContainer`: transmite urgencia sin la oscuridad de las demás pantallas de la alerta.
 * - "Estoy bien" (120 dp, relleno) es la acción más probable y la más fácil de tocar (ley de Fitts):
 *   la mayoría de las detecciones son falsas alarmas.
 * - "Necesito ayuda" (72 dp, con borde) es secundaria para no tocarla por error.
 * - P-62: los botones quedan **siempre abajo y a la vista**. Con la letra y el zoom del sistema al
 *   máximo no entraba todo y los botones quedaban fuera de la pantalla; ahora lo que se desplaza es
 *   la parte de arriba, y el anillo se achica para dejar lugar.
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
    ) {
        // Ocupa todo el lugar libre sobre los botones; si no alcanza, se desplaza.
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (esPrueba) {
                        Text(
                            "Modo prueba: no se avisa a nadie",
                            color = colores.onErrorContainer,
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Text(
                        "¿Estás bien?",
                        color = colores.onErrorContainer,
                        style = MaterialTheme.typography.headlineLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        "Detectamos una posible caída.",
                        color = colores.onErrorContainer,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                }

                CuentaRegresiva(segundosRestantes = segundosRestantes, segundosTotales = segundosTotales)

                Text(
                    "Si no respondés, avisamos a tus contactos.",
                    color = colores.onErrorContainer,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Column(
            modifier = Modifier.padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Button(
                onClick = onEstoyBien,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Medidas.BotonPrincipalAlerta)
                    .semantics { contentDescription = "Estoy bien. Cancela la alerta." },
            ) { Text("Estoy bien", style = MaterialTheme.typography.headlineMedium) }

            OutlinedButton(
                onClick = onNecesitoAyuda,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Medidas.BotonSecundarioAlerta)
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
            // Hasta 220 dp; con la pantalla agrandada ocupa como mucho la mitad del ancho.
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .widthIn(max = 220.dp)
                .aspectRatio(1f),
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

/**
 * "Pidiendo ayuda" (P-56, pantalla 11 del diseño): qué está pasando con cada aviso, paso por paso.
 *
 * - Un paso para el SMS y uno por cada llamada, en el orden de la cascada.
 * - La llamada en curso muestra cuántos segundos lleva sonando.
 * - "Ya estoy bien, cancelar" aparece siempre: desde P-11, también se llama cuando no hubo respuesta,
 *   y la persona tiene que poder frenar las llamadas si se recupera.
 */
@Composable
fun AvisandoScreen(
    progreso: ProgresoAlerta?,
    sinSenal: Boolean = false,
    onCancelar: () -> Unit,
    onLlamarEmergencias: () -> Unit = {},
) {
    // P-60: cancelar manda un SMS de falsa alarma y corta las llamadas; se confirma antes.
    var confirmarCancelar by rememberSaveable { mutableStateOf(false) }
    val colores = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colores.errorContainer)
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
                "NO CIERRES ESTA PANTALLA",
                color = colores.onErrorContainer,
                style = MaterialTheme.typography.labelLarge,
                letterSpacing = 1.5.sp,
            )
            Text(
                "Pidiendo ayuda",
                color = colores.onErrorContainer,
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                textoUbicacion(progreso),
                color = colores.onErrorContainer,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                "Si un contacto te llama, la app atiende sola.",
                color = colores.onErrorContainer,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )

            // P-31 (pantalla 11 del diseño): oscuro para que se distinga del fondo de la alerta.
            if (sinSenal) {
                Text(
                    "No hay señal de celular. Reintentamos solos. Si podés, acercate a una ventana.",
                    color = colores.inverseOnSurface,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colores.inverseSurface, MaterialTheme.shapes.medium)
                        .padding(16.dp),
                )
            }

            if (progreso == null) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colores.error)
                }
            } else {
                // Sin contactos se va directo a emergencias: no hay SMS ni llamadas que mostrar.
                if (progreso.sms.isNotEmpty()) PasoSms(progreso)
                progreso.llamadas.forEachIndexed { indice, aviso ->
                    PasoLlamada(
                        aviso = aviso,
                        numero = indice + 1,
                        enCurso = indice == progreso.llamadaActual,
                        vuelta = progreso.vueltaActual,
                    )
                }
                PasoEmergencia(progreso)
                if (progreso.esperandoVuelta) PasoPausa()
            }
        }

        // Siempre a mano mientras se avisa: la persona puede llamar al 911 en cualquier momento,
        // también durante las llamadas a los contactos (al tocarlo, la cascada no llama más).
        // Solo se oculta si el celular no puede llamar.
        val emergencia = progreso?.numeroEmergencia
        if (progreso != null && progreso.emergencia != EstadoAviso.FALLIDO && emergencia != null) {
            Button(
                onClick = onLlamarEmergencias,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .heightIn(min = Medidas.BotonAlerta)
                    .semantics { contentDescription = "Llamar al ${emergencia.numero}. Abre el teléfono de emergencia, sin desbloquear." },
                colors = ButtonDefaults.buttonColors(containerColor = colores.error, contentColor = colores.onError),
            ) {
                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                Text("Llamar al ${emergencia.etiqueta}", style = MaterialTheme.typography.titleLarge)
            }
        }

        Button(
            onClick = { confirmarCancelar = true },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .heightIn(min = Medidas.BotonAlerta),
        ) { Text("Ya estoy bien, cancelar", style = MaterialTheme.typography.titleLarge) }
    }

    if (confirmarCancelar) {
        HojaConfirmacion(
            titulo = "¿Ya estás bien?",
            mensaje = "Vamos a dejar de llamar y a avisarles a quienes ya recibieron un aviso que fue una falsa alarma.",
            textoConfirmar = "Sí, ya estoy bien",
            textoCancelar = "No, seguir pidiendo ayuda",
            onConfirmar = {
                confirmarCancelar = false
                onCancelar()
            },
            onCancelar = { confirmarCancelar = false },
        )
    }
}

private fun textoUbicacion(progreso: ProgresoAlerta?): String = when {
    progreso == null || progreso.buscandoUbicacion -> "Estamos avisando a tus contactos. Buscando tu ubicación…"
    progreso.ubicacion != null -> "Estamos avisando a tus contactos con tu ubicación."
    else -> "Estamos avisando a tus contactos. No pudimos obtener tu ubicación."
}

/** Cómo se dibuja cada paso de la lista. */
private enum class EstadoPaso { PENDIENTE, EN_CURSO, HECHO, FALLIDO }

@Composable
private fun PasoSms(progreso: ProgresoAlerta) {
    val enviados = progreso.smsEnviados
    val total = progreso.sms.size
    val reintentando = progreso.sms.any { it.estado == EstadoAviso.PENDIENTE && it.reintentos > 0 }
    val pendientes = progreso.sms.any { it.estado == EstadoAviso.PENDIENTE }

    val (estado, titulo, detalle) = when {
        reintentando -> Triple(EstadoPaso.EN_CURSO, "Enviando mensaje…", "Sin señal, reintentando")
        pendientes -> Triple(EstadoPaso.EN_CURSO, "Enviando mensaje…", "A $total ${if (total == 1) "contacto" else "contactos"}")
        enviados > 0 -> Triple(
            EstadoPaso.HECHO,
            "Mensaje enviado",
            if (enviados == total) "A $total ${if (total == 1) "contacto" else "contactos"}" else "A $enviados de $total contactos",
        )
        else -> Triple(EstadoPaso.FALLIDO, "No pudimos enviar el mensaje", "Revisá la señal o el número de tus contactos")
    }
    Paso(icono = if (estado == EstadoPaso.HECHO) Icons.Filled.Check else Icons.Filled.Email, titulo, detalle, estado)
}

@Composable
private fun PasoLlamada(aviso: AvisoContacto, numero: Int, enCurso: Boolean, vuelta: Int) {
    val nombre = aviso.contacto.nombre
    if (enCurso) {
        val segundos = segundosDesde(clave = aviso.contacto.id to vuelta)
        val titulo = if (vuelta > 1) "Llamando otra vez a $nombre…" else "Llamando a $nombre…"
        Paso(Icons.Filled.Call, titulo, "Llamada en curso · $segundos s", EstadoPaso.EN_CURSO)
        return
    }
    when (aviso.estado) {
        // Sonó y conectó: lo más probable es una persona. Se confirma solo si el contacto llama,
        // porque también puede ser el contestador (P-13).
        EstadoAviso.ATENDIDA -> Paso(Icons.Filled.Call, "$nombre atendió", "Para confirmar, que te llame: la app atiende sola", EstadoPaso.HECHO)
        // Incluye el contestador de un celular apagado: conecta casi sin sonar.
        EstadoAviso.NO_ATENDIDA -> Paso(Icons.Filled.Call, "$nombre no atendió", "Contacto $numero", EstadoPaso.FALLIDO)
        EstadoAviso.FALLIDO -> Paso(Icons.Filled.Warning, "No pudimos llamar a $nombre", "Contacto $numero", EstadoPaso.FALLIDO)
        EstadoAviso.PENDIENTE, EstadoAviso.ENVIADO -> Paso(Icons.Filled.Call, "Llamar a $nombre", "Contacto $numero", EstadoPaso.PENDIENTE)
    }
}

/**
 * Pausa entre la 1.ª y la 2.ª vuelta: no hay llamadas en curso, así que la persona puede tocar
 * "Ya estoy bien" o "Llamar al 911", y un contacto puede devolver la llamada con la línea libre.
 */
@Composable
private fun PasoPausa() {
    val total = (EscalarAlertaUseCase.PAUSA_ENTRE_VUELTAS_MS / 1_000).toInt()
    val restantes = (total - segundosDesde(clave = "pausa")).coerceAtLeast(0)
    Paso(
        Icons.Filled.Call,
        "Volvemos a llamar a tus contactos en $restantes s",
        "Si estás bien, tocá \"Ya estoy bien\"",
        EstadoPaso.EN_CURSO,
    )
}

/**
 * Último paso (P-12). La app no llama sola a emergencias: la persona toca "Llamar al 911" en la
 * pantalla final, que se ve sobre el bloqueo. Hasta entonces se sigue mostrando en curso.
 */
@Composable
private fun PasoEmergencia(progreso: ProgresoAlerta) {
    val numero = progreso.numeroEmergencia.etiqueta
    when (progreso.emergencia) {
        null -> Paso(Icons.Filled.Call, "Llamar al $numero", "Si nadie atiende", EstadoPaso.PENDIENTE)
        EstadoAviso.PENDIENTE -> Paso(Icons.Filled.Call, "Preparando la llamada al $numero…", "Nadie confirmó", EstadoPaso.EN_CURSO)
        EstadoAviso.FALLIDO -> Paso(Icons.Filled.Warning, "Este celular no puede llamar", "Pedile a alguien cerca que llame al $numero", EstadoPaso.FALLIDO)
        else -> Paso(Icons.Filled.Call, "Tocá \"Llamar al $numero\"", "No hace falta desbloquear el celular", EstadoPaso.EN_CURSO)
    }
}

/**
 * Una fila de la lista: ícono en un círculo, título y detalle.
 * Los pasos pendientes se ven atenuados; TalkBack lee la fila completa de una vez.
 */
@Composable
private fun Paso(icono: ImageVector, titulo: String, detalle: String, estado: EstadoPaso) {
    val colores = MaterialTheme.colorScheme
    val (fondoIcono, colorIcono) = when (estado) {
        EstadoPaso.HECHO -> colores.primary to colores.onPrimary
        EstadoPaso.EN_CURSO -> colores.error to colores.onError
        EstadoPaso.FALLIDO -> colores.surfaceVariant to colores.error
        EstadoPaso.PENDIENTE -> colores.surfaceVariant to colores.onSurfaceVariant
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (estado == EstadoPaso.PENDIENTE) 0.5f else 1f)
            .semantics(mergeDescendants = true) {
                if (estado == EstadoPaso.EN_CURSO) liveRegion = LiveRegionMode.Polite
            },
        colors = CardDefaults.cardColors(containerColor = colores.surface),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(fondoIcono, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(icono, contentDescription = null, tint = colorIcono) }
            Column {
                Text(
                    titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (estado == EstadoPaso.EN_CURSO) FontWeight.Bold else FontWeight.Normal,
                )
                Text(detalle, style = MaterialTheme.typography.bodyMedium, color = colores.onSurfaceVariant)
            }
        }
    }
}

/**
 * Segundos que pasaron desde que cambió [clave] (por ejemplo, desde que empezó a sonar una llamada).
 * Es solo para mostrar en pantalla: la lógica de la llamada no depende de este contador.
 */
@Composable
private fun segundosDesde(clave: Any): Int {
    var segundos by remember(clave) { mutableIntStateOf(0) }
    LaunchedEffect(clave) {
        while (true) {
            delay(1_000)
            segundos++
        }
    }
    return segundos
}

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

private val juanPreview = ContactoEmergencia(id = 1, nombre = "Juan (hijo)", telefono = "1160317745", prioridad = 1)
private val anaPreview = ContactoEmergencia(id = 2, nombre = "Ana", telefono = "1155238841", prioridad = 2)

@Preview(showBackground = true)
@Composable
private fun AvisandoPreview() {
    EstoyBienTheme {
        AvisandoScreen(
            progreso = ProgresoAlerta(
                eventoId = 1,
                buscandoUbicacion = false,
                sms = listOf(AvisoContacto(juanPreview, EstadoAviso.ENVIADO), AvisoContacto(anaPreview, EstadoAviso.ENVIADO)),
                llamadas = listOf(AvisoContacto(juanPreview), AvisoContacto(anaPreview)),
                paso = PasoEscalamiento.Llamando(0),
            ),
            onCancelar = {},
        )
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
