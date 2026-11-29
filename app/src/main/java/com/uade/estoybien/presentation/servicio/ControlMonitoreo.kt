package com.uade.estoybien.presentation.servicio

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Permite a los ViewModels iniciar o detener el servicio sin depender de un Context. */
@Singleton
class ControlMonitoreo @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** Se llama con la app visible, así el servicio puede incluir el tipo "location". */
    fun iniciar() = MonitoreoService.iniciar(context, desdePrimerPlano = true)

    fun detener() = MonitoreoService.detener(context)
}
