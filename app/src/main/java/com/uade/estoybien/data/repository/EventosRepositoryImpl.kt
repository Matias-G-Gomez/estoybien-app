package com.uade.estoybien.data.repository

import com.uade.estoybien.data.local.EventoDao
import com.uade.estoybien.data.local.aDominio
import com.uade.estoybien.data.local.aEntidad
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.IntentoAviso
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.model.Ubicacion
import com.uade.estoybien.domain.repository.EventosRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EventosRepositoryImpl @Inject constructor(
    private val dao: EventoDao,
) : EventosRepository {
    override val eventos: Flow<List<EventoCaida>> =
        dao.observarConIntentos().map { lista -> lista.map { it.aDominio() } }

    override fun observarEvento(id: Long): Flow<EventoCaida?> =
        dao.observarConIntentosPorId(id).map { it?.aDominio() }

    override suspend fun crearEvento(evento: EventoCaida): Long = dao.insertar(evento.aEntidad())

    override suspend fun actualizarResultado(eventoId: Long, resultado: ResultadoEvento) =
        dao.actualizarResultado(eventoId, resultado)

    override suspend fun actualizarUbicacion(eventoId: Long, ubicacion: Ubicacion) =
        dao.actualizarUbicacion(eventoId, ubicacion.latitud, ubicacion.longitud, ubicacion.precisionMetros)

    override suspend fun registrarIntento(intento: IntentoAviso): Long = dao.insertarIntento(intento.aEntidad())

    override suspend fun actualizarIntento(intentoId: Long, estado: EstadoAviso, reintentos: Int) =
        dao.actualizarIntento(intentoId, estado, reintentos)
}
