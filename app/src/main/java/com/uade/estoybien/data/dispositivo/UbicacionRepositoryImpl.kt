package com.uade.estoybien.data.dispositivo

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.uade.estoybien.comun.Permisos
import com.uade.estoybien.domain.model.Ubicacion
import com.uade.estoybien.domain.repository.UbicacionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fused Location Provider: combina GPS, Wi-Fi y red celular; el GPS funciona sin datos.
 * Solo se pide al disparar una alerta, nunca de forma continua (RNF04).
 */
@Singleton
class UbicacionRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : UbicacionRepository {

    private val cliente by lazy { LocationServices.getFusedLocationProviderClient(context) }

    @SuppressLint("MissingPermission")
    override suspend fun obtenerUbicacionActual(): Ubicacion? {
        val fina = Permisos.concedido(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val aproximada = Permisos.concedido(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (!fina && !aproximada) return null

        val pedido = CurrentLocationRequest.Builder()
            .setPriority(if (fina) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY)
            .setMaxUpdateAgeMillis(EDAD_MAXIMA_MS)
            .setDurationMillis(DURACION_MAXIMA_MS)
            .build()
        val cancelacion = CancellationTokenSource()
        return try {
            val ubicacion = cliente.getCurrentLocation(pedido, cancelacion.token).await(cancelacion)
                ?: cliente.lastLocation.await()
            ubicacion?.let {
                Ubicacion(it.latitude, it.longitude, if (it.hasAccuracy()) it.accuracy else null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("UbicacionRepository", "No se pudo obtener la ubicación", e)
            null
        }
    }

    private companion object {
        const val EDAD_MAXIMA_MS = 60_000L
        /** Igual que `TIMEOUT_SEGUIMIENTO_MS` (P-36): un GPS sin datos puede tardar más de 10 s. */
        const val DURACION_MAXIMA_MS = 120_000L
    }
}
