package com.uade.estoybien.presentation.contactos

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.repository.AgendaRepository
import com.uade.estoybien.domain.repository.ContactosRepository
import com.uade.estoybien.domain.usecase.ErrorContacto
import com.uade.estoybien.domain.usecase.GestionarContactosUseCase
import com.uade.estoybien.presentation.navegacion.Rutas
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ContactosUiState {
    data object Cargando : ContactosUiState
    data class Contenido(val contactos: List<ContactoEmergencia>) : ContactosUiState {
        val puedeAgregar: Boolean get() = contactos.size < ContactoEmergencia.MAX_CONTACTOS
    }
}

@HiltViewModel
class ContactosViewModel @Inject constructor(
    contactosRepository: ContactosRepository,
    private val gestionarContactos: GestionarContactosUseCase,
) : ViewModel() {

    val estado: StateFlow<ContactosUiState> = contactosRepository.contactos
        .map<List<ContactoEmergencia>, ContactosUiState> { ContactosUiState.Contenido(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ContactosUiState.Cargando)

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    fun mover(id: Long, desplazamiento: Int) {
        viewModelScope.launch { gestionarContactos.mover(id, desplazamiento) }
    }

    fun eliminar(id: Long) {
        viewModelScope.launch {
            if (gestionarContactos.eliminar(id) == ErrorContacto.ULTIMO_CONTACTO_CON_MONITOREO) {
                _mensaje.value = "Pausá el monitoreo antes de borrar tu único contacto."
            }
        }
    }

    fun mensajeMostrado() {
        _mensaje.value = null
    }
}

data class EditarContactoUiState(
    val cargando: Boolean = true,
    val esNuevo: Boolean = true,
    val nombre: String = "",
    val telefono: String = "",
    val relacion: String = "",
    val errorNombre: String? = null,
    val errorTelefono: String? = null,
    val errorGeneral: String? = null,
    val guardado: Boolean = false,
)

@HiltViewModel
class EditarContactoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val contactosRepository: ContactosRepository,
    private val agendaRepository: AgendaRepository,
    private val gestionarContactos: GestionarContactosUseCase,
) : ViewModel() {

    private val id: Long = savedStateHandle.get<Long>("id") ?: Rutas.NUEVO
    private var prioridad = 0

    private val _estado = MutableStateFlow(EditarContactoUiState())
    val estado: StateFlow<EditarContactoUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val existente = if (id != Rutas.NUEVO) contactosRepository.obtenerContacto(id) else null
            prioridad = existente?.prioridad ?: 0
            _estado.value = EditarContactoUiState(
                cargando = false,
                esNuevo = existente == null,
                nombre = existente?.nombre.orEmpty(),
                telefono = existente?.telefono.orEmpty(),
                relacion = existente?.relacion.orEmpty(),
            )
        }
    }

    fun cambiar(cambio: (EditarContactoUiState) -> EditarContactoUiState) =
        _estado.update { cambio(it).copy(errorNombre = null, errorTelefono = null, errorGeneral = null) }

    /** Completa los campos con el contacto elegido en la agenda. */
    fun usarContactoDeAgenda(uri: String) {
        viewModelScope.launch {
            val contacto = agendaRepository.leerContacto(uri)
            if (contacto == null) {
                _estado.update { it.copy(errorGeneral = "No pudimos leer ese contacto. Cargalo a mano.") }
            } else {
                cambiar { it.copy(nombre = contacto.nombre, telefono = contacto.telefono) }
            }
        }
    }

    fun guardar() {
        val actual = _estado.value
        viewModelScope.launch {
            val error = gestionarContactos.guardar(
                ContactoEmergencia(
                    id = if (actual.esNuevo) 0 else id,
                    nombre = actual.nombre,
                    telefono = actual.telefono,
                    relacion = actual.relacion,
                    prioridad = prioridad,
                ),
            )
            _estado.update {
                when (error) {
                    null -> it.copy(guardado = true)
                    ErrorContacto.NOMBRE_VACIO -> it.copy(errorNombre = "Escribí un nombre")
                    ErrorContacto.TELEFONO_INVALIDO -> it.copy(errorTelefono = "Revisá el número: entre 8 y 15 dígitos")
                    ErrorContacto.LIMITE_ALCANZADO -> it.copy(errorGeneral = "Ya tenés ${ContactoEmergencia.MAX_CONTACTOS} contactos.")
                    ErrorContacto.ULTIMO_CONTACTO_CON_MONITOREO -> it
                }
            }
        }
    }
}
