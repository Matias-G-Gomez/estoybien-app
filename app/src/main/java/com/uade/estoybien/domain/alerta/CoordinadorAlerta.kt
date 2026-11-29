package com.uade.estoybien.domain.alerta

import com.uade.estoybien.domain.model.EstadoAlerta
import com.uade.estoybien.domain.model.PosibleCaida
import com.uade.estoybien.domain.model.RespuestaAlerta
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.AlarmaRepository
import com.uade.estoybien.domain.repository.AlertasRepository
import com.uade.estoybien.domain.repository.EventosRepository
import com.uade.estoybien.domain.usecase.ResolverAlertaUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Dueño de la alerta en curso, de la cuenta regresiva a la cascada de llamadas.
 *
 * Vive en el alcance de la aplicación (no en la pantalla): si la pantalla "¿Te caíste?" no llega
 * a mostrarse o el sistema la cierra, la cuenta regresiva sigue y al llegar a 0 se envían los SMS.
 * La UI solo observa [estado] y llama a [responder], [cancelar] o [cerrar].
 */
class CoordinadorAlerta(
    private val ajustesRepository: AjustesRepository,
    private val alarmaRepository: AlarmaRepository,
    private val resolverAlerta: ResolverAlertaUseCase,
    private val alertasRepository: AlertasRepository,
    private val eventosRepository: EventosRepository,
    private val scope: CoroutineScope,
) {
    private val _estado = MutableStateFlow<EstadoAlerta>(EstadoAlerta.Inactiva)
    val estado: StateFlow<EstadoAlerta> = _estado.asStateFlow()

    private val lock = Any()
    private var trabajo: Job? = null
    private var respuestaPendiente: CompletableDeferred<RespuestaAlerta>? = null

    /** Atiende sola las llamadas de los contactos después de la escalada (ver [atenderLlamadas]). */
    private var devoluciones: Job? = null

    /** De la alerta en curso: se activa cuando la persona toca "Llamar al 911". */
    @Volatile
    private var freno = FrenoCascada()

    /** Empieza una alerta. Devuelve false si ya hay una en curso. */
    fun iniciar(caida: PosibleCaida): Boolean = synchronized(lock) {
        if (_estado.value.enCurso) return false
        devoluciones?.cancel()
        val respuesta = CompletableDeferred<RespuestaAlerta>()
        respuestaPendiente = respuesta
        freno = FrenoCascada()
        _estado.value = EstadoAlerta.Confirmando(caida, SEGUNDOS_INICIALES, SEGUNDOS_INICIALES)
        trabajo = scope.launch { ejecutar(caida, respuesta) }
        true
    }

    fun responder(respuesta: RespuestaAlerta) {
        respuestaPendiente?.complete(respuesta)
    }

    /**
     * "Ya estoy bien" mientras se está avisando: corta la escalada en el paso en que esté.
     * A quienes ya se enteraron les sale el SMS de falsa alarma (P-15, ver [com.uade.estoybien.domain.usecase.EscalarAlertaUseCase]).
     */
    fun cancelar() {
        synchronized(lock) {
            val actual = _estado.value as? EstadoAlerta.Avisando ?: return
            trabajo?.cancel()
            _estado.value = EstadoAlerta.Finalizada(
                caida = actual.caida,
                respuesta = actual.respuesta,
                resultado = ResultadoEvento.CANCELADA,
                progreso = actual.progreso,
            )
        }
    }

    /**
     * La persona tocó "Llamar al 911": la cascada no llama a nadie más y se corta la llamada que la
     * app le esté haciendo a un contacto, para que la de emergencias no quede en espera. No es una
     * cancelación: no sale el SMS de falsa alarma y los contactos pueden seguir llamando.
     */
    fun llamarAEmergencias() {
        freno.frenar()
        alertasRepository.cortarLlamadaDeLaCascada()
    }

    /** Vuelve a [EstadoAlerta.Inactiva] después de mostrar el resumen. */
    fun cerrar() {
        synchronized(lock) {
            devoluciones?.cancel()
            if (!_estado.value.enCurso) _estado.value = EstadoAlerta.Inactiva
        }
    }

    private suspend fun ejecutar(caida: PosibleCaida, respuestaUsuario: CompletableDeferred<RespuestaAlerta>) {
        val ajustes = ajustesRepository.ajustes.first()
        val total = ajustes.segundosCuentaRegresiva
        alarmaRepository.iniciar(sonido = ajustes.alarmaActiva, flash = ajustes.flashActivo)

        val respuesta = try {
            coroutineScope {
                val cuenta = launch {
                    for (restantes in total downTo 0) {
                        _estado.value = EstadoAlerta.Confirmando(caida, restantes, total)
                        if (restantes > 0) delay(1_000)
                    }
                }
                val elegida = withTimeoutOrNull(total * 1_000L) { respuestaUsuario.await() }
                    ?: RespuestaAlerta.SIN_RESPUESTA
                cuenta.cancel()
                elegida
            }
        } finally {
            // Se apaga la alarma para que la persona pueda hablar por teléfono.
            alarmaRepository.detener()
            respuestaPendiente = null
        }

        if (caida.esPrueba) {
            // P-20: queda en el historial como prueba; no se avisa a nadie.
            resolverAlerta(caida, respuesta) { }
            _estado.value = EstadoAlerta.Finalizada(caida, respuesta, resultado = null, progreso = null)
            return
        }

        _estado.value = EstadoAlerta.Avisando(caida, respuesta, progreso = null)
        val resultado = resolverAlerta(caida, respuesta, freno) { progreso ->
            _estado.update { actual ->
                if (actual is EstadoAlerta.Avisando) actual.copy(progreso = progreso) else actual
            }
        }
        _estado.update { actual ->
            val progreso = (actual as? EstadoAlerta.Avisando)?.progreso
            EstadoAlerta.Finalizada(caida, respuesta, resultado, progreso)
        }
        atenderLlamadas(resultado)
    }

    /**
     * Terminada la escalada, un contacto todavía puede llamar (o volver a llamar si se cortó): la app
     * atiende sola hasta que la persona vuelva al inicio o pasen
     * [MINUTOS_DEVOLUCIONES] minutos. Nunca después de "Estoy bien" ni de cancelar.
     */
    private fun atenderLlamadas(resultado: ResultadoEvento) {
        val alertaReal = resultado !in setOf(ResultadoEvento.FALSA_ALARMA, ResultadoEvento.CANCELADA)
        val telefonos = (_estado.value as? EstadoAlerta.Finalizada)?.progreso?.llamadas
            ?.map { it.contacto.telefono }
            .orEmpty()
        if (!alertaReal || telefonos.isEmpty()) return
        devoluciones = scope.launch {
            withTimeoutOrNull(MINUTOS_DEVOLUCIONES * 60_000L) {
                alertasRepository.atenderLlamadasDe(telefonos).collect { telefono -> seEntero(telefono) }
            }
        }
    }

    /**
     * Un contacto llamó después del final ("Nadie confirmó"): se enteró. La pantalla pasa a
     * "Matías se enteró" y el historial lo guarda. Pasa, por ejemplo, si llamó mientras la app lo
     * llamaba a él y el celular recién avisó al cortar.
     */
    private suspend fun seEntero(telefono: String) {
        val actual = _estado.value as? EstadoAlerta.Finalizada ?: return
        val progreso = actual.progreso ?: return
        if (actual.resultado == ResultadoEvento.LLAMADA_ATENDIDA) return
        val contacto = progreso.llamadas.map { it.contacto }.firstOrNull { it.telefono == telefono } ?: return
        eventosRepository.actualizarResultado(progreso.eventoId, ResultadoEvento.LLAMADA_ATENDIDA)
        _estado.update { estado ->
            if (estado !is EstadoAlerta.Finalizada) return@update estado
            estado.copy(
                resultado = ResultadoEvento.LLAMADA_ATENDIDA,
                progreso = progreso.copy(contactoQueConfirmo = contacto, resultado = ResultadoEvento.LLAMADA_ATENDIDA),
            )
        }
    }

    private companion object {
        /** Valor mostrado hasta leer los ajustes; se reemplaza en milisegundos. */
        const val SEGUNDOS_INICIALES = 30

        const val MINUTOS_DEVOLUCIONES = 15L
    }
}
