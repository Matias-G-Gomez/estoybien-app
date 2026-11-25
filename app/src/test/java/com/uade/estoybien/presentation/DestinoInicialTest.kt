package com.uade.estoybien.presentation

import com.uade.estoybien.presentation.navegacion.Rutas
import org.junit.Assert.assertEquals
import org.junit.Test

/** P-37: por qué pantalla arranca la app. */
class DestinoInicialTest {

    @Test
    fun `primer uso sin nada cargado va a la bienvenida`() {
        assertEquals(Rutas.BIENVENIDA, destinoInicial(onboardingCompleto = false, tienePerfil = false, tieneContactos = false))
    }

    @Test
    fun `con el onboarding completo va a Inicio aunque no queden contactos`() {
        assertEquals(Rutas.INICIO, destinoInicial(onboardingCompleto = true, tienePerfil = true, tieneContactos = false))
    }

    @Test
    fun `quien configuro la app antes de la marca va a Inicio`() {
        assertEquals(Rutas.INICIO, destinoInicial(onboardingCompleto = false, tienePerfil = true, tieneContactos = true))
    }

    @Test
    fun `con perfil pero sin contactos y sin la marca vuelve a la bienvenida`() {
        assertEquals(Rutas.BIENVENIDA, destinoInicial(onboardingCompleto = false, tienePerfil = true, tieneContactos = false))
    }
}
