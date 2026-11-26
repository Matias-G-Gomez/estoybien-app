package com.uade.estoybien.presentation.inicio

import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.TipoAviso

/** Aviso de Inicio: a quiénes no les llegó el SMS en la última alerta real. */
data class AvisoSmsFallido(
    /** Alerta de la que sale el aviso: es lo que se guarda al tocar "Entendido". */
    val eventoId: Long,
    val contactos: List<String>,
)

/**
 * Busca la última alerta real (las pruebas y las falsas alarmas no cuentan) y arma el aviso si
 * algún SMS falló. No hay aviso si esa alerta ya se cerró con "Entendido" ([vistoEventoId]).
 *
 * Es una función pura (sin Android) para poder testearla.
 */
fun avisoSmsFallido(eventos: List<EventoCaida>, vistoEventoId: Long): AvisoSmsFallido? {
    val ultimaAlerta = eventos.firstOrNull { it.esAlertaReal } ?: return null
    if (ultimaAlerta.id == vistoEventoId) return null
    val contactos = ultimaAlerta.intentos
        .filter { it.tipo == TipoAviso.SMS && it.estado == EstadoAviso.FALLIDO }
        .map { it.nombreContacto }
        // El 1.er SMS y el de "nadie atendió" pueden fallar los dos: un aviso por contacto.
        .distinct()
    return if (contactos.isEmpty()) null else AvisoSmsFallido(ultimaAlerta.id, contactos)
}
