package com.uade.estoybien.data.repository

import com.uade.estoybien.data.local.PerfilDao
import com.uade.estoybien.data.local.aDominio
import com.uade.estoybien.data.local.aEntidad
import com.uade.estoybien.domain.model.Perfil
import com.uade.estoybien.domain.repository.PerfilRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PerfilRepositoryImpl @Inject constructor(
    private val dao: PerfilDao,
) : PerfilRepository {
    override val perfil: Flow<Perfil?> = dao.observar().map { it?.aDominio() }

    override suspend fun guardar(perfil: Perfil) = dao.guardar(perfil.aEntidad())
}
