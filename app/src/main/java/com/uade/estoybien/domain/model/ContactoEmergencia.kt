package com.uade.estoybien.domain.model

/** Contacto que recibe SMS y llamadas. [prioridad] va de 1 (se llama primero) a [MAX_CONTACTOS]. */
data class ContactoEmergencia(
    val id: Long = 0,
    val nombre: String,
    val telefono: String,
    val relacion: String = "",
    val prioridad: Int = 0,
) {
    companion object {
        const val MAX_CONTACTOS = 5
    }
}

/** Contacto leído de la agenda del teléfono, antes de guardarse como contacto de emergencia. */
data class ContactoAgenda(
    val nombre: String,
    val telefono: String,
)
