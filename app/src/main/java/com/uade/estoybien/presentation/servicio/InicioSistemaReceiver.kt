package com.uade.estoybien.presentation.servicio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.uade.estoybien.di.AlcanceAplicacion
import com.uade.estoybien.domain.repository.AjustesRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** RNF01: al encender el teléfono (o actualizar la app) vuelve a iniciar el monitoreo si estaba activo. */
@AndroidEntryPoint
class InicioSistemaReceiver : BroadcastReceiver() {

    @Inject lateinit var ajustesRepository: AjustesRepository
    @Inject @AlcanceAplicacion lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pendiente = goAsync()
        scope.launch {
            try {
                if (ajustesRepository.ajustes.first().monitoreoActivo) {
                    MonitoreoService.iniciar(context, desdePrimerPlano = false)
                }
            } finally {
                pendiente.finish()
            }
        }
    }
}
