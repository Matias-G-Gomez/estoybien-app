package com.uade.estoybien.presentation.historial

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.repository.EventosRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface HistorialUiState {
    data object Cargando : HistorialUiState
    data object Vacio : HistorialUiState
    data class Contenido(
        val eventos: List<EventoCaida>,
        val totalEventos: Int,
        val falsasAlarmas: Int,
        val alertasReales: Int,
    ) : HistorialUiState
}

@HiltViewModel
class HistorialViewModel @Inject constructor(
    eventosRepository: EventosRepository,
) : ViewModel() {

    val estado: StateFlow<HistorialUiState> = eventosRepository.eventos
        .map { lista ->
            if (lista.isEmpty()) {
                HistorialUiState.Vacio
            } else {
                HistorialUiState.Contenido(
                    eventos = lista,
                    totalEventos = lista.size,
                    // Las pruebas (P-20) se listan, pero no suman ni como aviso ni como falsa alarma.
                    falsasAlarmas = lista.count { it.esFalsaAlarma },
                    alertasReales = lista.count { it.esAlertaReal },
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HistorialUiState.Cargando,
        )
}
