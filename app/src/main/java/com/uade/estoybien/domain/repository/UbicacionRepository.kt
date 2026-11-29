package com.uade.estoybien.domain.repository

import com.uade.estoybien.domain.model.Ubicacion

interface UbicacionRepository {
    /** Ubicación actual o null si no hay permiso o no se pudo obtener. Solo se pide al alertar (RNF04). */
    suspend fun obtenerUbicacionActual(): Ubicacion?
}
