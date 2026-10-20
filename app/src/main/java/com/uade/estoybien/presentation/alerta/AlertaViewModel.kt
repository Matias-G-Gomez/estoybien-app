package com.uade.estoybien.presentation.alerta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uade.estoybien.domain.alerta.CoordinadorAlerta
import com.uade.estoybien.domain.model.EstadoAlerta
import com.uade.estoybien.domain.model.RespuestaAlerta
import com.uade.estoybien.presentation.servicio.Notificaciones
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** La alerta la maneja [CoordinadorAlerta]; este ViewModel solo la expone y le pasa las acciones. */
@HiltViewModel
class AlertaViewModel @Inject constructor(
    private val coordinador: CoordinadorAlerta,
    private val notificaciones: Notificaciones,
) : ViewModel() {

    val estado: StateFlow<EstadoAlerta> = coordinador.estado

    init {
        // Una vez respondida, la notificación de pantalla completa ya no hace falta.
        viewModelScope.launch {
            coordinador.estado.collect { if (it !is EstadoAlerta.Confirmando) notificaciones.cancelarAlerta() }
        }
    }

    fun estoyBien() = coordinador.responder(RespuestaAlerta.ESTOY_BIEN)

    fun meCai() = coordinador.responder(RespuestaAlerta.ME_CAI)

    fun cancelarAvisos() = coordinador.cancelar()

    fun cerrar() = coordinador.cerrar()
}
