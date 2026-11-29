package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.model.ContactoAgenda
import com.uade.estoybien.domain.repository.AlertasRepository
import com.uade.estoybien.domain.repository.PerfilRepository
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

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
