package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.ContactosRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

enum class ErrorContacto { NOMBRE_VACIO, TELEFONO_INVALIDO, LIMITE_ALCANZADO, ULTIMO_CONTACTO_CON_MONITOREO }

/** RF01: alta, edición, baja y orden de prioridad de los contactos de emergencia (1 a 3). */
class GestionarContactosUseCase @Inject constructor(
    private val contactosRepository: ContactosRepository,
    private val ajustesRepository: AjustesRepository,
) {
    suspend fun guardar(contacto: ContactoEmergencia): ErrorContacto? {
        if (contacto.nombre.isBlank()) return ErrorContacto.NOMBRE_VACIO
        if (!ValidadorTelefono.esValido(contacto.telefono)) return ErrorContacto.TELEFONO_INVALIDO

        val actuales = contactosRepository.obtenerContactos()
        val esNuevo = contacto.id == 0L
        if (esNuevo && actuales.size >= ContactoEmergencia.MAX_CONTACTOS) return ErrorContacto.LIMITE_ALCANZADO

        val prioridad = if (esNuevo) actuales.size + 1 else actuales.first { it.id == contacto.id }.prioridad
        contactosRepository.guardar(
            contacto.copy(
                nombre = contacto.nombre.trim(),
                telefono = ValidadorTelefono.normalizar(contacto.telefono),
                relacion = contacto.relacion.trim(),
                prioridad = prioridad,
            ),
        )
        return null
    }

    /** No deja borrar el último contacto con el monitoreo activo: no habría a quién avisar. */
    suspend fun eliminar(id: Long): ErrorContacto? {
        val actuales = contactosRepository.obtenerContactos()
        if (actuales.size == 1 && ajustesRepository.ajustes.first().monitoreoActivo) {
            return ErrorContacto.ULTIMO_CONTACTO_CON_MONITOREO
        }
        contactosRepository.eliminar(id)
        contactosRepository.reordenar(actuales.map { it.id }.filter { it != id })
        return null
    }

    /** Mueve un contacto una posición hacia arriba (-1) o hacia abajo (+1) en la prioridad. */
    suspend fun mover(id: Long, desplazamiento: Int) {
        val ids = contactosRepository.obtenerContactos().map { it.id }.toMutableList()
        val desde = ids.indexOf(id)
        val hasta = desde + desplazamiento
        if (desde < 0 || hasta !in ids.indices) return
        ids.add(hasta, ids.removeAt(desde))
        contactosRepository.reordenar(ids)
    }
}
