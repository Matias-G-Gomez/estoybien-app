package com.uade.estoybien.domain.detector

import com.uade.estoybien.domain.model.LecturaSensor
import com.uade.estoybien.domain.model.TipoSensor
import kotlin.math.abs
import kotlin.math.max

/** Lo que encontró el detector; el caso de uso le agrega contexto (actividad, hora). */
data class CandidatoCaida(
    val magnitudImpactoG: Float,
    val rotacionMaximaRadS: Float?,
)

/**
 * Máquina de estados que busca la secuencia caída libre → impacto → inactividad (RF02).
 * Es Kotlin puro: se prueba con lecturas simuladas, sin celular.
 *
 * No es thread-safe: se alimenta desde un único Flow de lecturas.
 */
class DetectorCaidas(private val umbrales: UmbralesDetector) {

    private sealed interface Fase {
        data object Reposo : Fase
        data class CaidaLibre(val inicioMs: Long) : Fase
        data class EsperandoImpacto(val finCaidaLibreMs: Long) : Fase
        data class Inactividad(val impactoMs: Long, val magnitudG: Float, val quietoDesdeMs: Long) : Fase
    }

    private var fase: Fase = Fase.Reposo
    private var rotacionMaxima = 0f
    private var huboGiroscopio = false

    /** Procesa una lectura y devuelve un candidato cuando se completa la secuencia. */
    fun procesar(lectura: LecturaSensor): CandidatoCaida? {
        if (lectura.tipo == TipoSensor.GIROSCOPIO) {
            if (fase != Fase.Reposo) {
                huboGiroscopio = true
                rotacionMaxima = max(rotacionMaxima, lectura.magnitud)
            }
            return null
        }

        val g = lectura.magnitud / GRAVEDAD
        val t = lectura.timestampMs

        when (val actual = fase) {
            Fase.Reposo -> if (g < umbrales.caidaLibreG) {
                rotacionMaxima = 0f
                huboGiroscopio = false
                fase = Fase.CaidaLibre(t)
            }

            is Fase.CaidaLibre -> if (g >= umbrales.caidaLibreG) {
                val duracion = t - actual.inicioMs
                fase = when {
                    duracion < umbrales.duracionMinimaCaidaLibreMs -> Fase.Reposo
                    g >= umbrales.impactoG -> Fase.Inactividad(t, g, t)
                    else -> Fase.EsperandoImpacto(t)
                }
            }

            is Fase.EsperandoImpacto -> when {
                g >= umbrales.impactoG -> fase = Fase.Inactividad(t, g, t)
                t - actual.finCaidaLibreMs > umbrales.ventanaImpactoMs -> fase = Fase.Reposo
            }

            is Fase.Inactividad -> return evaluarInactividad(actual, g, t)
        }
        return null
    }

    fun reiniciar() {
        fase = Fase.Reposo
    }

    private fun evaluarInactividad(actual: Fase.Inactividad, g: Float, t: Long): CandidatoCaida? {
        val magnitud = max(actual.magnitudG, g)
        val quieto = abs(g - 1f) <= umbrales.toleranciaInactividadG
        val quietoDesde = if (quieto) actual.quietoDesdeMs else t

        if (t - actual.impactoMs > umbrales.esperaMaximaInactividadMs) {
            // Se siguió moviendo: probablemente se levantó o fue otro tipo de golpe.
            fase = Fase.Reposo
            return null
        }
        if (quieto && t - quietoDesde >= umbrales.duracionInactividadMs) {
            fase = Fase.Reposo
            if (huboGiroscopio && rotacionMaxima < umbrales.rotacionMinimaRadS) return null
            return CandidatoCaida(
                magnitudImpactoG = magnitud,
                rotacionMaximaRadS = if (huboGiroscopio) rotacionMaxima else null,
            )
        }
        fase = actual.copy(magnitudG = magnitud, quietoDesdeMs = quietoDesde)
        return null
    }

    companion object {
        const val GRAVEDAD = 9.80665f
    }
}
