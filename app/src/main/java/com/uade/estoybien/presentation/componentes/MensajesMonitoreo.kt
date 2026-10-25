package com.uade.estoybien.presentation.componentes

import com.uade.estoybien.domain.usecase.ErrorMonitoreo

/** Texto que ve la persona cuando no se puede activar el monitoreo. Compartido por Inicio y Ajustes. */
fun ErrorMonitoreo.mensaje(): String = when (this) {
    ErrorMonitoreo.SIN_PERFIL -> "Completá tu perfil para activar el monitoreo."
    ErrorMonitoreo.SIN_CONTACTOS -> "Agregá al menos un contacto con teléfono válido."
}
