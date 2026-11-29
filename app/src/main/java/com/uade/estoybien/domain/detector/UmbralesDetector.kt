package com.uade.estoybien.domain.detector

import com.uade.estoybien.domain.model.Sensibilidad

/**
 * Umbrales del detector. Son empíricos: se calibran con pruebas en dispositivos reales.
 * Las aceleraciones se expresan en g (1 g = 9,81 m/s²).
 */
data class UmbralesDetector(
    /** Por debajo de este valor el teléfono está en caída libre. */
    val caidaLibreG: Float,
    val duracionMinimaCaidaLibreMs: Long,
    /** Pico mínimo que cuenta como impacto contra el piso. */
    val impactoG: Float,
    /** Tiempo máximo entre el fin de la caída libre y el impacto. */
    val ventanaImpactoMs: Long,
    /** Giro mínimo del cuerpo alrededor de la caída. Se ignora si el dispositivo no tiene giroscopio. */
    val rotacionMinimaRadS: Float,
    /** Margen alrededor de 1 g para considerar que el teléfono quedó quieto. */
    val toleranciaInactividadG: Float,
    val duracionInactividadMs: Long,
    /** Si después del impacto la persona se sigue moviendo más que esto, se descarta. */
    val esperaMaximaInactividadMs: Long,
) {
    companion object {
        fun para(sensibilidad: Sensibilidad): UmbralesDetector = when (sensibilidad) {
            Sensibilidad.BAJA -> MEDIA.copy(
                caidaLibreG = 0.5f,
                duracionMinimaCaidaLibreMs = 100,
                impactoG = 3.0f,
                rotacionMinimaRadS = 8.0f,
            )
            Sensibilidad.MEDIA -> MEDIA
            Sensibilidad.ALTA -> MEDIA.copy(
                caidaLibreG = 0.7f,
                duracionMinimaCaidaLibreMs = 60,
                impactoG = 2.0f,
                rotacionMinimaRadS = 4.5f,
            )
        }

        // La inactividad dura 2 s para abrir la pantalla de confirmación en menos de 3 s (RF02).
        // Giro mínimo calibrado con las grabaciones reales de P-03 (25/11): las caídas sobre el colchón
        // giraron entre 12,8 y 19,5 rad/s y sentarse de golpe en un sillón, hasta 4,2 rad/s.
        private val MEDIA = UmbralesDetector(
            caidaLibreG = 0.6f,
            duracionMinimaCaidaLibreMs = 80,
            impactoG = 2.5f,
            ventanaImpactoMs = 1_000,
            rotacionMinimaRadS = 6.0f,
            toleranciaInactividadG = 0.3f,
            duracionInactividadMs = 2_000,
            esperaMaximaInactividadMs = 6_000,
        )
    }
}
