package com.uade.estoybien.domain.model

import java.time.Instant
import java.util.Locale
import kotlin.math.sqrt

enum class TipoSensor { ACELEROMETRO, GIROSCOPIO }

/**
 * Una muestra de un sensor de movimiento.
 * Acelerómetro en m/s², giroscopio en rad/s. [timestampMs] es relativo al arranque del dispositivo.
 */
data class LecturaSensor(
    val tipo: TipoSensor,
    val timestampMs: Long,
    val x: Float,
    val y: Float,
    val z: Float,
) {
    val magnitud: Float get() = sqrt(x * x + y * y + z * z)
}

/** Contexto de actividad que informa Activity Recognition. No detecta caídas, solo da contexto. */
enum class Actividad {
    QUIETO,
    A_PIE,
    EN_BICICLETA,
    EN_VEHICULO,
    DESCONOCIDA;

    /** En un vehículo, los picos de aceleración de una frenada no se consideran caídas (RF02). */
    val descartaCaidas: Boolean get() = this == EN_VEHICULO
}

/** Resultado del detector que dispara la pantalla "¿Te caíste?". */
data class PosibleCaida(
    val detectadaEn: Instant,
    val magnitudImpactoG: Float,
    val actividad: Actividad,
    /** true cuando la dispara "Probar alerta": no se avisa a nadie y queda en el historial como prueba (P-20). */
    val esPrueba: Boolean = false,
    /** Quién la inició: el detector o la persona con "Pedir ayuda" (P-16). */
    val origen: OrigenAlerta = OrigenAlerta.AUTOMATICA,
)

data class Ubicacion(
    val latitud: Double,
    val longitud: Double,
    val precisionMetros: Float? = null,
) {
    /** Link de Google Maps. Usa punto decimal siempre, sin importar el idioma del teléfono. */
    val linkMapa: String
        get() = String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", latitud, longitud)
}
