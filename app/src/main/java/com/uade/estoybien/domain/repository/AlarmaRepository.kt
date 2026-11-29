package com.uade.estoybien.domain.repository

/** Alarma sonora, vibración y flash de la pantalla de confirmación (RNF07). */
interface AlarmaRepository {
    fun iniciar(sonido: Boolean, flash: Boolean)
    fun detener()
}
