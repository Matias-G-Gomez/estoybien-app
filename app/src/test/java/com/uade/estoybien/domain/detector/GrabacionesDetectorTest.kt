package com.uade.estoybien.domain.detector

import com.uade.estoybien.domain.model.Sensibilidad
import com.uade.estoybien.domain.model.TipoSensor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * P-70: el detector con los movimientos reales de P-03, en `src/test/resources/grabaciones`.
 *
 * El nombre del archivo dice qué se espera (`caida_…csv`, `caminar_…csv`). Sin grabaciones de un tipo,
 * su test figura como **ignorado**, no como aprobado: no da por probado algo que no se midió.
 */
class GrabacionesDetectorTest {

    private val umbrales = UmbralesDetector.para(Sensibilidad.MEDIA)

    private val carpeta: File = checkNotNull(javaClass.classLoader?.getResource("grabaciones/README.md")) {
        "No se encontró src/test/resources/grabaciones"
    }.let { File(it.toURI()).parentFile }

    private fun archivos(prefijo: String): List<File> {
        val encontrados = carpeta.listFiles { archivo -> archivo.name.startsWith("${prefijo}_") && archivo.extension == "csv" }
            .orEmpty()
            .sortedBy { it.name }
        assumeTrue("Sin grabaciones de $prefijo (P-03)", encontrados.isNotEmpty())
        return encontrados
    }

    /** Candidatos a la frecuencia real, con los extremos para calibrar los umbrales al correr el test. */
    private fun analizar(archivo: File): Int {
        val todas = LectorGrabacion.leer(archivo.readLines())
        val lecturas = LectorGrabacion.aFrecuenciaDeProduccion(todas)
        val cantidad = candidatos(lecturas, umbrales).size

        val acelerometro = todas.filter { it.tipo == TipoSensor.ACELEROMETRO }.map { it.magnitud / DetectorCaidas.GRAVEDAD }
        val giro = todas.filter { it.tipo == TipoSensor.GIROSCOPIO }.maxOfOrNull { it.magnitud }
        println("${archivo.name}: candidatos=$cantidad minG=${acelerometro.minOrNull()} maxG=${acelerometro.maxOrNull()} maxGiro=$giro")
        return cantidad
    }

    @Test
    fun `las caidas sobre el colchon se detectan`() {
        archivos("caida").forEach { assertTrue(it.name, analizar(it) >= 1) }
    }

    @Test
    fun `sentarse de golpe no dispara la alerta`() {
        archivos("sentarse").forEach { assertEquals(it.name, 0, analizar(it)) }
    }

    @Test
    fun `caminar no dispara la alerta`() {
        archivos("caminar").forEach { assertEquals(it.name, 0, analizar(it)) }
    }

    /**
     * Prueba el peor caso: que Activity Recognition todavía no haya informado que va en un vehículo.
     * Trabajo futuro: el colectivo no se grabó en esta entrega. El test queda listo y se ignora solo
     * mientras no haya archivos `colectivo_*.csv`; cuando se agreguen, corre sin tocar nada.
     */
    @Test
    fun `el colectivo no dispara la alerta`() {
        archivos("colectivo").forEach { assertEquals(it.name, 0, analizar(it)) }
    }

    /** Sin resultado esperado: depende de cómo gire al caer. Se informa para decidir con datos. */
    @Test
    fun `dejar caer el celular se informa`() {
        archivos("celular").forEach { analizar(it) }
    }

    @Test
    fun `no hay archivos con un nombre desconocido`() {
        val conocidos = setOf("caida", "sentarse", "caminar", "colectivo", "celular")
        val desconocidos = carpeta.listFiles { archivo -> archivo.extension == "csv" }.orEmpty()
            .filter { it.name.substringBefore('_') !in conocidos }

        assertTrue("Sin resultado esperado: $desconocidos", desconocidos.isEmpty())
    }
}
