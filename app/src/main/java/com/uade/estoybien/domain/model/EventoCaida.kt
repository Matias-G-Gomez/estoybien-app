package com.uade.estoybien.domain.model

import java.time.Instant

/** Una posible caída y lo que pasó después. Se guarda en el historial local. */
data class EventoCaida(
    val id: Long = 0,
    val fechaHora: Instant,
    val ubicacion: Ubicacion? = null,
    val actividadDetectada: Actividad,
    val magnitudImpactoG: Float,
    val resultado: ResultadoEvento,
    val intentos: List<IntentoAviso> = emptyList(),
)

enum class ResultadoEvento {
    /** La alerta sigue en curso o hay SMS esperando señal para reintentarse. */
    PENDIENTE,
    FALSA_ALARMA,
    SMS_ENVIADO,
    LLAMADA_ATENDIDA,
    NADIE_ATENDIO,
    /** Nadie atendió (o no había contactos) y se abrió el marcador con el 911 / 107 (P-12). */
    EMERGENCIAS,
    /** Ningún SMS pudo salir después de todos los reintentos (por ejemplo, sin señal). */
    AVISO_FALLIDO,
    /** La persona tocó "Ya estoy bien" durante la cascada de llamadas. */
    CANCELADA,
}

/**
 * Cada SMS o llamada a un contacto. Guarda nombre y teléfono del momento para que el
 * historial siga siendo correcto aunque después se edite o borre el contacto.
 */
data class IntentoAviso(
    val id: Long = 0,
    val eventoId: Long,
    val contactoId: Long?,
    val nombreContacto: String,
    val telefonoContacto: String,
    val tipo: TipoAviso,
    val estado: EstadoAviso,
    val fechaHora: Instant,
    val reintentos: Int = 0,
)

/** EMERGENCIA: se abrió el marcador con el 911 / 107; la persona confirma la llamada. */
enum class TipoAviso { SMS, LLAMADA, EMERGENCIA }

enum class EstadoAviso { PENDIENTE, ENVIADO, FALLIDO, ATENDIDA, NO_ATENDIDA }
