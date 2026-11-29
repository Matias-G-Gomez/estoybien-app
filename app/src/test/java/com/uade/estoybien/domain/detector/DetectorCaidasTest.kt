package com.uade.estoybien.domain.detector

import com.uade.estoybien.domain.model.Sensibilidad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P-70: la máquina de estados caída libre → impacto → inactividad (RF02), con datos simulados.
 * Las grabaciones reales de P-03 se prueban en [GrabacionesDetectorTest].
 */
class DetectorCaidasTest {

    private val media = UmbralesDetector.para(Sensibilidad.MEDIA)
    private val baja = UmbralesDetector.para(Sensibilidad.BAJA)
    private val alta = UmbralesDetector.para(Sensibilidad.ALTA)

    private fun simular() = SimuladorLecturas().reposo()

    private fun detectadas(simulador: SimuladorLecturas, umbrales: UmbralesDetector = media) =
        candidatos(simulador.lecturas, umbrales)

    // --- Secuencia completa ---

    @Test
    fun `caida libre impacto y quietud es un candidato`() {
        val candidato = detectadas(simular().caida(impactoG = 3f, giro = 10f)).single()

        assertEquals(3f, candidato.magnitudImpactoG, 0.01f)
        assertEquals(10f, candidato.rotacionMaximaRadS!!, 0.01f)
    }

    @Test
    fun `el impacto puede llegar un rato despues de la caida libre`() {
        val simulador = simular()
            .tramo(0.2f, 200)
            .tramo(1f, 500)
            .pico(3f)
            .tramo(1f, 2_200)

        assertEquals(1, detectadas(simulador).size)
    }

    @Test
    fun `la magnitud informada es el golpe mas fuerte despues del primero`() {
        val simulador = simular()
            .tramo(0.2f, 200)
            .pico(3f)
            .pico(4.5f)
            .tramo(1f, 2_200)

        assertEquals(4.5f, detectadas(simulador).single().magnitudImpactoG, 0.01f)
    }

    @Test
    fun `se avisa a los 2 s de quietud para abrir la alerta en menos de 3 s`() {
        val detector = DetectorCaidas(media)
        val lecturas = simular().tramo(0.2f, 200).pico(3f).tramo(1f, 2_200).lecturas
        val impactoMs = lecturas.first { it.magnitud > 2.5f * DetectorCaidas.GRAVEDAD }.timestampMs

        val disparo = lecturas.first { detector.procesar(it) != null }.timestampMs

        assertEquals(media.duracionInactividadMs, disparo - impactoMs)
    }

    // --- Secuencias incompletas ---

    @Test
    fun `una caida libre demasiado corta se ignora`() {
        val simulador = simular().tramo(0.2f, 40).pico(3f).tramo(1f, 2_200)

        assertTrue(detectadas(simulador).isEmpty())
    }

    @Test
    fun `un golpe sin caida libre previa se ignora`() {
        assertTrue(detectadas(simular().pico(5f).tramo(1f, 2_200)).isEmpty())
    }

    @Test
    fun `una caida libre sin impacto se ignora`() {
        assertTrue(detectadas(simular().tramo(0.2f, 200).tramo(1f, 3_000)).isEmpty())
    }

    @Test
    fun `un impacto fuera de la ventana se ignora`() {
        val simulador = simular()
            .tramo(0.2f, 200)
            .tramo(1f, 1_200)
            .pico(3f)
            .tramo(1f, 2_200)

        assertTrue(detectadas(simulador).isEmpty())
    }

    @Test
    fun `una quietud de menos de 2 s no alcanza`() {
        val simulador = simular().tramo(0.2f, 200).pico(3f).tramo(1f, 1_500).oscilar(0.5f, 1.8f, 7_000)

        assertTrue(detectadas(simulador).isEmpty())
    }

    @Test
    fun `si la persona se sigue moviendo despues del golpe se descarta`() {
        val simulador = simular().tramo(0.2f, 200).pico(3f).oscilar(0.5f, 1.8f, 7_000).tramo(1f, 3_000)

        assertTrue(detectadas(simulador).isEmpty())
    }

    @Test
    fun `moverse un rato y despues quedarse quieta sigue siendo una caida`() {
        val simulador = simular().tramo(0.2f, 200).pico(3f).oscilar(0.5f, 1.8f, 3_000).tramo(1f, 2_200)

        assertEquals(1, detectadas(simulador).size)
    }

    // --- Giroscopio ---

    @Test
    fun `con giroscopio y poco giro se descarta`() {
        assertTrue(detectadas(simular().caida(giro = 1f)).isEmpty())
    }

    @Test
    fun `sin giroscopio alcanza con la aceleracion`() {
        assertNull(detectadas(simular().caida(giro = null)).single().rotacionMaximaRadS)
    }

    @Test
    fun `el giro anterior a la caida no cuenta`() {
        val simulador = SimuladorLecturas()
            .tramo(1f, 500, giro = 8f)
            .caida(giro = 1f)

        assertTrue(detectadas(simulador).isEmpty())
    }

    @Test
    fun `el giro de una caida no se arrastra a la siguiente`() {
        val simulador = simular().caida(giro = 8f).reposo().caida(giro = 1f)

        assertEquals(8f, detectadas(simulador).single().rotacionMaximaRadS!!, 0.01f)
    }

    // --- Sensibilidad ---

    @Test
    fun `el impacto minimo depende de la sensibilidad`() {
        val suave = simular().caida(impactoG = 2.2f)
        val medio = simular().caida(impactoG = 2.7f)
        val fuerte = simular().caida(impactoG = 3.5f)

        assertEquals(1, detectadas(suave, alta).size)
        assertTrue(detectadas(suave, media).isEmpty())
        assertEquals(1, detectadas(medio, media).size)
        assertTrue(detectadas(medio, baja).isEmpty())
        assertEquals(1, detectadas(fuerte, baja).size)
    }

    @Test
    fun `el umbral de caida libre depende de la sensibilidad`() {
        val apenasLibre = simular().caida(libreG = 0.65f)

        assertEquals(1, detectadas(apenasLibre, alta).size)
        assertTrue(detectadas(apenasLibre, media).isEmpty())
    }

    @Test
    fun `el giro minimo depende de la sensibilidad`() {
        // Entre el mínimo de ALTA (4,5) y el de MEDIA (6): como sentarse de golpe en P-03 (4,2 rad/s).
        val pocoGiro = simular().caida(giro = 5f)

        assertEquals(1, detectadas(pocoGiro, alta).size)
        assertTrue(detectadas(pocoGiro, media).isEmpty())
    }

    // --- Movimientos cotidianos (simulados) ---

    @Test
    fun `caminar no es una caida`() {
        val caminar = SimuladorLecturas().oscilar(0.8f, 1.3f, 30_000)

        Sensibilidad.entries.forEach { sensibilidad ->
            assertTrue(sensibilidad.name, candidatos(caminar.lecturas, UmbralesDetector.para(sensibilidad)).isEmpty())
        }
    }

    @Test
    fun `sentarse de golpe sin caida libre no es una caida`() {
        val sentarse = simular().tramo(0.75f, 200, giro = 1f).pico(2.2f, giro = 1f).tramo(1f, 3_000, giro = 0f)

        Sensibilidad.entries.forEach { sensibilidad ->
            assertTrue(sensibilidad.name, candidatos(sentarse.lecturas, UmbralesDetector.para(sensibilidad)).isEmpty())
        }
    }

    @Test
    fun `sentarse muy fuerte se descarta por el poco giro`() {
        assertTrue(detectadas(simular().caida(libreG = 0.5f, libreMs = 120, giro = 1f)).isEmpty())
    }

    /** Caso real de P-03: caída libre de 194 ms y golpe de 7,2 g al tirarse en un sillón, pero solo 4,2 rad/s de giro. */
    @Test
    fun `tirarse en un sillon con golpe fuerte no es una caida`() {
        assertTrue(detectadas(simular().caida(libreG = 0.4f, libreMs = 200, impactoG = 7f, giro = 4.2f)).isEmpty())
    }

    @Test
    fun `el vaiven de un colectivo con pozos no es una caida`() {
        val colectivo = SimuladorLecturas()
        repeat(5) {
            colectivo.oscilar(0.8f, 1.25f, 5_000).pico(1.9f)
        }

        assertTrue(detectadas(colectivo).isEmpty())
    }

    // --- Dejar caer el celular ---

    /**
     * Comportamiento conocido (docs/LIMITACIONES.md): el detector no distingue un celular que cae
     * girando de una persona que se cae. Por eso existe la pantalla "¿Estás bien?".
     */
    @Test
    fun `el celular que cae girando dispara la alerta`() {
        assertNotNull(detectadas(simular().caida(giro = 8f)).singleOrNull())
    }

    /** Si cae plano no gira lo suficiente: la prueba de P-78 tiene que dejarlo caer dando vueltas. */
    @Test
    fun `el celular que cae plano se descarta por el poco giro`() {
        assertTrue(detectadas(simular().caida(giro = 0.5f)).isEmpty())
    }

    // --- Estado interno ---

    @Test
    fun `detecta dos caidas seguidas`() {
        assertEquals(2, detectadas(simular().caida().reposo().caida()).size)
    }

    @Test
    fun `reiniciar olvida la secuencia en curso`() {
        val detector = DetectorCaidas(media)
        simular().tramo(0.2f, 200).pico(3f).lecturas.forEach { detector.procesar(it) }

        detector.reiniciar()

        assertTrue(SimuladorLecturas().tramo(1f, 3_000).lecturas.mapNotNull(detector::procesar).isEmpty())
    }
}
