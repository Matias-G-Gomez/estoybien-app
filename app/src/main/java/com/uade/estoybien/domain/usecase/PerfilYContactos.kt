package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.model.Perfil
import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.ContactosRepository
import com.uade.estoybien.domain.repository.PerfilRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Reglas de teléfono válido: 8 a 15 dígitos, con + opcional. Acepta espacios, guiones y paréntesis.
 * Con letras no es válido: normalizar las descartaría y "abc12345678" pasaría como número (P-72).
 */
object ValidadorTelefono {
    private val formato = Regex("^\\+?\\d{8,15}$")

    fun normalizar(telefono: String): String = telefono.filter { it.isDigit() || it == '+' }

    fun esValido(telefono: String): Boolean = telefono.none { it.isLetter() } && formato.matches(normalizar(telefono))
}

enum class ErrorPerfil { NOMBRE_VACIO }

/** RF01: guarda el perfil con datos médicos opcionales. */
class GuardarPerfilUseCase @Inject constructor(
    private val perfilRepository: PerfilRepository,
) {
    suspend operator fun invoke(perfil: Perfil): ErrorPerfil? {
        if (perfil.nombre.isBlank()) return ErrorPerfil.NOMBRE_VACIO
        perfilRepository.guardar(
            perfil.copy(
                nombre = perfil.nombre.trim(),
                antecedentes = perfil.antecedentes.trim(),
                alergias = perfil.alergias.trim(),
                medicacion = perfil.medicacion.trim(),
            ),
        )
        return null
    }
}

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
