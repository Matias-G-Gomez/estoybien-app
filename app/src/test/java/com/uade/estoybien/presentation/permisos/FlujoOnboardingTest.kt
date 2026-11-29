package com.uade.estoybien.presentation.permisos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FlujoOnboardingTest {

    @Test
    fun `desde la bienvenida va al primer permiso`() {
        assertEquals(0, siguientePasoPendiente(INDICE_BIENVENIDA, 4) { false })
    }

    @Test
    fun `saltea los permisos ya concedidos`() {
        assertEquals(2, siguientePasoPendiente(0, 4) { it == 1 })
    }

    @Test
    fun `no vuelve a pedir uno anterior que se haya omitido`() {
        assertEquals(3, siguientePasoPendiente(2, 4) { false })
    }

    @Test
    fun `al terminar no queda ninguno`() {
        assertNull(siguientePasoPendiente(3, 4) { false })
        assertNull(siguientePasoPendiente(INDICE_BIENVENIDA, 4) { true })
    }
}
