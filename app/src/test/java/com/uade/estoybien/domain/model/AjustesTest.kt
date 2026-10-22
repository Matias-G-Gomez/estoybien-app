package com.uade.estoybien.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AjustesTest {

    @Test
    fun `una opcion valida se mantiene`() {
        assertEquals(15, Ajustes.normalizarSegundos(15))
        assertEquals(30, Ajustes.normalizarSegundos(30))
    }

    @Test
    fun `un valor viejo fuera de las opciones vuelve al valor por defecto`() {
        assertEquals(Ajustes.SEGUNDOS_POR_DEFECTO, Ajustes.normalizarSegundos(45))
    }

    @Test
    fun `sin valor guardado usa el valor por defecto`() {
        assertEquals(Ajustes.SEGUNDOS_POR_DEFECTO, Ajustes.normalizarSegundos(null))
    }
}
