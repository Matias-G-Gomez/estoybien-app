package com.uade.estoybien.data.dispositivo

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.telephony.PhoneStateListener
import android.telephony.ServiceState
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.uade.estoybien.comun.Permisos
import com.uade.estoybien.domain.model.EstadoSenal
import com.uade.estoybien.domain.repository.EstadoSenalRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lee el estado del servicio celular en el momento en que se pide o lo escucha mientras dura la alerta.
 *
 * Ante la duda devuelve [EstadoSenal.CON_SERVICIO]: es preferible intentar un SMS o una llamada
 * que no sale a saltear un aviso que sí podía salir.
 *
 * Muchos teléfonos informan "solo emergencias" como `STATE_OUT_OF_SERVICE`, así que también se
 * trata como [EstadoSenal.SOLO_EMERGENCIAS]: en el peor caso se abre el marcador y no sale.
 * Solo el modo avión (`STATE_POWER_OFF`) cuenta como [EstadoSenal.SIN_SERVICIO]. Validar en P-01.
 */
@Singleton
class EstadoSenalRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : EstadoSenalRepository {

    private val telefonia get() = context.getSystemService(TelephonyManager::class.java)

    @SuppressLint("MissingPermission")
    override suspend fun estadoActual(): EstadoSenal {
        if (!Permisos.concedido(context, Manifest.permission.READ_PHONE_STATE)) return EstadoSenal.CON_SERVICIO
        val servicio = try {
            telefonia.serviceState
        } catch (e: SecurityException) {
            null
        } ?: return EstadoSenal.CON_SERVICIO

        return aEstadoSenal(servicio)
    }

    override fun observarEstado(): Flow<EstadoSenal> = callbackFlow {
        send(estadoActual())
        val dejarDeEscuchar = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                escucharDesdeAndroid12 { trySend(aEstadoSenal(it)) }
            } else {
                escucharHastaAndroid11 { trySend(aEstadoSenal(it)) }
            }
        } catch (e: SecurityException) {
            // Algunos fabricantes piden más permisos: queda la lectura inicial.
            null
        }
        awaitClose { dejarDeEscuchar?.invoke() }
    }.distinctUntilChanged().flowOn(Dispatchers.Main)

    @RequiresApi(Build.VERSION_CODES.S)
    private fun escucharDesdeAndroid12(alCambiar: (ServiceState) -> Unit): () -> Unit {
        val callback = object : TelephonyCallback(), TelephonyCallback.ServiceStateListener {
            override fun onServiceStateChanged(servicio: ServiceState) = alCambiar(servicio)
        }
        telefonia.registerTelephonyCallback(ContextCompat.getMainExecutor(context), callback)
        return { telefonia.unregisterTelephonyCallback(callback) }
    }

    @Suppress("DEPRECATION")
    private fun escucharHastaAndroid11(alCambiar: (ServiceState) -> Unit): () -> Unit {
        val listener = object : PhoneStateListener() {
            @Deprecated("Solo se usa hasta Android 11")
            override fun onServiceStateChanged(servicio: ServiceState) = alCambiar(servicio)
        }
        telefonia.listen(listener, PhoneStateListener.LISTEN_SERVICE_STATE)
        return { telefonia.listen(listener, PhoneStateListener.LISTEN_NONE) }
    }

    private fun aEstadoSenal(servicio: ServiceState): EstadoSenal = when (servicio.state) {
        ServiceState.STATE_IN_SERVICE -> EstadoSenal.CON_SERVICIO
        ServiceState.STATE_EMERGENCY_ONLY, ServiceState.STATE_OUT_OF_SERVICE -> EstadoSenal.SOLO_EMERGENCIAS
        ServiceState.STATE_POWER_OFF -> EstadoSenal.SIN_SERVICIO
        else -> EstadoSenal.CON_SERVICIO
    }
}
