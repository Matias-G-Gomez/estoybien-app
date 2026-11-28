package com.uade.estoybien.presentation.historial

import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.OrigenAlerta
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.presentation.componentes.textoOrigen
import com.uade.estoybien.presentation.componentes.textoResultado
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/** Textos de cada evento en el historial (P-16 y P-20). */
class TextosHistorialTest {

    private val evento = EventoCaida(
        fechaHora = Instant.EPOCH,
        actividadDetectada = Actividad.QUIETO,
        magnitudImpactoG = 3f,
        resultado = ResultadoEvento.SMS_ENVIADO,
    )

    @Test
    fun `una prueba se muestra como prueba aunque tenga resultado`() {
        assertEquals("Prueba", evento.copy(esPrueba = true).textoResultado())
        assertEquals("SMS enviado", evento.textoResultado())
    }

    /** P-13: "Atendió" no es "Confirmado", y sin confirmación el historial dice "Nadie confirmó". */
    @Test
    fun `el resultado distingue confirmado, atendio y nadie confirmo`() {
        assertEquals("Confirmado", evento.copy(resultado = ResultadoEvento.LLAMADA_ATENDIDA).textoResultado())
        assertEquals("Atendió", evento.copy(resultado = ResultadoEvento.ATENDIO_SIN_CONFIRMAR).textoResultado())
        assertEquals("Nadie confirmó", evento.copy(resultado = ResultadoEvento.NADIE_ATENDIO).textoResultado())
        assertEquals("Nadie confirmó", evento.copy(resultado = ResultadoEvento.EMERGENCIAS).textoResultado())
    }

    @Test
    fun `pedir ayuda no se muestra como una caida`() {
        assertEquals("Pediste ayuda", evento.copy(origen = OrigenAlerta.MANUAL).textoOrigen())
        assertEquals("Caída detectada (quieto)", evento.textoOrigen())
        assertEquals(
            "Caída detectada",
            evento.copy(actividadDetectada = Actividad.DESCONOCIDA).textoOrigen(),
        )
    }
}
