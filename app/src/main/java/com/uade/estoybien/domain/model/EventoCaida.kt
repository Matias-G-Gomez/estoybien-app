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
    val origen: OrigenAlerta = OrigenAlerta.AUTOMATICA,
    /** "Probar alerta" (P-20): se muestra en el historial, pero no cuenta como alerta ni como falsa alarma. */
    val esPrueba: Boolean = false,
) {
    /** Se avisó (o se intentó avisar) a alguien. Las pruebas y las falsas alarmas no cuentan. */
    val esAlertaReal: Boolean
        get() = !esPrueba && resultado != ResultadoEvento.FALSA_ALARMA

    /** "Estoy bien" a tiempo en una caída real. Las pruebas no cuentan. */
    val esFalsaAlarma: Boolean
        get() = !esPrueba && resultado == ResultadoEvento.FALSA_ALARMA
}

/** Quién inició la alerta. Room lo guarda por nombre, así que no hay que cambiar el orden. */
enum class OrigenAlerta {
    /** El detector de caídas. */
    AUTOMATICA,

    /** La persona tocó "Pedir ayuda" en Inicio (P-16). */
    MANUAL,
}

/** El registro que se guarda en el historial para esta alerta, con el resultado del momento. */
fun PosibleCaida.aEvento(resultado: ResultadoEvento) = EventoCaida(
    fechaHora = detectadaEn,
    actividadDetectada = actividad,
    magnitudImpactoG = magnitudImpactoG,
    resultado = resultado,
    origen = origen,
    esPrueba = esPrueba,
)

enum class ResultadoEvento {
    /** La alerta sigue en curso o hay SMS esperando señal para reintentarse. */
    PENDIENTE,
    FALSA_ALARMA,
    SMS_ENVIADO,
    /** Un contacto devolvió la llamada (la app atendió sola): la única confirmación segura. */
    LLAMADA_ATENDIDA,
    /**
     * Una llamada parece atendida (sonó y conectó), pero nadie devolvió la llamada. Puede haber sido
     * una persona o el contestador, así que no frena la cascada ni se da por confirmada (P-13).
     */
    ATENDIO_SIN_CONFIRMAR,
    /** Nadie atendió ni devolvió la llamada. */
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
