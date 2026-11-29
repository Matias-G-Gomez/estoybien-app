package com.uade.estoybien.data.dispositivo

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.uade.estoybien.domain.repository.ConectividadRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Avisa si el teléfono tiene internet (banner de Inicio, P-54).
 *
 * Es solo informativo: ningún aviso de la app depende de internet. Los SMS y las llamadas van
 * por la red celular y el GPS funciona sin datos. Por eso, ante la duda, devuelve `true` y no
 * muestra el banner.
 */
@Singleton
class ConectividadRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : ConectividadRepository {

    private val conectividad get() = context.getSystemService(ConnectivityManager::class.java)

    override fun hayInternet(): Flow<Boolean> = callbackFlow {
        val gestor = conectividad
        if (gestor == null) {
            send(true)
            awaitClose { }
            return@callbackFlow
        }
        send(tieneInternet(gestor.getNetworkCapabilities(gestor.activeNetwork)))

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(red: Network, capacidades: NetworkCapabilities) {
                trySend(tieneInternet(capacidades))
            }

            override fun onLost(red: Network) {
                trySend(false)
            }
        }
        val registrado = try {
            gestor.registerDefaultNetworkCallback(callback)
            true
        } catch (e: SecurityException) {
            // Sin ACCESS_NETWORK_STATE: queda la lectura inicial.
            false
        }
        awaitClose { if (registrado) gestor.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()

    private fun tieneInternet(capacidades: NetworkCapabilities?): Boolean =
        capacidades?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}
