package com.uade.estoybien

import android.app.Application
import com.uade.estoybien.presentation.servicio.Notificaciones
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class EstoyBienApp : Application() {

    @Inject lateinit var notificaciones: Notificaciones

    override fun onCreate() {
        super.onCreate()
        notificaciones.crearCanales()
    }
}
