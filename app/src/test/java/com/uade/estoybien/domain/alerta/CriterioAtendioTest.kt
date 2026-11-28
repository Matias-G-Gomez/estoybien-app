package com.uade.estoybien.domain.alerta

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P-13 y P-02: si una llamada cuenta como atendida, según cuánto estuvo conectada y cuánto sonó.
 * Los casos salen de la prueba en un celular real (P-78), donde el contestador atendía y la
 * cascada se cortaba sin que nadie se enterara.
 */
class CriterioAtendioTest {

    private fun atendio(conectadaSegundos: Long, totalSegundos: Long) =
        CriterioAtendio.atendio(duracionSegundos = conectadaSegundos, totalSegundos = totalSegundos)

    @Test
    fun `una persona que atiende a los 10 segundos cuenta como atendida`() {
        // Caso real (P-78): sonó 10 s, estuvo conectada 8 s y cortó la persona.
        assertTrue(atendio(conectadaSegundos = 8, totalSegundos = 18))
    }

    @Test
    fun `si nadie atiende y se corta a los 20 segundos no atendio`() {
        assertFalse(atendio(conectadaSegundos = 0, totalSegundos = 20))
    }

    @Test
    fun `si corta sin contestador no atendio`() {
        assertFalse(atendio(conectadaSegundos = 0, totalSegundos = 6))
    }

    @Test
    fun `el contestador de un celular apagado atiende sin sonar y no cuenta`() {
        assertFalse(atendio(conectadaSegundos = 18, totalSegundos = 20))
    }

    @Test
    fun `el contestador de un celular apagado con mensaje del operador no cuenta`() {
        // Caso real (P-78): el operador avisa que está apagado y el contestador conecta a los 7 s.
        assertFalse(atendio(conectadaSegundos = 13, totalSegundos = 20))
    }

    @Test
    fun `el contestador por no contestar no cuenta aunque no se haya podido cortar`() {
        // Sin permiso para cortar: sonó 25 s, atendió el contestador y grabó 40 s.
        assertFalse(atendio(conectadaSegundos = 40, totalSegundos = 65))
    }

    @Test
    fun `atender justo antes del corte no alcanza para enterarse`() {
        assertFalse(atendio(conectadaSegundos = 2, totalSegundos = 20))
    }

    /** Limitación documentada: rechazar y que atienda el contestador se parece a atender. */
    @Test
    fun `rechazar con contestador se confunde con atender`() {
        assertTrue(atendio(conectadaSegundos = 10, totalSegundos = 20))
    }
}
