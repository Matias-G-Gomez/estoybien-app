package com.uade.estoybien.domain.alerta

/**
 * P-13 y P-02: cuándo se considera que un contacto "atendió" una llamada.
 *
 * Android no avisa si el otro atendió ni deja escuchar la llamada, así que no puede distinguir
 * a una persona de un contestador automático. Se usan dos datos que sí se conocen:
 * - [duracionSegundos]: cuánto estuvo conectada (del registro de llamadas).
 * - [totalSegundos]: desde que se marcó hasta que terminó. La diferencia es lo que sonó (timbre).
 *
 * Reglas:
 * - Conectada menos de [CONEXION_MINIMA_SEGUNDOS]: un rechazo o un corte. No atendió.
 * - Conectada casi sin sonar (menos de [TIMBRE_MINIMO_SEGUNDOS]): nadie llega a atender tan
 *   rápido; es el contestador de un celular **apagado** o sin señal. No atendió.
 * - Sonó [TOPE_TIMBRE_SEGUNDOS] o más: la app corta ahí. Lo que atienda después es el
 *   contestador por **no contestar**. No atendió.
 *
 * Limitación conocida: si el contacto **rechaza** la llamada y el contestador atiende enseguida,
 * se parece a alguien que atendió y cuenta como atendida (ver docs/LIMITACIONES.md).
 *
 * Es Kotlin puro, sin dependencias de Android, para poder probarlo sin dispositivo.
 */
object CriterioAtendio {
    const val CONEXION_MINIMA_SEGUNDOS = 3L
    const val TIMBRE_MINIMO_SEGUNDOS = 5L
    const val TOPE_TIMBRE_SEGUNDOS = 20L

    fun atendio(duracionSegundos: Long, totalSegundos: Long): Boolean {
        if (duracionSegundos < CONEXION_MINIMA_SEGUNDOS) return false
        val timbre = (totalSegundos - duracionSegundos).coerceAtLeast(0)
        return timbre >= TIMBRE_MINIMO_SEGUNDOS && timbre < TOPE_TIMBRE_SEGUNDOS
    }
}
