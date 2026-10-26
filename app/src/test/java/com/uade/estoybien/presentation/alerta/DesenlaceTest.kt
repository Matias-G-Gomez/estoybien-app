package com.uade.estoybien.presentation.alerta

import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.AvisoContacto
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.model.EstadoAlerta
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.PosibleCaida
import com.uade.estoybien.domain.model.ProgresoAlerta
import com.uade.estoybien.domain.model.RespuestaAlerta
import com.uade.estoybien.domain.model.ResultadoEvento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class DesenlaceTest {

    private val juan = ContactoEmergencia(id = 1, nombre = "Juan", telefono = "1144445555", prioridad = 1)
    private val ana = ContactoEmergencia(id = 2, nombre = "Ana", telefono = "1166667777", prioridad = 2)

    private fun finalizada(
        resultado: ResultadoEvento?,
        sms: List<AvisoContacto> = emptyList(),
        llamadas: List<AvisoContacto> = emptyList(),
        respuesta: RespuestaAlerta = RespuestaAlerta.SIN_RESPUESTA,
        esPrueba: Boolean = false,
    ) = EstadoAlerta.Finalizada(
        caida = PosibleCaida(Instant.EPOCH, magnitudImpactoG = 3f, actividad = Actividad.DESCONOCIDA, esPrueba = esPrueba),
        respuesta = respuesta,
        resultado = resultado,
        progreso = ProgresoAlerta(eventoId = 1, sms = sms, llamadas = llamadas, resultado = resultado ?: ResultadoEvento.PENDIENTE),
    )

    @Test
    fun `si alguien atendio dice quien y no ofrece emergencias`() {
        val d = desenlaceDe(
            finalizada(
                ResultadoEvento.LLAMADA_ATENDIDA,
                sms = listOf(AvisoContacto(juan, EstadoAviso.ENVIADO)),
                llamadas = listOf(AvisoContacto(juan, EstadoAviso.ATENDIDA)),
            ),
        )

        assertEquals("Ayuda en camino", d.titulo)
        assertTrue(d.detalle.startsWith("Juan atendió"))
        assertFalse(d.ofrecerEmergencias)
    }

    @Test
    fun `nadie atendio pero salio el SMS lo dice y ofrece emergencias`() {
        val d = desenlaceDe(
            finalizada(
                ResultadoEvento.NADIE_ATENDIO,
                sms = listOf(AvisoContacto(juan, EstadoAviso.ENVIADO), AvisoContacto(ana, EstadoAviso.ENVIADO)),
            ),
        )

        assertEquals("Nadie atendió", d.titulo)
        assertTrue(d.detalle.contains("2 contactos"))
        assertTrue(d.ofrecerEmergencias)
    }

    @Test
    fun `nadie atendio y no salio ningun SMS no afirma que se aviso`() {
        val d = desenlaceDe(
            finalizada(ResultadoEvento.NADIE_ATENDIO, sms = listOf(AvisoContacto(juan, EstadoAviso.FALLIDO))),
        )

        assertEquals("No pudimos avisar", d.titulo)
        assertFalse(d.detalle.contains("Enviamos"))
        assertTrue(d.ofrecerEmergencias)
    }

    @Test
    fun `en una prueba explica que se mandaria SMS y se llamaria`() {
        val d = desenlaceDe(finalizada(resultado = null, esPrueba = true, respuesta = RespuestaAlerta.SIN_RESPUESTA))

        assertEquals("Prueba terminada", d.titulo)
        assertTrue(d.detalle.contains("SMS") && d.detalle.contains("llamaríamos"))
        assertFalse(d.ofrecerEmergencias)
    }

    @Test
    fun `si se cancelo recuerda avisar a los contactos`() {
        val d = desenlaceDe(finalizada(ResultadoEvento.CANCELADA, respuesta = RespuestaAlerta.ME_CAI))

        assertEquals("Alerta cancelada", d.titulo)
        assertFalse(d.ofrecerEmergencias)
    }
}
