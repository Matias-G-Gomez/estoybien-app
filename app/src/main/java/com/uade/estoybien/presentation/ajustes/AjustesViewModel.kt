package com.uade.estoybien.presentation.ajustes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uade.estoybien.domain.alerta.CoordinadorAlerta
import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.Ajustes
import com.uade.estoybien.domain.model.NumeroEmergencia
import com.uade.estoybien.domain.model.Perfil
import com.uade.estoybien.domain.model.PosibleCaida
import com.uade.estoybien.domain.model.Sensibilidad
import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.PerfilRepository
import com.uade.estoybien.domain.usecase.CambiarMonitoreoUseCase
import com.uade.estoybien.domain.usecase.ConstruirMensajeSms
import com.uade.estoybien.presentation.componentes.mensaje
import com.uade.estoybien.presentation.servicio.ControlMonitoreo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

sealed interface AjustesUiState {
    data object Cargando : AjustesUiState

    data class Contenido(
        val ajustes: Ajustes,
        /** Cómo se ve el SMS de alerta con los datos actuales del perfil. */
        val vistaPreviaSms: String,
    ) : AjustesUiState
}

sealed interface EventoAjustes {
    data object AbrirAlerta : EventoAjustes
    data class Mensaje(val texto: String) : EventoAjustes
}

/**
 * P-59: pantalla Ajustes (RNF08).
 *
 * - Las elecciones simples (sensibilidad, tiempo, número, flash) van directo al repositorio.
 * - Activar la detección pasa por [CambiarMonitoreoUseCase], que valida perfil y contactos.
 */
@HiltViewModel
class AjustesViewModel @Inject constructor(
    perfilRepository: PerfilRepository,
    private val ajustesRepository: AjustesRepository,
    private val cambiarMonitoreo: CambiarMonitoreoUseCase,
    private val controlMonitoreo: ControlMonitoreo,
    private val coordinadorAlerta: CoordinadorAlerta,
    private val construirMensajeSms: ConstruirMensajeSms,
    private val clock: Clock,
) : ViewModel() {

    val estado: StateFlow<AjustesUiState> = combine(
        ajustesRepository.ajustes,
        perfilRepository.perfil,
    ) { ajustes, perfil ->
        AjustesUiState.Contenido(ajustes = ajustes, vistaPreviaSms = vistaPrevia(ajustes, perfil))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AjustesUiState.Cargando)

    private val _eventos = Channel<EventoAjustes>(Channel.BUFFERED)
    val eventos: Flow<EventoAjustes> = _eventos.receiveAsFlow()

    fun elegirSensibilidad(sensibilidad: Sensibilidad) = guardar { it.copy(sensibilidad = sensibilidad) }

    fun elegirSegundos(segundos: Int) = guardar { it.copy(segundosCuentaRegresiva = segundos) }

    fun elegirNumeroEmergencia(numero: NumeroEmergencia) = guardar { it.copy(numeroEmergencia = numero) }

    fun cambiarFlash(activo: Boolean) = guardar { it.copy(flashActivo = activo) }

    /** Mismo comportamiento que el switch de Inicio: valida, guarda y prende o apaga el servicio. */
    fun cambiarDeteccion(activar: Boolean) {
        viewModelScope.launch {
            if (activar) {
                val error = cambiarMonitoreo.activar()
                if (error == null) {
                    controlMonitoreo.iniciar()
                } else {
                    _eventos.send(EventoAjustes.Mensaje(error.mensaje()))
                }
            } else {
                cambiarMonitoreo.desactivar()
                controlMonitoreo.detener()
            }
        }
    }

    /** Muestra la pantalla "¿Te caíste?" sin avisar a nadie (modo prueba). */
    fun probarAlerta() {
        val prueba = PosibleCaida(
            detectadaEn = clock.instant(),
            magnitudImpactoG = 0f,
            actividad = Actividad.DESCONOCIDA,
            esPrueba = true,
        )
        viewModelScope.launch {
            if (coordinadorAlerta.iniciar(prueba)) {
                _eventos.send(EventoAjustes.AbrirAlerta)
            } else {
                _eventos.send(EventoAjustes.Mensaje("Ya hay una alerta en curso."))
            }
        }
    }

    private fun guardar(cambio: (Ajustes) -> Ajustes) {
        viewModelScope.launch { ajustesRepository.actualizar(cambio) }
    }

    /**
     * Arma el SMS con el mismo código que se usa en una alerta real, así la vista previa
     * nunca queda desactualizada. La ubicación todavía no existe: se muestra un texto que lo explica.
     */
    private fun vistaPrevia(ajustes: Ajustes, perfil: Perfil?): String =
        construirMensajeSms
            .construir(ajustes.textoSms, perfil, clock.instant(), ubicacion = null)
            .replace(ConstruirMensajeSms.UBICACION_NO_DISPONIBLE, TEXTO_UBICACION_EN_VISTA_PREVIA)

    private companion object {
        const val TEXTO_UBICACION_EN_VISTA_PREVIA = "(link del mapa al momento de enviar)"
    }
}
