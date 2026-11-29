package com.uade.estoybien.presentation.servicio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.uade.estoybien.data.dispositivo.Permisos
import com.uade.estoybien.domain.alerta.CoordinadorAlerta
import com.uade.estoybien.domain.repository.ActividadRepository
import com.uade.estoybien.domain.repository.SensoresRepository
import com.uade.estoybien.domain.usecase.DetectarCaidaUseCase
import com.uade.estoybien.presentation.alerta.AlertaActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Servicio en primer plano que mantiene la detección activa con la app cerrada y la pantalla
 * bloqueada (RF02, RNF01). No tiene lógica propia: ejecuta DetectarCaida y, si hay una posible
 * caída, inicia la alerta y abre "¿Te caíste?".
 */
@AndroidEntryPoint
class MonitoreoService : LifecycleService() {

    @Inject lateinit var detectarCaida: DetectarCaidaUseCase
    @Inject lateinit var coordinador: CoordinadorAlerta
    @Inject lateinit var actividadRepository: ActividadRepository
    @Inject lateinit var sensoresRepository: SensoresRepository
    @Inject lateinit var notificaciones: Notificaciones

    private var deteccion: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACCION_DETENER) {
            stopSelf()
            return START_NOT_STICKY
        }

        pasarAPrimerPlano(desdePrimerPlano = intent?.getBooleanExtra(EXTRA_DESDE_PRIMER_PLANO, false) == true)
        if (deteccion == null) iniciarDeteccion()
        return START_STICKY
    }

    private fun iniciarDeteccion() {
        if (!sensoresRepository.usaSensoresWakeUp()) mantenerCpuDespierta()
        lifecycleScope.launch { actividadRepository.iniciar() }
        deteccion = lifecycleScope.launch {
            detectarCaida().collect { caida ->
                if (coordinador.iniciar(caida)) abrirAlerta()
            }
        }
    }

    private fun abrirAlerta() {
        // Con el celular bloqueado la abre la notificación de pantalla completa.
        notificaciones.mostrarAlerta()
        // Con el celular en uso, se abre encima de la app que esté abierta (si hay permiso).
        AperturaSobreOtrasApps.abrir(
            this,
            Intent(this, AlertaActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /**
     * Tipo "health" siempre. Se suma "location" solo si hay permiso y el servicio se inició
     * con la app visible: Android 14 no permite iniciarlo desde segundo plano (por ejemplo, al encender).
     */
    private fun pasarAPrimerPlano(desdePrimerPlano: Boolean) {
        val notificacion = notificaciones.monitoreo()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            startForeground(Notificaciones.ID_MONITOREO, notificacion)
            return
        }
        val conUbicacion = desdePrimerPlano &&
            Permisos.concedido(this, Manifest.permission.ACCESS_FINE_LOCATION)
        val salud = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH
        } else {
            0
        }
        val tipos = salud or (if (conUbicacion) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0)
        try {
            ServiceCompat.startForeground(this, Notificaciones.ID_MONITOREO, notificacion, tipos)
        } catch (e: RuntimeException) {
            Log.w(TAG, "No se pudo iniciar con ubicación; se sigue solo con detección", e)
            ServiceCompat.startForeground(this, Notificaciones.ID_MONITOREO, notificacion, salud)
        }
    }

    @SuppressLint("WakelockTimeout")
    private fun mantenerCpuDespierta() {
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "EstoyBien:monitoreo")
            .apply { acquire() }
    }

    override fun onDestroy() {
        deteccion?.cancel()
        actividadRepository.detener()
        wakeLock?.takeIf { it.isHeld }?.release()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "MonitoreoService"
        private const val ACCION_DETENER = "com.uade.estoybien.DETENER_MONITOREO"
        private const val EXTRA_DESDE_PRIMER_PLANO = "desdePrimerPlano"

        fun iniciar(context: Context, desdePrimerPlano: Boolean) {
            val intent = Intent(context, MonitoreoService::class.java)
                .putExtra(EXTRA_DESDE_PRIMER_PLANO, desdePrimerPlano)
            ContextCompat.startForegroundService(context, intent)
        }

        fun detener(context: Context) {
            context.stopService(Intent(context, MonitoreoService::class.java))
        }
    }
}
