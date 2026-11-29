package com.uade.estoybien.data.dispositivo

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.google.android.gms.location.ActivityRecognition
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionRequest
import com.google.android.gms.location.ActivityTransitionResult
import com.google.android.gms.location.DetectedActivity
import com.uade.estoybien.comun.Permisos
import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.repository.ActividadRepository
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Activity Recognition Transition API: el sistema avisa solo cuando cambia la actividad,
 * con bajo consumo. El último estado se guarda en memoria.
 */
@Singleton
class ActividadRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : ActividadRepository {

    private val _actividadActual = MutableStateFlow(Actividad.DESCONOCIDA)
    override val actividadActual: StateFlow<Actividad> = _actividadActual.asStateFlow()

    private val cliente by lazy { ActivityRecognition.getClient(context) }

    private val pendingIntent: PendingIntent by lazy {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            // Play Services completa el Intent con el resultado, por eso debe ser mutable.
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
        PendingIntent.getBroadcast(context, 0, Intent(context, ActividadReceiver::class.java), flags)
    }

    @SuppressLint("MissingPermission")
    override suspend fun iniciar() {
        if (!Permisos.concedido(context, Manifest.permission.ACTIVITY_RECOGNITION)) return
        val transiciones = ACTIVIDADES.flatMap { tipo ->
            listOf(ActivityTransition.ACTIVITY_TRANSITION_ENTER, ActivityTransition.ACTIVITY_TRANSITION_EXIT).map {
                ActivityTransition.Builder().setActivityType(tipo).setActivityTransition(it).build()
            }
        }
        try {
            cliente.requestActivityTransitionUpdates(ActivityTransitionRequest(transiciones), pendingIntent).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo iniciar Activity Recognition", e)
        }
    }

    @SuppressLint("MissingPermission")
    override fun detener() {
        if (!Permisos.concedido(context, Manifest.permission.ACTIVITY_RECOGNITION)) return
        cliente.removeActivityTransitionUpdates(pendingIntent)
        _actividadActual.value = Actividad.DESCONOCIDA
    }

    internal fun procesar(resultado: ActivityTransitionResult) {
        val ultima = resultado.transitionEvents.lastOrNull() ?: return
        _actividadActual.value = if (ultima.transitionType == ActivityTransition.ACTIVITY_TRANSITION_ENTER) {
            when (ultima.activityType) {
                DetectedActivity.IN_VEHICLE -> Actividad.EN_VEHICULO
                DetectedActivity.ON_BICYCLE -> Actividad.EN_BICICLETA
                DetectedActivity.STILL -> Actividad.QUIETO
                else -> Actividad.A_PIE
            }
        } else {
            Actividad.DESCONOCIDA
        }
    }

    private companion object {
        const val TAG = "ActividadRepository"
        val ACTIVIDADES = listOf(
            DetectedActivity.IN_VEHICLE,
            DetectedActivity.ON_BICYCLE,
            DetectedActivity.STILL,
            DetectedActivity.WALKING,
            DetectedActivity.RUNNING,
        )
    }
}

/** Recibe las transiciones de actividad que envía Google Play Services. */
@AndroidEntryPoint
class ActividadReceiver : BroadcastReceiver() {
    @Inject lateinit var repositorio: ActividadRepositoryImpl

    override fun onReceive(context: Context, intent: Intent) {
        if (ActivityTransitionResult.hasResult(intent)) {
            ActivityTransitionResult.extractResult(intent)?.let(repositorio::procesar)
        }
    }
}
