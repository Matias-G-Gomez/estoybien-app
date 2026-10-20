package com.uade.estoybien.presentation.historial

import androidx.compose.runtime.Composable
import com.uade.estoybien.presentation.componentes.EstadoVacio

// TODO(RF04): pendiente de implementar (lista de eventos con su resultado y detalle).

@Composable
fun HistorialScreen(onVerEvento: (Long) -> Unit) {
    EstadoVacio(mensaje = "Historial: pendiente de implementar")
}

@Composable
fun DetalleEventoScreen(onVolver: () -> Unit) {
    EstadoVacio(mensaje = "Detalle del evento: pendiente de implementar", accion = "Volver", onAccion = onVolver)
}
