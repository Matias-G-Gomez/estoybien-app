package com.uade.estoybien.grabador

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.uade.estoybien.presentation.theme.EstoyBienTheme
import com.uade.estoybien.presentation.theme.Medidas
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** El prefijo tiene que coincidir con los que espera `GrabacionesDetectorTest`. */
private enum class Movimiento(val prefijo: String, val etiqueta: String, val segundos: Int) {
    CAIDA("caida", "Caída sobre colchón", 20),
    SENTARSE("sentarse", "Sentarse de golpe", 20),
    CELULAR("celular", "Dejar caer el celular", 20),
    CAMINAR("caminar", "Caminar", 60),
    COLECTIVO("colectivo", "Colectivo", 300),
}

private sealed interface EstadoGrabador {
    data object Listo : EstadoGrabador
    data class Preparando(val segundos: Int) : EstadoGrabador
    data class Grabando(val segundos: Int) : EstadoGrabador
    data class Guardado(val archivo: String, val lecturas: Int) : EstadoGrabador
}

/**
 * P-03: graba acelerómetro y giroscopio a un CSV para calibrar el detector y usarlo en P-70.
 * Graba a 100 Hz (la app usa 25 Hz) para ver el golpe completo; el test lo reduce a la frecuencia real.
 * Vive en `src/debug`: no llega a la versión release.
 */
class GrabadorActivity : ComponentActivity(), SensorEventListener {

    private val sensores by lazy { getSystemService(SensorManager::class.java) }
    private val filas = StringBuilder()
    private var cantidad = 0
    private var grabacion: Job? = null

    private var movimiento by mutableStateOf(Movimiento.CAIDA)
    private var estado by mutableStateOf<EstadoGrabador>(EstadoGrabador.Listo)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Con la pantalla apagada, muchos teléfonos dejan de entregar lecturas.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            EstoyBienTheme {
                val alcance = rememberCoroutineScope()
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .safeDrawingPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(Medidas.Margen),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Grabar movimiento (P-03)", style = MaterialTheme.typography.headlineMedium)
                        val ocupado = estado is EstadoGrabador.Preparando || estado is EstadoGrabador.Grabando
                        Movimiento.entries.forEach { opcion ->
                            FilterChip(
                                selected = opcion == movimiento,
                                onClick = { movimiento = opcion },
                                enabled = !ocupado,
                                label = { Text("${opcion.etiqueta} (${opcion.segundos} s)") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Text(textoEstado(), style = MaterialTheme.typography.titleMedium)
                        if (ocupado) {
                            OutlinedButton(
                                onClick = { detener(alcance) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
                            ) { Text("Detener") }
                        } else {
                            Button(
                                onClick = { grabar(alcance) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
                            ) { Text("Grabar") }
                        }
                        Text(
                            "Cada archivo queda en ${carpeta().path}. La guía está en " +
                                "app/src/test/resources/grabaciones/README.md.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }

    private fun textoEstado(): String = when (val actual = estado) {
        EstadoGrabador.Listo -> "Listo para grabar."
        is EstadoGrabador.Preparando -> "Empieza en ${actual.segundos} s: guardá el celular."
        is EstadoGrabador.Grabando -> "Grabando… faltan ${actual.segundos} s."
        is EstadoGrabador.Guardado -> "Guardado: ${actual.archivo} (${actual.lecturas} lecturas)."
    }

    private fun grabar(alcance: CoroutineScope) {
        val elegido = movimiento
        grabacion = alcance.launch {
            for (segundos in SEGUNDOS_PARA_PREPARARSE downTo 1) {
                estado = EstadoGrabador.Preparando(segundos)
                delay(1_000)
            }
            filas.clear()
            cantidad = 0
            registrarSensores()
            vibrar(1)
            for (segundos in elegido.segundos downTo 1) {
                estado = EstadoGrabador.Grabando(segundos)
                delay(1_000)
            }
            guardar(elegido)
        }
    }

    private fun detener(alcance: CoroutineScope) {
        val estabaGrabando = estado is EstadoGrabador.Grabando
        val elegido = movimiento
        grabacion?.cancel()
        if (estabaGrabando) alcance.launch { guardar(elegido) } else estado = EstadoGrabador.Listo
    }

    private suspend fun guardar(elegido: Movimiento) {
        sensores.unregisterListener(this)
        vibrar(2)
        val contenido = filas.toString()
        val nombre = "${elegido.prefijo}_${LocalDateTime.now().format(FORMATO_FECHA)}.csv"
        withContext(Dispatchers.IO) { File(carpeta(), nombre).writeText(ENCABEZADO + "\n" + contenido) }
        estado = EstadoGrabador.Guardado(nombre, cantidad)
    }

    private fun carpeta(): File = checkNotNull(getExternalFilesDir("grabaciones"))

    private fun registrarSensores() {
        listOf(Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GYROSCOPE).forEach { tipo ->
            val sensor = sensores.getDefaultSensor(tipo, true) ?: sensores.getDefaultSensor(tipo)
            if (sensor != null) sensores.registerListener(this, sensor, PERIODO_MUESTREO_US)
        }
    }

    override fun onSensorChanged(evento: SensorEvent) {
        val tipo = if (evento.sensor.type == Sensor.TYPE_ACCELEROMETER) "ACELEROMETRO" else "GIROSCOPIO"
        filas.append(evento.timestamp / 1_000_000).append(',').append(tipo).append(',')
            .append(evento.values[0]).append(',').append(evento.values[1]).append(',').append(evento.values[2]).append('\n')
        cantidad++
    }

    override fun onAccuracyChanged(sensor: Sensor, precision: Int) = Unit

    override fun onDestroy() {
        sensores.unregisterListener(this)
        super.onDestroy()
    }

    /** Avisa sin mirar la pantalla, con el celular ya en el bolsillo. */
    @Suppress("DEPRECATION")
    private suspend fun vibrar(veces: Int) {
        val vibrador = getSystemService(Vibrator::class.java)
        repeat(veces) {
            vibrador.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
            delay(500)
        }
    }

    private companion object {
        const val ENCABEZADO = "timestampMs,sensor,x,y,z"
        const val SEGUNDOS_PARA_PREPARARSE = 5
        const val PERIODO_MUESTREO_US = 10_000
        val FORMATO_FECHA: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
    }
}
