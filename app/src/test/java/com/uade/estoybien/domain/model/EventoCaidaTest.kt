package com.uade.estoybien.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** P-30, P-16 y P-20: qué se guarda de cada alerta y cómo cuenta en el historial. */
class EventoCaidaTest {

    private val hora = Instant.parse("2026-11-25T15:00:00Z")
    private val caida = PosibleCaida(hora, magnitudImpactoG = 3f, actividad = Actividad.QUIETO)

    @Test
    fun `el evento copia los datos de la caida`() {
        val evento = caida.aEvento(ResultadoEvento.PENDIENTE)

        assertEquals(hora, evento.fechaHora)
        assertEquals(3f, evento.magnitudImpactoG)
        assertEquals(Actividad.QUIETO, evento.actividadDetectada)
        assertEquals(ResultadoEvento.PENDIENTE, evento.resultado)
        assertEquals(OrigenAlerta.AUTOMATICA, evento.origen)
        assertFalse(evento.esPrueba)
    }

    @Test
    fun `pedir ayuda guarda el origen manual`() {
        val evento = caida.copy(origen = OrigenAlerta.MANUAL).aEvento(ResultadoEvento.SMS_ENVIADO)

        assertEquals(OrigenAlerta.MANUAL, evento.origen)
        assertTrue(evento.esAlertaReal)
    }

    @Test
    fun `una prueba no cuenta como alerta ni como falsa alarma`() {
        val evento = caida.copy(esPrueba = true).aEvento(ResultadoEvento.FALSA_ALARMA)

        assertTrue(evento.esPrueba)
        assertFalse(evento.esAlertaReal)
        assertFalse(evento.esFalsaAlarma)
    }

    @Test
    fun `estoy bien en una caida real es falsa alarma`() {
        val evento = caida.aEvento(ResultadoEvento.FALSA_ALARMA)

        assertTrue(evento.esFalsaAlarma)
        assertFalse(evento.esAlertaReal)
    }
}
