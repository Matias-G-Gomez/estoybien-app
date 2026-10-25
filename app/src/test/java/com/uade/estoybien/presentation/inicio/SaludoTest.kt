package com.uade.estoybien.presentation.inicio

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class SaludoTest {

    @Test
    fun `a la manana dice buen dia`() {
        assertEquals("Buen día", saludoPara(LocalTime.of(6, 0)))
        assertEquals("Buen día", saludoPara(LocalTime.of(11, 59)))
    }

    @Test
    fun `al mediodia y a la tarde dice buenas tardes`() {
        assertEquals("Buenas tardes", saludoPara(LocalTime.of(12, 0)))
        assertEquals("Buenas tardes", saludoPara(LocalTime.of(19, 59)))
    }

    @Test
    fun `a la noche y de madrugada dice buenas noches`() {
        assertEquals("Buenas noches", saludoPara(LocalTime.of(20, 0)))
        assertEquals("Buenas noches", saludoPara(LocalTime.of(3, 30)))
    }
}
