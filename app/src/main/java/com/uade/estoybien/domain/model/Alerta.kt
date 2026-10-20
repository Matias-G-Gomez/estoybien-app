package com.uade.estoybien.domain.model

/** Respuesta en la pantalla "¿Te caíste?" (RF03). */
enum class RespuestaAlerta { ESTOY_BIEN, ME_CAI, SIN_RESPUESTA }

/** Cómo se avisa a los contactos (RF04). */
enum class ModoAlerta {
    /** Sin respuesta: SMS a todos con ubicación. */
    SMS,
    /** Caída confirmada: llamada en cascada + SMS a todos en paralelo. */
    LLAMADA,
}

enum class ResultadoLlamada { ATENDIDA, NO_ATENDIDA, FALLIDA }

data class AvisoContacto(
    val contacto: ContactoEmergencia,
    val estado: EstadoAviso = EstadoAviso.PENDIENTE,
    val reintentos: Int = 0,
)

/** Lo que la pantalla de aviso muestra mientras se envían SMS y se hacen las llamadas. */
data class ProgresoAlerta(
    val eventoId: Long,
    val modo: ModoAlerta,
    val buscandoUbicacion: Boolean = true,
    val ubicacion: Ubicacion? = null,
    val sms: List<AvisoContacto> = emptyList(),
    val llamadas: List<AvisoContacto> = emptyList(),
    /** Índice en [llamadas] del contacto al que se está llamando, o null si no hay llamada en curso. */
    val llamadaActual: Int? = null,
    val resultado: ResultadoEvento = ResultadoEvento.PENDIENTE,
) {
    val smsEnviados: Int get() = sms.count { it.estado == EstadoAviso.ENVIADO }
    val smsFallidos: List<AvisoContacto> get() = sms.filter { it.estado == EstadoAviso.FALLIDO }
    val contactoQueAtendio: ContactoEmergencia?
        get() = llamadas.firstOrNull { it.estado == EstadoAviso.ATENDIDA }?.contacto
}

/** Estado global de una alerta. Lo publica [com.uade.estoybien.domain.alerta.CoordinadorAlerta]. */
sealed interface EstadoAlerta {
    data object Inactiva : EstadoAlerta

    data class Confirmando(
        val caida: PosibleCaida,
        val segundosRestantes: Int,
        val segundosTotales: Int,
    ) : EstadoAlerta

    data class Avisando(
        val caida: PosibleCaida,
        val respuesta: RespuestaAlerta,
        val progreso: ProgresoAlerta?,
    ) : EstadoAlerta

    data class Finalizada(
        val caida: PosibleCaida,
        val respuesta: RespuestaAlerta,
        /** null en una prueba: no se avisó a nadie ni se guardó el evento. */
        val resultado: ResultadoEvento?,
        val progreso: ProgresoAlerta?,
    ) : EstadoAlerta

    val enCurso: Boolean get() = this is Confirmando || this is Avisando
}
