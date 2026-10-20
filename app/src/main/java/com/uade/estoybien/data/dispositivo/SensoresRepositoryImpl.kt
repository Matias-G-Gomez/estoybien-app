package com.uade.estoybien.data.dispositivo

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.uade.estoybien.domain.model.LecturaSensor
import com.uade.estoybien.domain.model.TipoSensor
import com.uade.estoybien.domain.repository.SensoresRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Envuelve SensorManager. Se prefieren los sensores "wake-up" con batching: el chip acumula
 * muestras y despierta a la CPU cada [LATENCIA_MAXIMA_US], lo que ahorra batería (RNF03/RNF04).
 */
@Singleton
class SensoresRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
) : SensoresRepository {

    private val sensorManager = context.getSystemService(SensorManager::class.java)

    private fun sensor(tipo: Int): Sensor? =
        sensorManager.getDefaultSensor(tipo, true) ?: sensorManager.getDefaultSensor(tipo)

    override fun acelerometroDisponible(): Boolean = sensor(Sensor.TYPE_ACCELEROMETER) != null

    override fun usaSensoresWakeUp(): Boolean =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER, true) != null

    override fun lecturas(): Flow<LecturaSensor> = callbackFlow {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(evento: SensorEvent) {
                val tipo = when (evento.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> TipoSensor.ACELEROMETRO
                    Sensor.TYPE_GYROSCOPE -> TipoSensor.GIROSCOPIO
                    else -> return
                }
                trySend(
                    LecturaSensor(
                        tipo = tipo,
                        timestampMs = evento.timestamp / 1_000_000,
                        x = evento.values[0],
                        y = evento.values[1],
                        z = evento.values[2],
                    ),
                )
            }

            override fun onAccuracyChanged(sensor: Sensor, precision: Int) = Unit
        }

        listOfNotNull(sensor(Sensor.TYPE_ACCELEROMETER), sensor(Sensor.TYPE_GYROSCOPE)).forEach {
            sensorManager.registerListener(listener, it, PERIODO_MUESTREO_US, LATENCIA_MAXIMA_US)
        }
        awaitClose { sensorManager.unregisterListener(listener) }
    }

    private companion object {
        /** 25 Hz: suficiente para distinguir una caída libre de ~300 ms. Calibrable. */
        const val PERIODO_MUESTREO_US = 40_000
        const val LATENCIA_MAXIMA_US = 500_000
    }
}
