package com.uade.estoybien.domain.repository

import com.uade.estoybien.domain.model.Perfil
import kotlinx.coroutines.flow.Flow

interface PerfilRepository {
    val perfil: Flow<Perfil?>
    suspend fun guardar(perfil: Perfil)
}
