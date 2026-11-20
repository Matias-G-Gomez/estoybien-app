package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.model.ContactoAgenda
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.repository.AlertasRepository
import com.uade.estoybien.domain.repository.ContactosRepository
import com.uade.estoybien.domain.repository.PerfilRepository
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * P-53: deja como contactos de emergencia los elegidos en la agenda, en el orden en que se tocaron.
 * Un contacto que ya estaba (mismo teléfono) conserva su relación y no cuenta como nuevo.
 */
class GuardarEleccionContactosUseCase @Inject constructor(
    private val contactosRepository: ContactosRepository,
) {
    sealed interface Resultado {
        /** [nuevos] son los que todavía no sabían que fueron elegidos (SMS de designación). */
        data class Guardado(val nuevos: List<ContactoAgenda>) : Resultado
        data class Error(val error: ErrorContacto) : Resultado
    }

    suspend operator fun invoke(elegidos: List<ContactoAgenda>): Resultado {
        if (elegidos.size > ContactoEmergencia.MAX_CONTACTOS) return Resultado.Error(ErrorContacto.LIMITE_ALCANZADO)
        if (elegidos.any { it.nombre.isBlank() }) return Resultado.Error(ErrorContacto.NOMBRE_VACIO)
        if (elegidos.any { !ValidadorTelefono.esValido(it.telefono) }) return Resultado.Error(ErrorContacto.TELEFONO_INVALIDO)

        val telefonos = elegidos.map { ValidadorTelefono.normalizar(it.telefono) }
        val actuales = contactosRepository.obtenerContactos()
        actuales.filter { it.telefono !in telefonos }.forEach { contactosRepository.eliminar(it.id) }

        val nuevos = mutableListOf<ContactoAgenda>()
        val ids = elegidos.mapIndexed { indice, elegido ->
            val telefono = telefonos[indice]
            val existente = actuales.firstOrNull { it.telefono == telefono }
            if (existente == null) nuevos += elegido
            contactosRepository.guardar(
                (existente ?: ContactoEmergencia(nombre = elegido.nombre.trim(), telefono = telefono)).copy(prioridad = indice + 1),
            )
        }
        contactosRepository.reordenar(ids)
        return Resultado.Guardado(nuevos)
    }
}

/**
 * Avisa a cada contacto nuevo que fue elegido y, de paso, prueba el número antes de una emergencia.
 * Si no sale no se reintenta: no es urgente y no debe frenar la configuración.
 */
class AvisarDesignacionUseCase @Inject constructor(
    private val perfilRepository: PerfilRepository,
    private val alertasRepository: AlertasRepository,
    private val construirMensajeSms: ConstruirMensajeSms,
) {
    suspend operator fun invoke(contactos: List<ContactoAgenda>) {
        if (contactos.isEmpty()) return
        val mensaje = construirMensajeSms.designacion(perfilRepository.perfil.first())
        coroutineScope {
            contactos.forEach { contacto ->
                launch { alertasRepository.enviarSms(ValidadorTelefono.normalizar(contacto.telefono), mensaje) }
            }
        }
    }
}
