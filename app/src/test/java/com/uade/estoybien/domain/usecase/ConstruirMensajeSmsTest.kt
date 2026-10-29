package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.model.Ajustes
import com.uade.estoybien.domain.model.NumeroEmergencia
import com.uade.estoybien.domain.model.Perfil
import com.uade.estoybien.domain.model.TipoSangre
import com.uade.estoybien.domain.model.Ubicacion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class ConstruirMensajeSmsTest {

    // Reloj fijo: el test da siempre el mismo resultado, sin importar cuándo se corra.
    private val zona = ZoneId.of("America/Argentina/Buenos_Aires")
    private val hora = Instant.parse("2026-10-20T13:30:00Z") // 10:30 en Buenos Aires
    private val construir = ConstruirMensajeSms(Clock.fixed(hora, zona))

    @Test
    fun `reemplaza el nombre y agrega la hora`() {
        val sms = construir.construir(Ajustes.TEXTO_SMS_POR_DEFECTO, Perfil(nombre = "Rosa"), hora, ubicacion = null)

        assertTrue(sms.startsWith("Rosa sufrió una posible caída"))
        assertTrue(sms.contains("10:30 del 20/10/2026"))
    }

    @Test
    fun `sin ubicacion lo dice en vez de omitirla`() {
        val sms = construir.construir(Ajustes.TEXTO_SMS_POR_DEFECTO, Perfil(nombre = "Rosa"), hora, ubicacion = null)

        assertTrue(sms.contains(ConstruirMensajeSms.UBICACION_NO_DISPONIBLE))
    }

    @Test
    fun `con ubicacion incluye el link del mapa`() {
        val ubicacion = Ubicacion(latitud = -34.6037, longitud = -58.3816)

        val sms = construir.construir(Ajustes.TEXTO_SMS_POR_DEFECTO, Perfil(nombre = "Rosa"), hora, ubicacion)

        assertTrue(sms.contains(ubicacion.linkMapa))
    }

    @Test
    fun `solo agrega datos medicos si hay alguno cargado`() {
        val sinDatos = construir.construir(Ajustes.TEXTO_SMS_POR_DEFECTO, Perfil(nombre = "Rosa"), hora, null)
        val conDatos = construir.construir(
            Ajustes.TEXTO_SMS_POR_DEFECTO,
            Perfil(nombre = "Rosa", tipoSangre = TipoSangre.O_POSITIVO),
            hora,
            null,
        )

        assertFalse(sinDatos.contains("Datos médicos"))
        assertTrue(conDatos.contains("Sangre 0+"))
    }

    @Test
    fun `sin perfil usa un nombre generico`() {
        val sms = construir.construir(Ajustes.TEXTO_SMS_POR_DEFECTO, perfil = null, hora = hora, ubicacion = null)

        assertTrue(sms.startsWith("Tu contacto sufrió"))
    }

    @Test
    fun `todos los SMS llevan la firma de la app`() {
        val ubicacion = Ubicacion(latitud = -34.6037, longitud = -58.3816)
        val mensajes = listOf(
            construir.construir(Ajustes.TEXTO_SMS_POR_DEFECTO, rosa, hora, null),
            construir.designacion(rosa),
            construir.nadieAtendio(rosa, NumeroEmergencia.POLICIA_911, null),
            construir.falsaAlarma(rosa, hora),
            construir.seguimientoUbicacion(rosa, ubicacion),
        )

        assertTrue(mensajes.all { it.endsWith(ConstruirMensajeSms.FIRMA) })
    }

    @Test
    fun `designacion explica por que recibe el SMS`() {
        val sms = construir.designacion(rosa)

        assertTrue(sms.contains("Rosa te eligió como contacto de emergencia"))
    }

    @Test
    fun `nadie atendio dice a que numero se llama y la ubicacion`() {
        val ubicacion = Ubicacion(latitud = -34.6037, longitud = -58.3816)

        val sms = construir.nadieAtendio(rosa, NumeroEmergencia.SAME_107, ubicacion)

        assertTrue(sms.startsWith("Rosa sigue sin responder"))
        assertTrue(sms.contains("107 (SAME)"))
        assertTrue(sms.contains(ubicacion.linkMapa))
    }

    @Test
    fun `falsa alarma dice la hora de la alerta`() {
        val sms = construir.falsaAlarma(rosa, hora)

        assertTrue(sms.startsWith("Rosa está bien"))
        assertTrue(sms.contains("10:30"))
    }

    @Test
    fun `con demora agrega la hora de la alerta al final`() {
        val sms = construir.conDemora("Mensaje", hora)

        assertEquals("Mensaje\n(enviado con demora, alerta de las 10:30)", sms)
    }

    @Test
    fun `seguimiento manda solo la ubicacion`() {
        val ubicacion = Ubicacion(latitud = -34.6037, longitud = -58.3816, precisionMetros = 12f)

        val sms = construir.seguimientoUbicacion(rosa, ubicacion)

        assertTrue(sms.startsWith("Ubicación de Rosa: ${ubicacion.linkMapa} (±12 m)"))
    }

    private val rosa = Perfil(nombre = "Rosa")
}
