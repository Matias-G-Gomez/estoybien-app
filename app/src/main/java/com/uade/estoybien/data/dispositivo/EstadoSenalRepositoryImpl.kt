package com.uade.estoybien.data.dispositivo

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.telephony.ServiceState
import android.telephony.TelephonyManager
import com.uade.estoybien.domain.model.EstadoSenal
import com.uade.estoybien.domain.repository.EstadoSenalRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lee el estado del servicio celular en el momento en que se pide.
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

    @SuppressLint("MissingPermission")
    override suspend fun estadoActual(): EstadoSenal {
        if (!Permisos.concedido(context, Manifest.permission.READ_PHONE_STATE)) return EstadoSenal.CON_SERVICIO
        val servicio = try {
            context.getSystemService(TelephonyManager::class.java).serviceState
        } catch (e: SecurityException) {
            null
        } ?: return EstadoSenal.CON_SERVICIO

        return when (servicio.state) {
            ServiceState.STATE_IN_SERVICE -> EstadoSenal.CON_SERVICIO
            ServiceState.STATE_EMERGENCY_ONLY, ServiceState.STATE_OUT_OF_SERVICE -> EstadoSenal.SOLO_EMERGENCIAS
            ServiceState.STATE_POWER_OFF -> EstadoSenal.SIN_SERVICIO
            else -> EstadoSenal.CON_SERVICIO
        }
    }
}
