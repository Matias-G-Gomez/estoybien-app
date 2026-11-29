package com.uade.estoybien.domain.repository

import com.uade.estoybien.domain.model.LecturaSensor
import kotlinx.coroutines.flow.Flow

interface SensoresRepository {
    /** Lecturas de acelerómetro y giroscopio mientras haya un colector activo. */
    fun lecturas(): Flow<LecturaSensor>
    fun acelerometroDisponible(): Boolean
    /** true si el dispositivo tiene sensores "wake-up" y no hace falta mantener la CPU despierta. */
    fun usaSensoresWakeUp(): Boolean
}
