package com.uade.estoybien.data.dispositivo

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.uade.estoybien.domain.repository.AlarmaRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hace perceptible la alerta por 3 vías (RNF07): alarma a volumen máximo en el canal de alarma
 * (suena aunque el teléfono esté en silencio), vibración y flash intermitente.
 */
@Singleton
class AlarmaRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : AlarmaRepository {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var reproductor: MediaPlayer? = null
    private var volumenAnterior: Int? = null
    private var parpadeo: Job? = null

    @Synchronized
    override fun iniciar(sonido: Boolean, flash: Boolean) {
        detener()
        if (sonido) iniciarSonido()
        iniciarVibracion()
        if (flash) iniciarFlash()
    }

    @Synchronized
    override fun detener() {
        reproductor?.run {
            runCatching { stop() }
            release()
        }
        reproductor = null
        volumenAnterior?.let { audioManager.setStreamVolume(AudioManager.STREAM_ALARM, it, 0) }
        volumenAnterior = null
        vibrador().cancel()
        parpadeo?.cancel()
        parpadeo = null
        camaraConFlash()?.let { id -> runCatching { cameraManager.setTorchMode(id, false) } }
    }

    private fun iniciarSonido() {
        try {
            volumenAnterior = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            audioManager.setStreamVolume(
                AudioManager.STREAM_ALARM,
                audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM),
                0,
            )
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            reproductor = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                setDataSource(context, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo reproducir la alarma", e)
        }
    }

    private fun iniciarVibracion() {
        val patron = longArrayOf(0, 800, 400)
        vibrador().vibrate(VibrationEffect.createWaveform(patron, 0))
    }

    private fun iniciarFlash() {
        val id = camaraConFlash() ?: return
        parpadeo = scope.launch {
            var encendido = false
            try {
                while (isActive) {
                    encendido = !encendido
                    cameraManager.setTorchMode(id, encendido)
                    delay(INTERVALO_FLASH_MS)
                }
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo usar el flash", e)
            }
        }
    }

    private fun camaraConFlash(): String? = runCatching {
        cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    private fun vibrador(): Vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    private companion object {
        const val TAG = "AlarmaRepository"
        const val INTERVALO_FLASH_MS = 500L
    }
}
