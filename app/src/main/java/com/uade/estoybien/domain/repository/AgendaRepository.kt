package com.uade.estoybien.domain.repository

import com.uade.estoybien.domain.model.ContactoAgenda

interface AgendaRepository {
    /** Lee nombre y teléfono del contacto elegido en la agenda. [uri] es el resultado del selector. */
    suspend fun leerContacto(uri: String): ContactoAgenda?
    /** P-53: los teléfonos de la agenda, sin repetir. Vacío si no hay permiso o no hay contactos. */
    suspend fun listarContactos(): List<ContactoAgenda>
}
