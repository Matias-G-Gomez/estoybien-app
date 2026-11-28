package com.uade.estoybien.domain.alerta

import com.uade.estoybien.domain.model.EstadoSenal
import com.uade.estoybien.domain.model.PasoEscalamiento
import com.uade.estoybien.domain.model.PasoEscalamiento.Emergencia
import com.uade.estoybien.domain.model.PasoEscalamiento.EnviandoSms
import com.uade.estoybien.domain.model.PasoEscalamiento.EsperandoVuelta
import com.uade.estoybien.domain.model.PasoEscalamiento.Finalizada
import com.uade.estoybien.domain.model.PasoEscalamiento.Llamando
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.model.ResultadoLlamada

/**
 * Decide el siguiente paso de la escalada (P-10) según el resultado del anterior y la señal.
 *
 * Es pura (sin Android, sin corrutinas, sin repositorios) para poder testear cada camino.
 * La ejecuta [com.uade.estoybien.domain.usecase.EscalarAlertaUseCase].
 *
 * Reglas (PENDIENTES §3.4 y §4.1):
 * - Sin contactos se va directo a emergencias.
 * - En "solo emergencias" no salen SMS ni llamadas a contactos, pero sí el 911: se va directo.
 * - Sin ninguna señal no sale nada: se termina y los SMS siguen reintentándose.
 * - Se llama a **todos** los contactos, uno tras otro, aunque alguno parezca haber atendido:
 *   Android no distingue a una persona de un contestador (P-78). La cascada se frena solo si un
 *   contacto **llama** ([alConfirmar]); si nadie lo hace, se escala a emergencias. Si alguna
 *   llamada parece atendida, el final lo dice ([resultadoFinal]), pero igual se ofrece el 911.
 * - Son [VUELTAS] vueltas: después de la 1.ª se ofrece el 911, se hace una pausa sin llamadas
 *   ([EsperandoVuelta]) y se vuelve a llamar a todos. Pensado para una persona desmayada: insistir
 *   sube la chance de que alguien se dé cuenta de que es urgente.
 * - Si la persona tocó "Llamar al 911" o ya está en una llamada, no se llama a nadie más.
 */
object PoliticaDeEscalamiento {

    /** Vueltas de llamadas a todos los contactos. */
    const val VUELTAS = 2

    /** Con contactos, los SMS se lanzan siempre: si no hay señal quedan reintentándose. */
    fun primerPaso(cantidadContactos: Int): PasoEscalamiento =
        if (cantidadContactos == 0) Emergencia else EnviandoSms

    /** Los SMS ya se lanzaron (se envían en segundo plano); falta decidir si se llama. */
    fun despuesDeEnviarSms(senal: EstadoSenal): PasoEscalamiento = when (senal) {
        EstadoSenal.CON_SERVICIO -> Llamando(0)
        EstadoSenal.SOLO_EMERGENCIAS -> Emergencia
        EstadoSenal.SIN_SERVICIO -> Finalizada(ResultadoEvento.PENDIENTE)
    }

    fun despuesDeLlamar(
        indice: Int,
        @Suppress("UNUSED_PARAMETER") resultado: ResultadoLlamada,
        cantidadContactos: Int,
        senal: EstadoSenal,
        vuelta: Int = 1,
    ): PasoEscalamiento = when {
        // [resultado] queda en el historial, pero no frena la cascada: puede ser un contestador.
        // En la 2.ª vuelta el 911 ya se ofreció: sin señal se termina ahí.
        senal == EstadoSenal.SIN_SERVICIO ->
            if (vuelta == 1) Finalizada(ResultadoEvento.PENDIENTE) else Finalizada(ResultadoEvento.EMERGENCIAS)
        senal == EstadoSenal.SOLO_EMERGENCIAS -> siguienteSinLlamar(vuelta)
        indice + 1 < cantidadContactos -> Llamando(indice + 1, vuelta)
        else -> siguienteSinLlamar(vuelta)
    }

    /**
     * Antes de llamar, la persona ya está en una llamada (por ejemplo, con el 911) o tocó
     * "Llamar al 911": no se llama a nadie más. En la 1.ª vuelta se pasa al paso del 911.
     */
    fun sinLlamarMas(vuelta: Int): PasoEscalamiento = siguienteSinLlamar(vuelta)

    /** Terminó la pausa entre vueltas. */
    fun despuesDeEsperar(vuelta: Int, senal: EstadoSenal): PasoEscalamiento =
        if (senal == EstadoSenal.CON_SERVICIO) Llamando(0, vuelta) else Finalizada(ResultadoEvento.EMERGENCIAS)

    /** Después de la 1.ª vuelta se ofrece el 911; después de la última, se termina. */
    private fun siguienteSinLlamar(vuelta: Int): PasoEscalamiento =
        if (vuelta == 1) Emergencia else Finalizada(ResultadoEvento.EMERGENCIAS)

    /** Un contacto llamó (la app atiende sola): alguien se enteró. */
    fun alConfirmar(): Finalizada = Finalizada(ResultadoEvento.LLAMADA_ATENDIDA)

    /**
     * Después de ofrecer el 911. Con contactos y señal, viene la pausa y la 2.ª vuelta, salvo que
     * la persona ya haya tocado "Llamar al 911" ([frenada]). Si el celular no puede llamar, el
     * resultado depende de si antes se intentó avisar a alguien.
     */
    fun despuesDeEmergencia(
        abrioMarcador: Boolean,
        cantidadContactos: Int,
        senal: EstadoSenal = EstadoSenal.CON_SERVICIO,
        frenada: Boolean = false,
    ): PasoEscalamiento = when {
        abrioMarcador && cantidadContactos > 0 && senal == EstadoSenal.CON_SERVICIO && !frenada ->
            EsperandoVuelta(2)
        abrioMarcador -> Finalizada(ResultadoEvento.EMERGENCIAS)
        cantidadContactos == 0 -> Finalizada(ResultadoEvento.AVISO_FALLIDO)
        else -> Finalizada(ResultadoEvento.NADIE_ATENDIO)
    }

    /**
     * Resultado que se guarda cuando terminan también los SMS.
     * - Si nadie confirmó pero alguna llamada parece atendida ([algunaAtendida]), queda
     *   [ResultadoEvento.ATENDIO_SIN_CONFIRMAR]: no se dice "Nadie confirmó" cuando alguien atendió.
     * - [ResultadoEvento.PENDIENTE] (sin señal) se resuelve según si al final salió algún SMS.
     */
    fun resultadoFinal(paso: Finalizada, smsEnviados: Int, algunaAtendida: Boolean = false): ResultadoEvento = when {
        algunaAtendida && paso.resultado in SIN_CONFIRMAR -> ResultadoEvento.ATENDIO_SIN_CONFIRMAR
        paso.resultado != ResultadoEvento.PENDIENTE -> paso.resultado
        smsEnviados > 0 -> ResultadoEvento.SMS_ENVIADO
        else -> ResultadoEvento.AVISO_FALLIDO
    }

    /** Finales en los que nadie devolvió la llamada. */
    private val SIN_CONFIRMAR = setOf(
        ResultadoEvento.PENDIENTE,
        ResultadoEvento.EMERGENCIAS,
        ResultadoEvento.NADIE_ATENDIO,
    )
}
