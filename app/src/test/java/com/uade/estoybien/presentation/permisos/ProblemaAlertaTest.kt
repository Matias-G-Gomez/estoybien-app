package com.uade.estoybien.presentation.permisos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** P-61: cuándo Inicio avisa que la alerta no va a aparecer sola (celular bloqueado o con otra app abierta). */
class ProblemaAlertaTest {

    @Test
    fun `con todo activo no hay aviso`() {
        assertNull(problemaAlerta(notificacionesActivas = true, canalAlertaActivo = true, pantallaCompletaPermitida = true))
    }

    @Test
    fun `sin notificaciones avisa aunque el resto este bien`() {
        assertEquals(
            ProblemaAlerta.NOTIFICACIONES_APAGADAS,
            problemaAlerta(notificacionesActivas = false, canalAlertaActivo = true, pantallaCompletaPermitida = true),
        )
    }

    @Test
    fun `con solo el canal de la alerta apagado tambien avisa`() {
        assertEquals(
            ProblemaAlerta.NOTIFICACIONES_APAGADAS,
            problemaAlerta(notificacionesActivas = true, canalAlertaActivo = false, pantallaCompletaPermitida = true),
        )
    }

    @Test
    fun `sin pantalla completa avisa`() {
        assertEquals(
            ProblemaAlerta.PANTALLA_COMPLETA_DENEGADA,
            problemaAlerta(notificacionesActivas = true, canalAlertaActivo = true, pantallaCompletaPermitida = false),
        )
    }

    @Test
    fun `las notificaciones se resuelven primero`() {
        assertEquals(
            ProblemaAlerta.NOTIFICACIONES_APAGADAS,
            problemaAlerta(notificacionesActivas = false, canalAlertaActivo = true, pantallaCompletaPermitida = false),
        )
    }

    @Test
    fun `sin permiso para mostrarse sobre otras apps avisa`() {
        assertEquals(
            ProblemaAlerta.SOBRE_OTRAS_APPS_DENEGADO,
            problemaAlerta(
                notificacionesActivas = true,
                canalAlertaActivo = true,
                pantallaCompletaPermitida = true,
                sobreOtrasAppsPermitido = false,
            ),
        )
    }

    @Test
    fun `la pantalla completa se resuelve antes que mostrarse sobre otras apps`() {
        assertEquals(
            ProblemaAlerta.PANTALLA_COMPLETA_DENEGADA,
            problemaAlerta(
                notificacionesActivas = true,
                canalAlertaActivo = true,
                pantallaCompletaPermitida = false,
                sobreOtrasAppsPermitido = false,
            ),
        )
    }
}
