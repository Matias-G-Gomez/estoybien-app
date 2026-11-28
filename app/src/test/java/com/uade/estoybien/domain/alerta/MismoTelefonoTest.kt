package com.uade.estoybien.domain.alerta

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reconocer a un contacto que devuelve la llamada aunque el número llegue con otro formato. */
class MismoTelefonoTest {

    @Test
    fun `el mismo numero con prefijo internacional coincide`() {
        assertTrue(MismoTelefono.coinciden("1160317745", "+5491160317745"))
    }

    @Test
    fun `espacios guiones y el 15 no importan`() {
        assertTrue(MismoTelefono.coinciden("11 15 6031-7745", "011 6031 7745"))
    }

    @Test
    fun `otro numero no coincide`() {
        assertFalse(MismoTelefono.coinciden("1160317745", "1155238841"))
    }

    @Test
    fun `un numero oculto o vacio no coincide`() {
        assertFalse(MismoTelefono.coinciden("1160317745", ""))
    }

    @Test
    fun `los numeros cortos se comparan completos`() {
        assertTrue(MismoTelefono.coinciden("911", "911"))
        assertFalse(MismoTelefono.coinciden("911", "107"))
    }
}
