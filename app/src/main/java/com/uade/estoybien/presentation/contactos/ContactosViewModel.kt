package com.uade.estoybien.presentation.contactos

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uade.estoybien.di.AlcanceAplicacion
import com.uade.estoybien.domain.model.ContactoAgenda
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.repository.AgendaRepository
import com.uade.estoybien.domain.repository.ContactosRepository
import com.uade.estoybien.domain.usecase.AvisarDesignacionUseCase
import com.uade.estoybien.domain.usecase.ErrorContacto
import com.uade.estoybien.domain.usecase.GestionarContactosUseCase
import com.uade.estoybien.domain.usecase.GuardarEleccionContactosUseCase
import com.uade.estoybien.presentation.navegacion.Rutas
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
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

sealed interface ElegirContactosUiState {
    data object Cargando : ElegirContactosUiState
    data class Contenido(
        val contactos: List<ContactoAgenda>,
        val seleccion: SeleccionAgenda = SeleccionAgenda(),
        val busqueda: String = "",
        val guardado: Boolean = false,
    ) : ElegirContactosUiState {
        val visibles: List<ContactoAgenda> get() = filtrarContactos(contactos, busqueda)
    }
}

/** P-53: elegir hasta 3 contactos de la agenda con un toque. */
@HiltViewModel
class ElegirContactosViewModel @Inject constructor(
    private val agendaRepository: AgendaRepository,
    private val contactosRepository: ContactosRepository,
    private val guardarEleccion: GuardarEleccionContactosUseCase,
    private val avisarDesignacion: AvisarDesignacionUseCase,
    @AlcanceAplicacion private val alcanceAplicacion: CoroutineScope,
) : ViewModel() {

    private val _estado = MutableStateFlow<ElegirContactosUiState>(ElegirContactosUiState.Cargando)
    val estado: StateFlow<ElegirContactosUiState> = _estado.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    /** Se llama al volver a la pantalla: la persona pudo dar el permiso o agregar a alguien a la agenda. */
    fun cargar() {
        viewModelScope.launch {
            val actuales = contactosRepository.obtenerContactos().map { ContactoAgenda(it.nombre, it.telefono) }
            val contactos = contactosParaElegir(agendaRepository.listarContactos(), actuales)
            _estado.update { anterior ->
                // Al recargar no se pierde lo que ya se tocó ni lo que se estaba buscando.
                (anterior as? ElegirContactosUiState.Contenido)?.copy(contactos = contactos)
                    ?: ElegirContactosUiState.Contenido(contactos, SeleccionAgenda(actuales))
            }
        }
    }

    fun buscar(texto: String) = actualizarContenido { it.copy(busqueda = texto) }

    fun alternar(contacto: ContactoAgenda) = actualizarContenido { actual ->
        if (actual.seleccion.completa && actual.seleccion.orden(contacto) == null) {
            _mensaje.value = "Ya elegiste ${ContactoEmergencia.MAX_CONTACTOS}. Tocá a uno para sacarlo."
        }
        actual.copy(seleccion = actual.seleccion.alternar(contacto))
    }

    fun mensajeMostrado() {
        _mensaje.value = null
    }

    fun guardar() {
        val actual = _estado.value as? ElegirContactosUiState.Contenido ?: return
        viewModelScope.launch {
            when (val resultado = guardarEleccion(actual.seleccion.elegidos)) {
                is GuardarEleccionContactosUseCase.Resultado.Guardado -> {
                    alcanceAplicacion.launch { avisarDesignacion(resultado.nuevos) }
                    actualizarContenido { it.copy(guardado = true) }
                }
                is GuardarEleccionContactosUseCase.Resultado.Error ->
                    _mensaje.value = "No pudimos guardar. Revisá los contactos elegidos."
            }
        }
    }

    private fun actualizarContenido(cambio: (ElegirContactosUiState.Contenido) -> ElegirContactosUiState.Contenido) {
        _estado.update { (it as? ElegirContactosUiState.Contenido)?.let(cambio) ?: it }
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
    private val avisarDesignacion: AvisarDesignacionUseCase,
    @AlcanceAplicacion private val alcanceAplicacion: CoroutineScope,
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
            if (error == null && actual.esNuevo) {
                // Fuera del ViewModel: la pantalla se cierra al guardar y el SMS tiene que salir igual.
                alcanceAplicacion.launch { avisarDesignacion(listOf(ContactoAgenda(actual.nombre, actual.telefono))) }
            }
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
