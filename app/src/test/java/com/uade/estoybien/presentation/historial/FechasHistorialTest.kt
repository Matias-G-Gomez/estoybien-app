package com.uade.estoybien.presentation.historial

import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.IntentoAviso
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.model.TipoAviso
import com.uade.estoybien.domain.model.Ubicacion
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Agrupación por día y textos cortos de las tarjetas del historial. */
class FechasHistorialTest {

    private val hoy = LocalDate.of(2026, 11, 28)
    private val zona = ZoneId.of("America/Argentina/Buenos_Aires")

    @Test
    fun `hoy y ayer se nombran asi`() {
        assertEquals("Hoy", tituloDia(hoy, hoy))
        assertEquals("Ayer", tituloDia(hoy.minusDays(1), hoy))
    }

    @Test
    fun `los demas dias llevan dia de la semana y mes, y el año solo si no es el actual`() {
        assertEquals("Martes 24 de noviembre", tituloDia(LocalDate.of(2026, 11, 24), hoy))
        assertEquals("Miércoles 31 de diciembre de 2025", tituloDia(LocalDate.of(2025, 12, 31), hoy))
    }

    @Test
    fun `la hora usa 24 horas en la zona del celular`() {
        val instante = Instant.parse("2026-11-28T06:35:00Z")
        assertEquals("03:35", instante.hora(zona))
    }

    @Test
    fun `agrupa por dia local y mantiene el orden`() {
        val eventos = listOf(
            evento(1, "2026-11-28T06:35:00Z"),
            evento(2, "2026-11-28T06:04:00Z"),
            // 01:00 del 28 en UTC son las 22:00 del 27 en Buenos Aires.
            evento(3, "2026-11-28T01:00:00Z"),
        )

        val grupos = eventos.agruparPorDia(zona)

        assertEquals(listOf(hoy, hoy.minusDays(1)), grupos.keys.toList())
        assertEquals(listOf(1L, 2L), grupos.getValue(hoy).map { it.id })
        assertEquals(listOf(3L), grupos.getValue(hoy.minusDays(1)).map { it.id })
    }

    @Test
    fun `el detalle junta origen, intentos y ubicacion en una linea`() {
        val base = evento(1, "2026-11-28T06:35:00Z")
        assertEquals("Pediste ayuda", base.detalleCorto("Pediste ayuda"))

        val completo = base.copy(
            intentos = List(3) { intento(it.toLong()) },
            ubicacion = Ubicacion(latitud = -34.7, longitud = -58.25),
        )
        assertEquals(
            "Pediste ayuda · 3 intentos de aviso · Con ubicación",
            completo.detalleCorto("Pediste ayuda"),
        )
        assertEquals(
            "Pediste ayuda · 1 intento de aviso",
            base.copy(intentos = listOf(intento(1))).detalleCorto("Pediste ayuda"),
        )
    }

    private fun evento(id: Long, instante: String) = EventoCaida(
        id = id,
        fechaHora = Instant.parse(instante),
        actividadDetectada = Actividad.DESCONOCIDA,
        magnitudImpactoG = 0f,
        resultado = ResultadoEvento.LLAMADA_ATENDIDA,
    )

    private fun intento(id: Long) = IntentoAviso(
        id = id,
        eventoId = 1,
        contactoId = null,
        nombreContacto = "Contacto de prueba",
        telefonoContacto = "1100000000",
        tipo = TipoAviso.LLAMADA,
        estado = EstadoAviso.ATENDIDA,
        fechaHora = Instant.EPOCH,
    )
}
