package com.uade.estoybien.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.ContactosRepository
import com.uade.estoybien.domain.repository.PerfilRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Decide una sola vez si se arranca por el onboarding (primer uso) o por Inicio. */
@HiltViewModel
class MainViewModel @Inject constructor(
    perfilRepository: PerfilRepository,
    contactosRepository: ContactosRepository,
    ajustesRepository: AjustesRepository,
) : ViewModel() {

    private val _destinoInicial = MutableStateFlow<String?>(null)
    val destinoInicial: StateFlow<String?> = _destinoInicial.asStateFlow()

    init {
        viewModelScope.launch {
            _destinoInicial.value = destinoInicial(
                onboardingCompleto = ajustesRepository.ajustes.first().onboardingCompleto,
                tienePerfil = perfilRepository.perfil.first() != null,
                tieneContactos = contactosRepository.obtenerContactos().isNotEmpty(),
            )
        }
    }
}
