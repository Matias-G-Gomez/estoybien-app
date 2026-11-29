package com.uade.estoybien.domain.repository

import com.uade.estoybien.domain.model.Actividad
import kotlinx.coroutines.flow.StateFlow

interface ActividadRepository {
    /** Último estado informado por Activity Recognition; solo se guarda en memoria. */
    val actividadActual: StateFlow<Actividad>
    suspend fun iniciar()
    fun detener()
}
