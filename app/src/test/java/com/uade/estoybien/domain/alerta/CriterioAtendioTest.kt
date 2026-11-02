package com.uade.estoybien.domain.alerta

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** P-13: una llamada cuenta como atendida solo si dura 10 s o más. */
class CriterioAtendioTest {

    @Test
    fun `una llamada de 0 segundos no se considera atendida`() {
        assertFalse(CriterioAtendio.atendio(0))
    }

    @Test
    fun `una llamada corta, como un rechazo, no se considera atendida`() {
        assertFalse(CriterioAtendio.atendio(3))
    }

    @Test
    fun `justo debajo del umbral no se considera atendida`() {
        assertFalse(CriterioAtendio.atendio(CriterioAtendio.UMBRAL_ATENDIO_SEGUNDOS - 1))
    }

    @Test
    fun `justo en el umbral se considera atendida`() {
        assertTrue(CriterioAtendio.atendio(CriterioAtendio.UMBRAL_ATENDIO_SEGUNDOS))
    }

    @Test
    fun `una llamada larga se considera atendida`() {
        assertTrue(CriterioAtendio.atendio(120))
    }

    @Test
    fun `el umbral es de 10 segundos`() {
        assertTrue(CriterioAtendio.UMBRAL_ATENDIO_SEGUNDOS == 10L)
    }
}
