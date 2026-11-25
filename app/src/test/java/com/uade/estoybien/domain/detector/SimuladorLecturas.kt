package com.uade.estoybien.domain.detector

import com.uade.estoybien.domain.model.LecturaSensor
import com.uade.estoybien.domain.model.TipoSensor

/**
 * Arma lecturas simuladas a 25 Hz, la frecuencia de `SensoresRepositoryImpl`.
 * Son datos sintéticos, no grabaciones: sirven para probar la lógica, no para calibrar umbrales (P-03).
 */
internal class SimuladorLecturas {
    private var t = 0L
    private val generadas = mutableListOf<LecturaSensor>()

    val lecturas: List<LecturaSensor> get() = generadas

    /** Acelerómetro en [g] durante [ms]. Si [giro] no es null, suma una lectura de giroscopio por muestra. */
    fun tramo(g: Float, ms: Long, giro: Float? = null) = apply {
        val fin = t + ms
        while (t < fin) {
            generadas += LecturaSensor(TipoSensor.ACELEROMETRO, t, 0f, 0f, g * DetectorCaidas.GRAVEDAD)
            if (giro != null) generadas += LecturaSensor(TipoSensor.GIROSCOPIO, t, 0f, giro, 0f)
            t += PERIODO_MS
        }
    }

    /** Una sola muestra: el golpe contra el piso, por ejemplo. */
    fun pico(g: Float, giro: Float? = null) = tramo(g, PERIODO_MS, giro)

    /** Alterna entre [bajo] y [alto] cada [mediaOndaMs]: el vaivén de caminar o de un colectivo. */
    fun oscilar(bajo: Float, alto: Float, ms: Long, mediaOndaMs: Long = 240) = apply {
        val fin = t + ms
        var usarBajo = true
        while (t < fin) {
            tramo(if (usarBajo) bajo else alto, mediaOndaMs)
            usarBajo = !usarBajo
        }
    }

    /** Persona quieta antes de que pase algo. */
    fun reposo(ms: Long = 500) = tramo(1f, ms)

    /** Caída libre, golpe y quietud. Los valores por defecto superan los umbrales de sensibilidad media. */
    fun caida(libreG: Float = 0.2f, libreMs: Long = 200, impactoG: Float = 3f, giro: Float? = 10f, quietoMs: Long = 2_200) = apply {
        tramo(libreG, libreMs, giro)
        pico(impactoG, giro)
        tramo(1f, quietoMs, giro?.let { 0f })
    }

    private companion object {
        const val PERIODO_MS = 40L
    }
}

/** Candidatos que encuentra un detector nuevo al procesar [lecturas]. */
internal fun candidatos(lecturas: List<LecturaSensor>, umbrales: UmbralesDetector): List<CandidatoCaida> {
    val detector = DetectorCaidas(umbrales)
    return lecturas.mapNotNull(detector::procesar)
}
