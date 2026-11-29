package com.uade.estoybien.data.repository

import com.uade.estoybien.data.local.ContactoDao
import com.uade.estoybien.data.local.aDominio
import com.uade.estoybien.data.local.aEntidad
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.repository.ContactosRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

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
