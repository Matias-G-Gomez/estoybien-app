package com.uade.estoybien.presentation.contactos

import com.uade.estoybien.domain.model.ContactoAgenda
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.usecase.ValidadorTelefono
import java.text.Normalizer

/** P-53: los contactos elegidos, en el orden en que se tocaron: ese es el orden de las llamadas. */
data class SeleccionAgenda(val elegidos: List<ContactoAgenda> = emptyList()) {

    /** 1 para el que se llama primero; null si no está elegido. */
    fun orden(contacto: ContactoAgenda): Int? =
        elegidos.indexOfFirst { mismoTelefono(it, contacto) }.takeIf { it >= 0 }?.plus(1)

    val completa: Boolean get() = elegidos.size >= ContactoEmergencia.MAX_CONTACTOS

    /** Devuelve la selección sin cambios si ya está completa: la pantalla avisa con un snackbar. */
    fun alternar(contacto: ContactoAgenda): SeleccionAgenda = when {
        orden(contacto) != null -> copy(elegidos = elegidos.filterNot { mismoTelefono(it, contacto) })
        completa -> this
        else -> copy(elegidos = elegidos + contacto)
    }
}

private fun mismoTelefono(a: ContactoAgenda, b: ContactoAgenda) =
    ValidadorTelefono.normalizar(a.telefono) == ValidadorTelefono.normalizar(b.telefono)

/**
 * Lo que se muestra en la lista: primero los [actuales], para que un contacto cargado a mano se
 * pueda seguir eligiendo. Sin números repetidos ni inválidos: elegirlos daría error al guardar.
 */
fun contactosParaElegir(agenda: List<ContactoAgenda>, actuales: List<ContactoAgenda>): List<ContactoAgenda> =
    (actuales + agenda)
        .filter { it.nombre.isNotBlank() && ValidadorTelefono.esValido(it.telefono) }
        .distinctBy { ValidadorTelefono.normalizar(it.telefono) }

/** Busca por nombre sin importar mayúsculas ni tildes ("jose" encuentra a "José"), o por número. */
fun filtrarContactos(contactos: List<ContactoAgenda>, busqueda: String): List<ContactoAgenda> {
    val texto = sinTildes(busqueda.trim())
    if (texto.isEmpty()) return contactos
    return contactos.filter { sinTildes(it.nombre).contains(texto) || it.telefono.contains(texto) }
}

private fun sinTildes(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").lowercase()
