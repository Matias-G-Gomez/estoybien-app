package com.uade.estoybien.presentation.ajustes

import androidx.compose.runtime.Composable
import com.uade.estoybien.presentation.componentes.EstadoVacio

// TODO(RNF08): pendiente de implementar (cuenta regresiva, alarma, flash, sensibilidad, texto del SMS).

@Composable
fun AjustesScreen(onEditarPerfil: () -> Unit, onVerPermisos: () -> Unit) {
    EstadoVacio(mensaje = "Ajustes: pendiente de implementar", accion = "Editar perfil", onAccion = onEditarPerfil)
}
