package com.uade.estoybien.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uade.estoybien.domain.repository.ContactosRepository
import com.uade.estoybien.domain.repository.PerfilRepository
import com.uade.estoybien.presentation.navegacion.Rutas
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
) : ViewModel() {

    private val _destinoInicial = MutableStateFlow<String?>(null)
    val destinoInicial: StateFlow<String?> = _destinoInicial.asStateFlow()

    init {
        viewModelScope.launch {
            val configurado = perfilRepository.perfil.first() != null &&
                contactosRepository.obtenerContactos().isNotEmpty()
            _destinoInicial.value = if (configurado) Rutas.INICIO else Rutas.BIENVENIDA
        }
    }
}
