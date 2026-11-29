package com.uade.estoybien.domain.repository

import com.uade.estoybien.domain.model.EstadoSenal
import kotlinx.coroutines.flow.Flow

/** Estado de la red celular para decidir el siguiente paso de la escalada. */
interface EstadoSenalRepository {
    suspend fun estadoActual(): EstadoSenal
    /** P-31: el estado actual y cada cambio mientras haya un colector activo. */
    fun observarEstado(): Flow<EstadoSenal>
}
