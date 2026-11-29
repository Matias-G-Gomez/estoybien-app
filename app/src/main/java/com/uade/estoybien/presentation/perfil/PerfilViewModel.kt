package com.uade.estoybien.presentation.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uade.estoybien.domain.model.Perfil
import com.uade.estoybien.domain.model.TipoSangre
import com.uade.estoybien.domain.repository.PerfilRepository
import com.uade.estoybien.domain.usecase.ErrorPerfil
import com.uade.estoybien.domain.usecase.GuardarPerfilUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import javax.inject.Inject

data class PerfilUiState(
    val cargando: Boolean = true,
    val nombre: String = "",
    val fechaNacimiento: String = "",
    val tipoSangre: TipoSangre? = null,
    val antecedentes: String = "",
    val alergias: String = "",
    val medicacion: String = "",
    val errorNombre: String? = null,
    val errorFecha: String? = null,
    val guardando: Boolean = false,
    val guardado: Boolean = false,
)

@HiltViewModel
class PerfilViewModel @Inject constructor(
    private val perfilRepository: PerfilRepository,
    private val guardarPerfil: GuardarPerfilUseCase,
) : ViewModel() {

    private val _estado = MutableStateFlow(PerfilUiState())
    val estado: StateFlow<PerfilUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val perfil = perfilRepository.perfil.first()
            _estado.value = PerfilUiState(
                cargando = false,
                nombre = perfil?.nombre.orEmpty(),
                fechaNacimiento = perfil?.fechaNacimiento?.format(FORMATO).orEmpty(),
                tipoSangre = perfil?.tipoSangre,
                antecedentes = perfil?.antecedentes.orEmpty(),
                alergias = perfil?.alergias.orEmpty(),
                medicacion = perfil?.medicacion.orEmpty(),
            )
        }
    }

    fun cambiar(cambio: (PerfilUiState) -> PerfilUiState) =
        _estado.update { cambio(it).copy(errorNombre = null, errorFecha = null) }

    fun guardar() {
        val actual = _estado.value
        val fecha = if (actual.fechaNacimiento.isBlank()) {
            null
        } else {
            try {
                LocalDate.parse(actual.fechaNacimiento.trim(), FORMATO)
            } catch (e: DateTimeParseException) {
                _estado.update { it.copy(errorFecha = "Escribila como día/mes/año, por ejemplo 05/09/1950") }
                return
            }
        }
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true) }
            val error = guardarPerfil(
                Perfil(
                    nombre = actual.nombre,
                    fechaNacimiento = fecha,
                    tipoSangre = actual.tipoSangre,
                    antecedentes = actual.antecedentes,
                    alergias = actual.alergias,
                    medicacion = actual.medicacion,
                ),
            )
            _estado.update {
                when (error) {
                    ErrorPerfil.NOMBRE_VACIO -> it.copy(guardando = false, errorNombre = "Escribí tu nombre")
                    null -> it.copy(guardando = false, guardado = true)
                }
            }
        }
    }

    fun guardadoInformado() = _estado.update { it.copy(guardado = false) }

    private companion object {
        val FORMATO: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    }
}
