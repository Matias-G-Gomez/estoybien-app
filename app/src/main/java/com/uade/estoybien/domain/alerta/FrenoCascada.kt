package com.uade.estoybien.domain.alerta

import java.util.concurrent.atomic.AtomicBoolean

/**
 * La persona tocó "Llamar al 911" durante la alerta: la cascada no llama a nadie más, así la
 * llamada a emergencias nunca queda en espera. Lo activa [CoordinadorAlerta] y lo consulta
 * [com.uade.estoybien.domain.usecase.EscalarAlertaUseCase] antes de cada paso. Uno por alerta.
 */
class FrenoCascada {
    private val frenada = AtomicBoolean(false)

    val activo: Boolean get() = frenada.get()

    fun frenar() = frenada.set(true)
}
