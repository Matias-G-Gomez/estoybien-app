package com.uade.estoybien.domain.repository

import kotlinx.coroutines.flow.Flow

/** P-54: si hay internet. Solo informativo: los avisos salen por SMS y llamada aunque no haya. */
interface ConectividadRepository {
    fun hayInternet(): Flow<Boolean>
}
