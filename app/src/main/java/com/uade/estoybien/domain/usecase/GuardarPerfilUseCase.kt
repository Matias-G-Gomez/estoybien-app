package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.model.Perfil
import com.uade.estoybien.domain.repository.PerfilRepository
import javax.inject.Inject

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
