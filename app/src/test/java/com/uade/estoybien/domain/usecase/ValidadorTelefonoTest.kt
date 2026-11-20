package com.uade.estoybien.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** P-72: el teléfono se valida al guardar el contacto, antes de que haga falta en una emergencia. */
class ValidadorTelefonoTest {

    @Test
    fun `acepta de 8 a 15 digitos`() {
        assertTrue(ValidadorTelefono.esValido("12345678"))
        assertTrue(ValidadorTelefono.esValido("123456789012345"))
    }

    @Test
    fun `rechaza menos de 8 o mas de 15 digitos`() {
        assertFalse(ValidadorTelefono.esValido("1234567"))
        assertFalse(ValidadorTelefono.esValido("1234567890123456"))
    }

    @Test
    fun `no acepta los numeros de emergencia como contacto`() {
        assertFalse(ValidadorTelefono.esValido("911"))
        assertFalse(ValidadorTelefono.esValido("107"))
    }

    @Test
    fun `acepta el mas solo al principio`() {
        assertTrue(ValidadorTelefono.esValido("+5491112345678"))
        assertFalse(ValidadorTelefono.esValido("549+1112345678"))
        assertFalse(ValidadorTelefono.esValido("++5491112345678"))
    }

    @Test
    fun `acepta espacios guiones y parentesis`() {
        assertTrue(ValidadorTelefono.esValido("+54 9 (11) 1234-5678"))
    }

    @Test
    fun `rechaza texto vacio y letras`() {
        assertFalse(ValidadorTelefono.esValido(""))
        assertFalse(ValidadorTelefono.esValido("   "))
        assertFalse(ValidadorTelefono.esValido("abc12345678"))
    }

    @Test
    fun `normalizar deja solo digitos y el mas`() {
        assertEquals("+5491112345678", ValidadorTelefono.normalizar("+54 9 (11) 1234-5678"))
    }
}
