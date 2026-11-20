package com.uade.estoybien.domain.detector

import com.uade.estoybien.domain.model.TipoSensor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LectorGrabacionTest {

    @Test
    fun `lee el formato del grabador y ordena por tiempo`() {
        val lecturas = LectorGrabacion.leer(
            listOf(
                LectorGrabacion.ENCABEZADO,
                "20,GIROSCOPIO,0.1,0.2,0.3",
                "10,ACELEROMETRO,0.0,0.0,9.8",
                "",
            ),
        )

        assertEquals(listOf(10L, 20L), lecturas.map { it.timestampMs })
        assertEquals(TipoSensor.ACELEROMETRO, lecturas[0].tipo)
        assertEquals(9.8f, lecturas[0].z, 0.001f)
    }

    @Test
    fun `sin encabezado o con lineas rotas falla en lugar de ignorar datos`() {
        assertThrows(IllegalArgumentException::class.java) { LectorGrabacion.leer(listOf("10,ACELEROMETRO,0,0,9.8")) }
        assertThrows(IllegalArgumentException::class.java) { LectorGrabacion.leer(listOf(LectorGrabacion.ENCABEZADO, "10,ACELEROMETRO")) }
    }

    @Test
    fun `reduce cada sensor a 25 Hz por separado`() {
        val lineas = listOf(LectorGrabacion.ENCABEZADO) +
            (0L until 100L step 10L).flatMap { t -> listOf("$t,ACELEROMETRO,0,0,1", "$t,GIROSCOPIO,0,0,1") }

        val reducidas = LectorGrabacion.aFrecuenciaDeProduccion(LectorGrabacion.leer(lineas))

        assertEquals(listOf(0L, 40L, 80L), reducidas.filter { it.tipo == TipoSensor.ACELEROMETRO }.map { it.timestampMs })
        assertEquals(listOf(0L, 40L, 80L), reducidas.filter { it.tipo == TipoSensor.GIROSCOPIO }.map { it.timestampMs })
    }
}
