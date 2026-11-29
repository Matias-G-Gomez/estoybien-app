package com.uade.estoybien.domain.repository

import com.uade.estoybien.domain.model.Ajustes
import kotlinx.coroutines.flow.Flow

interface AjustesRepository {
    val ajustes: Flow<Ajustes>
    suspend fun actualizar(cambio: (Ajustes) -> Ajustes)
}
