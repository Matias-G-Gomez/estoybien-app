package com.uade.estoybien.presentation.alerta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uade.estoybien.domain.alerta.CoordinadorAlerta
import com.uade.estoybien.domain.model.EstadoAlerta
import com.uade.estoybien.domain.model.EstadoSenal
import com.uade.estoybien.domain.model.NumeroEmergencia
import com.uade.estoybien.domain.model.RespuestaAlerta
import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.EstadoSenalRepository
import com.uade.estoybien.presentation.servicio.Notificaciones
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** La alerta la maneja [CoordinadorAlerta]; este ViewModel solo la expone y le pasa las acciones. */
@HiltViewModel
class AlertaViewModel @Inject constructor(
    private val coordinador: CoordinadorAlerta,
    private val notificaciones: Notificaciones,
    ajustesRepository: AjustesRepository,
    estadoSenalRepository: EstadoSenalRepository,
) : ViewModel() {

    val estado: StateFlow<EstadoAlerta> = coordinador.estado

    /** P-31: solo se escucha con la pantalla visible; ante la duda se asume que hay señal. */
    val sinSenal: StateFlow<Boolean> = estadoSenalRepository.observarEstado()
        .map { it != EstadoSenal.CON_SERVICIO }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Número elegido en Ajustes (911 o 107), para el botón "Llamar" de la pantalla final (P-57). */
    val numeroEmergencia: StateFlow<NumeroEmergencia> = ajustesRepository.ajustes
        .map { it.numeroEmergencia }
        .stateIn(viewModelScope, SharingStarted.Eagerly, NumeroEmergencia.POLICIA_911)

    init {
        // Una vez respondida, la notificación de pantalla completa ya no hace falta.
        viewModelScope.launch {
            coordinador.estado.collect { if (it !is EstadoAlerta.Confirmando) notificaciones.cancelarAlerta() }
        }
    }

    fun estoyBien() = coordinador.responder(RespuestaAlerta.ESTOY_BIEN)

    fun meCai() = coordinador.responder(RespuestaAlerta.ME_CAI)

    fun cancelarAvisos() = coordinador.cancelar()

    /** "Llamar al 911": la cascada no llama más y corta la llamada a un contacto, si hay una. */
    fun llamarAEmergencias() = coordinador.llamarAEmergencias()

    fun cerrar() = coordinador.cerrar()
}
