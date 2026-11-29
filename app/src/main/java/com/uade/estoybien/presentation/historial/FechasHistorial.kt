package com.uade.estoybien.presentation.historial

import com.uade.estoybien.domain.model.EventoCaida
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Fechas del historial: los avisos se agrupan por día ("Hoy", "Ayer", "Sábado 28 de noviembre")
 * y cada tarjeta muestra solo la hora. Así la fecha completa no compite por lugar con el
 * resultado y la lista se lee ordenada, incluso con letra grande.
 */

private val ESPANOL = Locale.forLanguageTag("es-AR")
private val formatoDia = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ESPANOL)
private val formatoDiaConAnio = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ESPANOL)
private val formatoHora = DateTimeFormatter.ofPattern("HH:mm")

/** Título de un grupo de avisos. El año aparece solo si no es el actual. */
fun tituloDia(dia: LocalDate, hoy: LocalDate): String = when (dia) {
    hoy -> "Hoy"
    hoy.minusDays(1) -> "Ayer"
    else -> {
        val formato = if (dia.year == hoy.year) formatoDia else formatoDiaConAnio
        formato.format(dia).replaceFirstChar { it.titlecase(ESPANOL) }
    }
}

/** Hora del aviso, por ejemplo "03:35". */
fun Instant.hora(zona: ZoneId = ZoneId.systemDefault()): String = formatoHora.format(atZone(zona))

/** Agrupa los eventos por día, respetando el orden en que vienen (los más nuevos primero). */
fun List<EventoCaida>.agruparPorDia(zona: ZoneId = ZoneId.systemDefault()): Map<LocalDate, List<EventoCaida>> =
    groupBy { it.fechaHora.atZone(zona).toLocalDate() }

/** Línea de detalle de la tarjeta: "Pediste ayuda · 3 intentos de aviso · Con ubicación". */
fun EventoCaida.detalleCorto(origen: String): String = buildList {
    add(origen)
    if (intentos.isNotEmpty()) {
        add(if (intentos.size == 1) "1 intento de aviso" else "${intentos.size} intentos de aviso")
    }
    if (ubicacion != null) add("Con ubicación")
}.joinToString(" · ")
