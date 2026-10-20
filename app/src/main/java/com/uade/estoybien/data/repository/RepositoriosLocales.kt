package com.uade.estoybien.data.repository

import com.uade.estoybien.data.local.ContactoDao
import com.uade.estoybien.data.local.EventoDao
import com.uade.estoybien.data.local.PerfilDao
import com.uade.estoybien.data.local.aDominio
import com.uade.estoybien.data.local.aEntidad
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.IntentoAviso
import com.uade.estoybien.domain.model.Perfil
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.model.Ubicacion
import com.uade.estoybien.domain.repository.ContactosRepository
import com.uade.estoybien.domain.repository.EventosRepository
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

@Singleton
class ContactosRepositoryImpl @Inject constructor(
    private val dao: ContactoDao,
) : ContactosRepository {
    override val contactos: Flow<List<ContactoEmergencia>> =
        dao.observar().map { lista -> lista.map { it.aDominio() } }

    override suspend fun obtenerContactos() = dao.obtenerTodos().map { it.aDominio() }

    override suspend fun obtenerContacto(id: Long) = dao.obtener(id)?.aDominio()

    override suspend fun guardar(contacto: ContactoEmergencia): Long =
        if (contacto.id == 0L) {
            dao.insertar(contacto.aEntidad())
        } else {
            dao.actualizar(contacto.aEntidad())
            contacto.id
        }

    override suspend fun eliminar(id: Long) = dao.eliminar(id)

    override suspend fun reordenar(idsEnOrden: List<Long>) = dao.reordenar(idsEnOrden)
}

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
