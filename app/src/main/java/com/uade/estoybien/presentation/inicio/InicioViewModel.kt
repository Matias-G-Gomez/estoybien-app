package com.uade.estoybien.presentation.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uade.estoybien.domain.alerta.CoordinadorAlerta
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.PosibleCaida
import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.model.TipoAviso
import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.ContactosRepository
import com.uade.estoybien.domain.repository.EventosRepository
import com.uade.estoybien.domain.repository.PerfilRepository
import com.uade.estoybien.domain.repository.SensoresRepository
import com.uade.estoybien.domain.usecase.CambiarMonitoreoUseCase
import com.uade.estoybien.domain.usecase.ErrorMonitoreo
import com.uade.estoybien.presentation.servicio.ControlMonitoreo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

sealed interface InicioUiState {
    data object Cargando : InicioUiState

    data class Contenido(
        val nombre: String,
        val monitoreoActivo: Boolean,
        val contactos: List<ContactoEmergencia>,
        val sensorDisponible: Boolean,
        /** Contactos a los que no se pudo avisar en la última alerta ("revisá su número"). */
        val contactosConFalla: List<String>,
    ) : InicioUiState {
        val bloqueado: Boolean get() = contactos.isEmpty()
    }
}

sealed interface EventoInicio {
    data object AbrirAlerta : EventoInicio
    data class Mensaje(val texto: String) : EventoInicio
}

@HiltViewModel
class InicioViewModel @Inject constructor(
    perfilRepository: PerfilRepository,
    contactosRepository: ContactosRepository,
    eventosRepository: EventosRepository,
    private val ajustesRepository: AjustesRepository,
    private val sensoresRepository: SensoresRepository,
    private val cambiarMonitoreo: CambiarMonitoreoUseCase,
    private val controlMonitoreo: ControlMonitoreo,
    private val coordinadorAlerta: CoordinadorAlerta,
    private val clock: Clock,
) : ViewModel() {

    val estado: StateFlow<InicioUiState> = combine(
        perfilRepository.perfil,
        contactosRepository.contactos,
        ajustesRepository.ajustes,
        eventosRepository.eventos,
    ) { perfil, contactos, ajustes, eventos ->
        val ultimaAlerta = eventos.firstOrNull { it.resultado != ResultadoEvento.FALSA_ALARMA }
        InicioUiState.Contenido(
            nombre = perfil?.nombre.orEmpty(),
            monitoreoActivo = ajustes.monitoreoActivo,
            contactos = contactos,
            sensorDisponible = sensoresRepository.acelerometroDisponible(),
            contactosConFalla = ultimaAlerta?.intentos
                ?.filter { it.tipo == TipoAviso.SMS && it.estado == EstadoAviso.FALLIDO }
                ?.map { it.nombreContacto }
                .orEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InicioUiState.Cargando)

    private val _eventos = Channel<EventoInicio>(Channel.BUFFERED)
    val eventos: Flow<EventoInicio> = _eventos.receiveAsFlow()

    init {
        // Si el monitoreo figura activo, se asegura de que el servicio esté corriendo.
        viewModelScope.launch {
            if (ajustesRepository.ajustes.first().monitoreoActivo) controlMonitoreo.iniciar()
        }
    }

    fun activar() {
        viewModelScope.launch {
            when (cambiarMonitoreo.activar()) {
                null -> controlMonitoreo.iniciar()
                ErrorMonitoreo.SIN_PERFIL -> _eventos.send(EventoInicio.Mensaje("Completá tu perfil para activar el monitoreo."))
                ErrorMonitoreo.SIN_CONTACTOS -> _eventos.send(EventoInicio.Mensaje("Agregá al menos un contacto con teléfono válido."))
            }
        }
    }

    fun desactivar() {
        viewModelScope.launch {
            cambiarMonitoreo.desactivar()
            controlMonitoreo.detener()
        }
    }

    /** Muestra la pantalla "¿Te caíste?" sin avisar a nadie. */
    fun probarAlerta() {
        val prueba = PosibleCaida(
            detectadaEn = clock.instant(),
            magnitudImpactoG = 0f,
            actividad = Actividad.DESCONOCIDA,
            esPrueba = true,
        )
        viewModelScope.launch {
            if (coordinadorAlerta.iniciar(prueba)) {
                _eventos.send(EventoInicio.AbrirAlerta)
            } else {
                _eventos.send(EventoInicio.Mensaje("Ya hay una alerta en curso."))
            }
        }
    }
}
