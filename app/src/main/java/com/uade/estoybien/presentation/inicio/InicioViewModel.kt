package com.uade.estoybien.presentation.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uade.estoybien.domain.alerta.CoordinadorAlerta
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.model.NumeroEmergencia
import com.uade.estoybien.domain.model.OrigenAlerta
import com.uade.estoybien.domain.model.PosibleCaida
import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.RespuestaAlerta
import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.ConectividadRepository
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalTime
import javax.inject.Inject

sealed interface InicioUiState {
    data object Cargando : InicioUiState

    data class Contenido(
        /** "Buen día", "Buenas tardes" o "Buenas noches", según la hora. */
        val saludo: String,
        val nombre: String,
        val monitoreoActivo: Boolean,
        val contactos: List<ContactoEmergencia>,
        val sensorDisponible: Boolean,
        /** A quiénes no les llegó el SMS en la última alerta; null si no hay o ya se cerró. */
        val avisoSmsFallido: AvisoSmsFallido?,
        /** Número que se ofrece llamar si nadie atiende (Configuración). */
        val numeroEmergencia: NumeroEmergencia,
        /** P-54: sin internet solo se informa; los avisos salen igual por SMS y llamada. */
        val sinInternet: Boolean = false,
    ) : InicioUiState {
        val bloqueado: Boolean get() = contactos.isEmpty()

        /** El primero de la cascada: se nombra en la confirmación de "Pedir ayuda". */
        val primerContacto: String? get() = contactos.firstOrNull()?.nombre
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
    conectividadRepository: ConectividadRepository,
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
        conectividadRepository.hayInternet(),
    ) { perfil, contactos, ajustes, eventos, hayInternet ->
        InicioUiState.Contenido(
            saludo = saludoPara(LocalTime.now(clock)),
            nombre = perfil?.nombre.orEmpty(),
            monitoreoActivo = ajustes.monitoreoActivo,
            contactos = contactos,
            sensorDisponible = sensoresRepository.acelerometroDisponible(),
            numeroEmergencia = ajustes.numeroEmergencia,
            sinInternet = !hayInternet,
            avisoSmsFallido = avisoSmsFallido(eventos, ajustes.avisoSmsFallidoVisto),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InicioUiState.Cargando)

    /**
     * Hay una alerta en curso. Si la persona vuelve a la app (por ejemplo, desde la pantalla de una
     * llamada de la cascada), Inicio ofrece volver a la alerta, donde están "Ya estoy bien" y el 911.
     */
    val alertaEnCurso: StateFlow<Boolean> = coordinadorAlerta.estado
        .map { it.enCurso }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _eventos = Channel<EventoInicio>(Channel.BUFFERED)
    val eventos: Flow<EventoInicio> = _eventos.receiveAsFlow()

    init {
        viewModelScope.launch {
            val ajustes = ajustesRepository.ajustes.first()
            // Si el monitoreo figura activo, se asegura de que el servicio esté corriendo.
            if (ajustes.monitoreoActivo) controlMonitoreo.iniciar()
            // P-37: llegar a Inicio cierra el onboarding; la app no vuelve a la bienvenida.
            if (!ajustes.onboardingCompleto) ajustesRepository.actualizar { it.copy(onboardingCompleto = true) }
        }
    }

    /** "Entendido" en el aviso de SMS fallido: no se muestra más para esa alerta. */
    fun cerrarAvisoSmsFallido(eventoId: Long) {
        viewModelScope.launch { ajustesRepository.actualizar { it.copy(avisoSmsFallidoVisto = eventoId) } }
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

    /**
     * P-16: la persona pide ayuda sin haberse caído (botón "Pedir ayuda").
     *
     * Arranca una alerta real y responde "Necesito ayuda" en el acto, así se saltea la cuenta
     * regresiva y se avisa a los contactos igual que en "Me caí". Con el origen MANUAL (P-30),
     * el historial la muestra como "Pediste ayuda" y no como una caída.
     */
    fun pedirAyuda() {
        val pedido = PosibleCaida(
            detectadaEn = clock.instant(),
            magnitudImpactoG = 0f,
            actividad = Actividad.DESCONOCIDA,
            origen = OrigenAlerta.MANUAL,
        )
        viewModelScope.launch {
            if (coordinadorAlerta.iniciar(pedido)) {
                coordinadorAlerta.responder(RespuestaAlerta.ME_CAI)
                _eventos.send(EventoInicio.AbrirAlerta)
            } else {
                _eventos.send(EventoInicio.Mensaje("Ya hay una alerta en curso."))
            }
        }
    }

    // "Pausar la detección" y "Probar alerta" están en Configuración (P-51).
}
