package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.ContactosRepository
import com.uade.estoybien.domain.repository.PerfilRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

enum class ErrorMonitoreo { SIN_PERFIL, SIN_CONTACTOS }

/** No se puede activar el monitoreo sin perfil y al menos 1 contacto con teléfono válido. */
class CambiarMonitoreoUseCase @Inject constructor(
    private val perfilRepository: PerfilRepository,
    private val contactosRepository: ContactosRepository,
    private val ajustesRepository: AjustesRepository,
) {
    suspend fun activar(): ErrorMonitoreo? {
        if (perfilRepository.perfil.first() == null) return ErrorMonitoreo.SIN_PERFIL
        val contactos = contactosRepository.obtenerContactos()
        if (contactos.none { ValidadorTelefono.esValido(it.telefono) }) return ErrorMonitoreo.SIN_CONTACTOS
        ajustesRepository.actualizar { it.copy(monitoreoActivo = true) }
        return null
    }

    suspend fun desactivar() {
        ajustesRepository.actualizar { it.copy(monitoreoActivo = false) }
    }
}
