package com.uade.estoybien.domain.model

/** Respuesta en la pantalla "¿Te caíste?" (RF03). */
enum class RespuestaAlerta { ESTOY_BIEN, ME_CAI, SIN_RESPUESTA }

enum class ResultadoLlamada { ATENDIDA, NO_ATENDIDA, FALLIDA }

/** Estado de la red celular al decidir el siguiente paso (PENDIENTES §4). */
enum class EstadoSenal {
    CON_SERVICIO,
    /** Sin servicio del operador, pero el teléfono puede llamar a emergencias por otra red. */
    SOLO_EMERGENCIAS,
    /** Sin ninguna señal (sótano, modo avión): no sale nada, ni siquiera a emergencias. */
    SIN_SERVICIO,
}

/**
 * Pasos de la escalada (P-10):
 * `EnviandoSms → Llamando(contacto, vuelta 1) → Emergencia → EsperandoVuelta → Llamando(contacto, vuelta 2) → Finalizada`.
 * Qué paso sigue lo decide [com.uade.estoybien.domain.alerta.PoliticaDeEscalamiento].
 */
sealed interface PasoEscalamiento {
    /** Se lanzan los SMS a todos los contactos; salen en paralelo con las llamadas. */
    data object EnviandoSms : PasoEscalamiento

    /** [indice] es la posición del contacto en la cascada, empezando en 0; [vuelta], 1 o 2. */
    data class Llamando(val indice: Int, val vuelta: Int = 1) : PasoEscalamiento

    /**
     * Pausa entre vueltas: sin llamadas en curso, la persona ve "Ya estoy bien" y "Llamar al 911",
     * y un contacto puede devolver la llamada con la línea libre. Después empieza [vuelta].
     */
    data class EsperandoVuelta(val vuelta: Int) : PasoEscalamiento

    /** 2.º SMS a los contactos y marcador con el 911 / 107 cargado (P-12). */
    data object Emergencia : PasoEscalamiento

    data class Finalizada(val resultado: ResultadoEvento) : PasoEscalamiento
}

data class AvisoContacto(
    val contacto: ContactoEmergencia,
    val estado: EstadoAviso = EstadoAviso.PENDIENTE,
    val reintentos: Int = 0,
)

/** Lo que la pantalla de aviso muestra mientras se envían SMS y se hacen las llamadas. */
data class ProgresoAlerta(
    val eventoId: Long,
    val buscandoUbicacion: Boolean = true,
    val ubicacion: Ubicacion? = null,
    val sms: List<AvisoContacto> = emptyList(),
    val llamadas: List<AvisoContacto> = emptyList(),
    val paso: PasoEscalamiento = PasoEscalamiento.EnviandoSms,
    val numeroEmergencia: NumeroEmergencia = NumeroEmergencia.POLICIA_911,
    /** null mientras no se llegó al paso de emergencia; ENVIADO si se abrió el marcador. */
    val emergencia: EstadoAviso? = null,
    val resultado: ResultadoEvento = ResultadoEvento.PENDIENTE,
    /** El contacto que devolvió la llamada: la única forma segura de saber que alguien se enteró. */
    val contactoQueConfirmo: ContactoEmergencia? = null,
) {
    /** Índice en [llamadas] del contacto al que se está llamando, o null si no hay llamada en curso. */
    val llamadaActual: Int? get() = (paso as? PasoEscalamiento.Llamando)?.indice

    /** Vuelta de llamadas en curso (1 o 2). */
    val vueltaActual: Int
        get() = when (val actual = paso) {
            is PasoEscalamiento.Llamando -> actual.vuelta
            is PasoEscalamiento.EsperandoVuelta -> actual.vuelta
            else -> 1
        }

    val esperandoVuelta: Boolean get() = paso is PasoEscalamiento.EsperandoVuelta

    val smsEnviados: Int get() = sms.count { it.estado == EstadoAviso.ENVIADO }

    /** Contactos cuya llamada parece atendida. No confirma: pudo ser el contestador (P-13). */
    val atendieron: List<ContactoEmergencia>
        get() = llamadas.filter { it.estado == EstadoAviso.ATENDIDA }.map { it.contacto }
    val smsFallidos: List<AvisoContacto> get() = sms.filter { it.estado == EstadoAviso.FALLIDO }

    /**
     * Contactos que ya se enteraron de algo: les llegó el SMS o les sonó el teléfono.
     * Son los que reciben el SMS de falsa alarma si la persona cancela (P-15).
     */
    val contactosAvisados: List<ContactoEmergencia>
        get() {
            val conSms = sms.filter { it.estado == EstadoAviso.ENVIADO }.map { it.contacto }
            val llamados = llamadas
                .filter { it.estado == EstadoAviso.ATENDIDA || it.estado == EstadoAviso.NO_ATENDIDA }
                .map { it.contacto }
            return (conSms + llamados).distinctBy { it.id }
        }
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
