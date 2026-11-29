package com.uade.estoybien.domain.repository

import com.uade.estoybien.domain.model.ContactoEmergencia
import kotlinx.coroutines.flow.Flow

interface ContactosRepository {
    /** Contactos ordenados por prioridad. */
    val contactos: Flow<List<ContactoEmergencia>>
    suspend fun obtenerContactos(): List<ContactoEmergencia>
    suspend fun obtenerContacto(id: Long): ContactoEmergencia?
    /** Inserta si [ContactoEmergencia.id] es 0; si no, actualiza. Devuelve el id. */
    suspend fun guardar(contacto: ContactoEmergencia): Long
    suspend fun eliminar(id: Long)
    /** Reasigna prioridades 1..N según el orden de [idsEnOrden]. */
    suspend fun reordenar(idsEnOrden: List<Long>)
}
