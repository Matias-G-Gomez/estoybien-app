package com.uade.estoybien

import android.app.Application
import com.uade.estoybien.presentation.alerta.AlertaAlFrente
import com.uade.estoybien.presentation.servicio.Notificaciones
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class EstoyBienApp : Application() {

    @Inject lateinit var notificaciones: Notificaciones

    @Inject lateinit var alertaAlFrente: AlertaAlFrente

    override fun onCreate() {
        super.onCreate()
        notificaciones.crearCanales()
        // Durante las llamadas de la cascada, la alerta vuelve a quedar adelante.
        alertaAlFrente.iniciar()
    }
}
