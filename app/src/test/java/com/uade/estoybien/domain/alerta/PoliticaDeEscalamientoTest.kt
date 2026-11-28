package com.uade.estoybien.domain.alerta

import com.uade.estoybien.domain.model.EstadoSenal
import com.uade.estoybien.domain.model.PasoEscalamiento.Emergencia
import com.uade.estoybien.domain.model.PasoEscalamiento.EnviandoSms
import com.uade.estoybien.domain.model.PasoEscalamiento.EsperandoVuelta
import com.uade.estoybien.domain.model.PasoEscalamiento.Finalizada
import com.uade.estoybien.domain.model.PasoEscalamiento.Llamando
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.model.ResultadoLlamada
import org.junit.Assert.assertEquals
import org.junit.Test

class PoliticaDeEscalamientoTest {

    private val politica = PoliticaDeEscalamiento

    @Test
    fun `sin contactos va directo a emergencias`() {
        assertEquals(Emergencia, politica.primerPaso(cantidadContactos = 0))
    }

    @Test
    fun `con contactos empieza por los SMS`() {
        assertEquals(EnviandoSms, politica.primerPaso(cantidadContactos = 3))
    }

    @Test
    fun `despues de los SMS llama al primer contacto si hay servicio`() {
        assertEquals(Llamando(0), politica.despuesDeEnviarSms(EstadoSenal.CON_SERVICIO))
    }

    @Test
    fun `en solo emergencias saltea las llamadas a contactos`() {
        assertEquals(Emergencia, politica.despuesDeEnviarSms(EstadoSenal.SOLO_EMERGENCIAS))
    }

    @Test
    fun `sin ninguna senal termina y deja los SMS reintentandose`() {
        assertEquals(Finalizada(ResultadoEvento.PENDIENTE), politica.despuesDeEnviarSms(EstadoSenal.SIN_SERVICIO))
    }

    /** P-78: puede haber atendido el contestador; solo frena una devolución de llamada. */
    @Test
    fun `si parece atendida igual pasa al siguiente contacto`() {
        val paso = politica.despuesDeLlamar(0, ResultadoLlamada.ATENDIDA, cantidadContactos = 3, EstadoSenal.CON_SERVICIO)

        assertEquals(Llamando(1), paso)
    }

    @Test
    fun `si un contacto devuelve la llamada termina como atendida`() {
        assertEquals(Finalizada(ResultadoEvento.LLAMADA_ATENDIDA), politica.alConfirmar())
    }

    @Test
    fun `si no atiende pasa al siguiente contacto`() {
        val paso = politica.despuesDeLlamar(0, ResultadoLlamada.NO_ATENDIDA, cantidadContactos = 3, EstadoSenal.CON_SERVICIO)

        assertEquals(Llamando(1), paso)
    }

    @Test
    fun `una llamada que falla tambien pasa al siguiente`() {
        val paso = politica.despuesDeLlamar(1, ResultadoLlamada.FALLIDA, cantidadContactos = 3, EstadoSenal.CON_SERVICIO)

        assertEquals(Llamando(2), paso)
    }

    @Test
    fun `si el ultimo no atiende escala a emergencias`() {
        val paso = politica.despuesDeLlamar(2, ResultadoLlamada.NO_ATENDIDA, cantidadContactos = 3, EstadoSenal.CON_SERVICIO)

        assertEquals(Emergencia, paso)
    }

    @Test
    fun `si se pierde el servicio en medio de la cascada va a emergencias`() {
        val paso = politica.despuesDeLlamar(0, ResultadoLlamada.FALLIDA, cantidadContactos = 3, EstadoSenal.SOLO_EMERGENCIAS)

        assertEquals(Emergencia, paso)
    }

    @Test
    fun `si se pierde toda senal en medio de la cascada termina`() {
        val paso = politica.despuesDeLlamar(0, ResultadoLlamada.FALLIDA, cantidadContactos = 3, EstadoSenal.SIN_SERVICIO)

        assertEquals(Finalizada(ResultadoEvento.PENDIENTE), paso)
    }

    // --- Dos vueltas ---

    @Test
    fun `despues de ofrecer el 911 hace una pausa y vuelve a llamar`() {
        assertEquals(EsperandoVuelta(2), politica.despuesDeEmergencia(abrioMarcador = true, cantidadContactos = 2))
        assertEquals(Llamando(0, vuelta = 2), politica.despuesDeEsperar(vuelta = 2, EstadoSenal.CON_SERVICIO))
    }

    @Test
    fun `en la segunda vuelta sigue en orden y despues del ultimo termina`() {
        assertEquals(Llamando(1, vuelta = 2), politica.despuesDeLlamar(0, ResultadoLlamada.NO_ATENDIDA, 3, EstadoSenal.CON_SERVICIO, vuelta = 2))
        assertEquals(
            Finalizada(ResultadoEvento.EMERGENCIAS),
            politica.despuesDeLlamar(2, ResultadoLlamada.NO_ATENDIDA, 3, EstadoSenal.CON_SERVICIO, vuelta = 2),
        )
    }

    @Test
    fun `si la persona toco llamar al 911 no hay segunda vuelta`() {
        assertEquals(
            Finalizada(ResultadoEvento.EMERGENCIAS),
            politica.despuesDeEmergencia(abrioMarcador = true, cantidadContactos = 2, frenada = true),
        )
    }

    @Test
    fun `si la persona ya esta en una llamada no se llama a nadie mas`() {
        assertEquals(Emergencia, politica.sinLlamarMas(vuelta = 1))
        assertEquals(Finalizada(ResultadoEvento.EMERGENCIAS), politica.sinLlamarMas(vuelta = 2))
    }

    @Test
    fun `sin contactos o sin servicio no hay segunda vuelta`() {
        assertEquals(Finalizada(ResultadoEvento.EMERGENCIAS), politica.despuesDeEmergencia(abrioMarcador = true, cantidadContactos = 0))
        assertEquals(
            Finalizada(ResultadoEvento.EMERGENCIAS),
            politica.despuesDeEmergencia(abrioMarcador = true, cantidadContactos = 2, senal = EstadoSenal.SOLO_EMERGENCIAS),
        )
        assertEquals(Finalizada(ResultadoEvento.EMERGENCIAS), politica.despuesDeEsperar(vuelta = 2, EstadoSenal.SIN_SERVICIO))
    }

    @Test
    fun `si se pierde la senal en la segunda vuelta termina en emergencias`() {
        assertEquals(
            Finalizada(ResultadoEvento.EMERGENCIAS),
            politica.despuesDeLlamar(0, ResultadoLlamada.FALLIDA, 3, EstadoSenal.SIN_SERVICIO, vuelta = 2),
        )
    }

    @Test
    fun `si no se pudo abrir el marcador distingue si habia contactos`() {
        assertEquals(Finalizada(ResultadoEvento.NADIE_ATENDIO), politica.despuesDeEmergencia(abrioMarcador = false, cantidadContactos = 2))
        assertEquals(Finalizada(ResultadoEvento.AVISO_FALLIDO), politica.despuesDeEmergencia(abrioMarcador = false, cantidadContactos = 0))
    }

    @Test
    fun `sin senal el resultado final depende de si salio algun SMS`() {
        val pendiente = Finalizada(ResultadoEvento.PENDIENTE)

        assertEquals(ResultadoEvento.SMS_ENVIADO, politica.resultadoFinal(pendiente, smsEnviados = 1))
        assertEquals(ResultadoEvento.AVISO_FALLIDO, politica.resultadoFinal(pendiente, smsEnviados = 0))
    }

    @Test
    fun `el resultado final respeta el del ultimo paso`() {
        val atendida = Finalizada(ResultadoEvento.LLAMADA_ATENDIDA)

        assertEquals(ResultadoEvento.LLAMADA_ATENDIDA, politica.resultadoFinal(atendida, smsEnviados = 0))
    }

    @Test
    fun `si alguna llamada parece atendida y nadie confirmo el final dice que atendio`() {
        listOf(ResultadoEvento.EMERGENCIAS, ResultadoEvento.NADIE_ATENDIO, ResultadoEvento.PENDIENTE).forEach { ultimo ->
            assertEquals(
                ResultadoEvento.ATENDIO_SIN_CONFIRMAR,
                politica.resultadoFinal(Finalizada(ultimo), smsEnviados = 1, algunaAtendida = true),
            )
        }
    }

    @Test
    fun `una devolucion de llamada vale mas que una llamada atendida`() {
        val confirmada = Finalizada(ResultadoEvento.LLAMADA_ATENDIDA)

        assertEquals(ResultadoEvento.LLAMADA_ATENDIDA, politica.resultadoFinal(confirmada, smsEnviados = 1, algunaAtendida = true))
    }

    @Test
    fun `sin llamadas atendidas el final no cambia`() {
        assertEquals(
            ResultadoEvento.EMERGENCIAS,
            politica.resultadoFinal(Finalizada(ResultadoEvento.EMERGENCIAS), smsEnviados = 1, algunaAtendida = false),
        )
    }
}
