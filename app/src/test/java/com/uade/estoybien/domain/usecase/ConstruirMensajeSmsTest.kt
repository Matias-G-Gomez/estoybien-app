package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.model.Ajustes
import com.uade.estoybien.domain.model.Perfil
import com.uade.estoybien.domain.model.TipoSangre
import com.uade.estoybien.domain.model.Ubicacion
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
}
