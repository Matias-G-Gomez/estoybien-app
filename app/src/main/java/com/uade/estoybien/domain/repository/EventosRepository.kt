package com.uade.estoybien.domain.repository

import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.IntentoAviso
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.model.Ubicacion
import kotlinx.coroutines.flow.Flow

interface EventosRepository {
    /** Eventos con sus intentos de aviso, del más nuevo al más viejo. */
    val eventos: Flow<List<EventoCaida>>
    fun observarEvento(id: Long): Flow<EventoCaida?>
    suspend fun crearEvento(evento: EventoCaida): Long
    suspend fun actualizarResultado(eventoId: Long, resultado: ResultadoEvento)
    suspend fun actualizarUbicacion(eventoId: Long, ubicacion: Ubicacion)
    suspend fun registrarIntento(intento: IntentoAviso): Long
    suspend fun actualizarIntento(intentoId: Long, estado: EstadoAviso, reintentos: Int)
}
