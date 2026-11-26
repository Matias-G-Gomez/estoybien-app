package com.uade.estoybien.presentation.inicio

import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.IntentoAviso
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.model.TipoAviso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

/** Cuándo Inicio muestra "En la última alerta no le llegó el SMS a…" y cuándo se va con "Entendido". */
class AvisoSmsFallidoTest {

    private fun sms(eventoId: Long, nombre: String, estado: EstadoAviso) = IntentoAviso(
        eventoId = eventoId,
        contactoId = 1,
        nombreContacto = nombre,
        telefonoContacto = "1111",
        tipo = TipoAviso.SMS,
        estado = estado,
        fechaHora = Instant.EPOCH,
    )

    private fun alerta(id: Long, vararg intentos: IntentoAviso, resultado: ResultadoEvento = ResultadoEvento.AVISO_FALLIDO, esPrueba: Boolean = false) =
        EventoCaida(
            id = id,
            fechaHora = Instant.EPOCH,
            actividadDetectada = Actividad.DESCONOCIDA,
            magnitudImpactoG = 0f,
            resultado = resultado,
            intentos = intentos.toList(),
            esPrueba = esPrueba,
        )

    @Test
    fun `avisa una sola vez por contacto aunque fallen los dos SMS`() {
        val eventos = listOf(alerta(7, sms(7, "Matias", EstadoAviso.FALLIDO), sms(7, "Matias", EstadoAviso.FALLIDO)))

        assertEquals(AvisoSmsFallido(7, listOf("Matias")), avisoSmsFallido(eventos, vistoEventoId = 0))
    }

    @Test
    fun `despues de tocar Entendido no aparece mas para esa alerta`() {
        val eventos = listOf(alerta(7, sms(7, "Matias", EstadoAviso.FALLIDO)))

        assertNull(avisoSmsFallido(eventos, vistoEventoId = 7))
    }

    @Test
    fun `una alerta nueva con SMS fallido vuelve a mostrarlo`() {
        // La lista viene de la más nueva a la más vieja.
        val eventos = listOf(alerta(8, sms(8, "Ana", EstadoAviso.FALLIDO)), alerta(7, sms(7, "Matias", EstadoAviso.FALLIDO)))

        assertEquals(AvisoSmsFallido(8, listOf("Ana")), avisoSmsFallido(eventos, vistoEventoId = 7))
    }

    @Test
    fun `si en la ultima alerta el SMS salio no hay aviso`() {
        val eventos = listOf(
            alerta(8, sms(8, "Matias", EstadoAviso.ENVIADO), resultado = ResultadoEvento.SMS_ENVIADO),
            alerta(7, sms(7, "Matias", EstadoAviso.FALLIDO)),
        )

        assertNull(avisoSmsFallido(eventos, vistoEventoId = 0))
    }

    @Test
    fun `las pruebas no cuentan como ultima alerta`() {
        val eventos = listOf(
            alerta(9, resultado = ResultadoEvento.FALSA_ALARMA, esPrueba = true),
            alerta(7, sms(7, "Matias", EstadoAviso.FALLIDO)),
        )

        assertEquals(AvisoSmsFallido(7, listOf("Matias")), avisoSmsFallido(eventos, vistoEventoId = 0))
    }
}
