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
        confirmo: ContactoEmergencia? = null,
    ) = EstadoAlerta.Finalizada(
        caida = PosibleCaida(Instant.EPOCH, magnitudImpactoG = 3f, actividad = Actividad.DESCONOCIDA, esPrueba = esPrueba),
        respuesta = respuesta,
        resultado = resultado,
        progreso = ProgresoAlerta(
            eventoId = 1,
            sms = sms,
            llamadas = llamadas,
            resultado = resultado ?: ResultadoEvento.PENDIENTE,
            contactoQueConfirmo = confirmo,
        ),
    )

    @Test
    fun `si un contacto devolvio la llamada dice quien y no ofrece emergencias`() {
        val d = desenlaceDe(
            finalizada(
                ResultadoEvento.LLAMADA_ATENDIDA,
                sms = listOf(AvisoContacto(juan, EstadoAviso.ENVIADO)),
                llamadas = listOf(AvisoContacto(juan, EstadoAviso.ATENDIDA)),
                confirmo = juan,
            ),
        )

        assertEquals("Juan se enteró", d.titulo)
        assertTrue(d.detalle.startsWith("Te llamó"))
        assertFalse(d.ofrecerEmergencias)
    }

    /** Prueba en el celular (28/11): con un solo contacto, "Además, 1 contacto" sonaba a otra persona. */
    @Test
    fun `si el unico que recibio el SMS es el que llamo no dice ademas`() {
        val d = desenlaceDe(
            finalizada(
                ResultadoEvento.LLAMADA_ATENDIDA,
                sms = listOf(AvisoContacto(juan, EstadoAviso.ENVIADO)),
                llamadas = listOf(AvisoContacto(juan, EstadoAviso.NO_ATENDIDA)),
                confirmo = juan,
            ),
        )

        assertTrue(d.detalle.endsWith("También recibió el SMS con tu ubicación."))
        assertFalse(d.detalle.contains("Además"))
    }

    @Test
    fun `si el SMS les llego a otros tambien dice cuantos`() {
        val d = desenlaceDe(
            finalizada(
                ResultadoEvento.LLAMADA_ATENDIDA,
                sms = listOf(AvisoContacto(juan, EstadoAviso.ENVIADO), AvisoContacto(ana, EstadoAviso.ENVIADO)),
                confirmo = juan,
            ),
        )

        assertTrue(d.detalle.endsWith("Además, 2 contactos recibieron el SMS con tu ubicación."))
    }

    @Test
    fun `si atendio pero nadie confirmo lo dice y sigue ofreciendo emergencias`() {
        val d = desenlaceDe(
            finalizada(
                ResultadoEvento.ATENDIO_SIN_CONFIRMAR,
                sms = listOf(AvisoContacto(juan, EstadoAviso.ENVIADO)),
                llamadas = listOf(AvisoContacto(juan, EstadoAviso.ATENDIDA), AvisoContacto(ana, EstadoAviso.NO_ATENDIDA)),
            ),
        )

        assertEquals("Juan atendió", d.titulo)
        assertTrue(d.detalle.contains("que te llame: la app atiende sola"))
        assertTrue(d.ofrecerEmergencias)
    }

    @Test
    fun `si atendieron varios los nombra a todos`() {
        val d = desenlaceDe(
            finalizada(
                ResultadoEvento.ATENDIO_SIN_CONFIRMAR,
                llamadas = listOf(AvisoContacto(juan, EstadoAviso.ATENDIDA), AvisoContacto(ana, EstadoAviso.ATENDIDA)),
            ),
        )

        assertEquals("Juan y Ana atendieron", d.titulo)
        assertFalse(d.detalle.contains("SMS"))
    }

    @Test
    fun `nadie atendio pero salio el SMS lo dice y ofrece emergencias`() {
        val d = desenlaceDe(
            finalizada(
                ResultadoEvento.NADIE_ATENDIO,
                sms = listOf(AvisoContacto(juan, EstadoAviso.ENVIADO), AvisoContacto(ana, EstadoAviso.ENVIADO)),
            ),
        )

        assertEquals("Nadie confirmó", d.titulo)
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
    fun `si se cancelo sin avisar a nadie lo dice`() {
        val d = desenlaceDe(finalizada(ResultadoEvento.CANCELADA, respuesta = RespuestaAlerta.ME_CAI))

        assertEquals("Alerta cancelada", d.titulo)
        assertTrue(d.detalle.contains("No habíamos avisado a nadie"))
        assertFalse(d.ofrecerEmergencias)
    }

    @Test
    fun `si se cancelo despues de avisar dice que les manda la falsa alarma`() {
        val d = desenlaceDe(
            finalizada(
                ResultadoEvento.CANCELADA,
                sms = listOf(AvisoContacto(juan, EstadoAviso.ENVIADO), AvisoContacto(ana, EstadoAviso.FALLIDO)),
                llamadas = listOf(AvisoContacto(juan, EstadoAviso.NO_ATENDIDA), AvisoContacto(ana)),
            ),
        )

        assertTrue(d.detalle.contains("1 contacto para avisarles que estás bien"))
    }

    @Test
    fun `si se escalo a emergencias pide tocar Llamar`() {
        val d = desenlaceDe(
            finalizada(ResultadoEvento.EMERGENCIAS, sms = listOf(AvisoContacto(juan, EstadoAviso.ENVIADO))),
        )

        assertEquals("Nadie confirmó", d.titulo)
        assertTrue(d.detalle.contains("Llamar al 911"))
        assertTrue(d.ofrecerEmergencias)
    }

    @Test
    fun `sin contactos se escala a emergencias sin afirmar que se aviso`() {
        val d = desenlaceDe(finalizada(ResultadoEvento.EMERGENCIAS))

        assertEquals("Llamá al 911", d.titulo)
        assertFalse(d.detalle.contains("Enviamos"))
        assertTrue(d.ofrecerEmergencias)
    }
}
