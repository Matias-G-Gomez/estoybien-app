package com.uade.estoybien.presentation.historial

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.repository.EventosRepository
import com.uade.estoybien.presentation.navegacion.Rutas
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface DetalleEventoUiState {
    data object Cargando : DetalleEventoUiState
    data object NoEncontrado : DetalleEventoUiState
    data class Contenido(val evento: EventoCaida) : DetalleEventoUiState
}

@HiltViewModel
class DetalleEventoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    eventosRepository: EventosRepository,
) : ViewModel() {

    private val eventoId: Long = checkNotNull(savedStateHandle["id"])

    val estado: StateFlow<DetalleEventoUiState> = eventosRepository.observarEvento(eventoId)
        .map { evento ->
            if (evento == null) DetalleEventoUiState.NoEncontrado
            else DetalleEventoUiState.Contenido(evento)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DetalleEventoUiState.Cargando,
        )
}
