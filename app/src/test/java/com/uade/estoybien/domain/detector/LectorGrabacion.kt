package com.uade.estoybien.domain.detector

import com.uade.estoybien.domain.model.LecturaSensor
import com.uade.estoybien.domain.model.TipoSensor

/**
 * Lee el CSV que escribe el grabador de P-03 (`app/src/debug`):
 * `timestampMs,sensor,x,y,z`, con `sensor` = ACELEROMETRO o GIROSCOPIO.
 */
internal object LectorGrabacion {
    const val ENCABEZADO = "timestampMs,sensor,x,y,z"

    /** El detector en producción recibe 25 Hz (`SensoresRepositoryImpl`). */
    const val PERIODO_PRODUCCION_MS = 40L

    fun leer(lineas: List<String>): List<LecturaSensor> {
        require(lineas.firstOrNull() == ENCABEZADO) { "Falta el encabezado: $ENCABEZADO" }
        return lineas.drop(1)
            .filter { it.isNotBlank() }
            .map { linea ->
                val campos = linea.split(",")
                require(campos.size == 5) { "Línea inválida: $linea" }
                LecturaSensor(
                    tipo = TipoSensor.valueOf(campos[1]),
                    timestampMs = campos[0].toLong(),
                    x = campos[2].toFloat(),
                    y = campos[3].toFloat(),
                    z = campos[4].toFloat(),
                )
            }
            .sortedBy { it.timestampMs }
    }

    /**
     * Se graba más rápido que en producción para poder analizar el golpe, y se reduce a la
     * frecuencia real para probar lo mismo que vería la app: a 25 Hz un pico muy corto se puede perder.
     */
    fun aFrecuenciaDeProduccion(lecturas: List<LecturaSensor>): List<LecturaSensor> {
        val ultima = mutableMapOf<TipoSensor, Long>()
        return lecturas.filter { lectura ->
            val anterior = ultima[lectura.tipo]
            val pasa = anterior == null || lectura.timestampMs - anterior >= PERIODO_PRODUCCION_MS
            if (pasa) ultima[lectura.tipo] = lectura.timestampMs
            pasa
        }
    }
}
