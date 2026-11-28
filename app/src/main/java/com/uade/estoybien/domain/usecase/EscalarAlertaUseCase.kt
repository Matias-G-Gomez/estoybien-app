package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.alerta.FrenoCascada
import com.uade.estoybien.domain.alerta.PoliticaDeEscalamiento
import com.uade.estoybien.domain.model.Ajustes
import com.uade.estoybien.domain.model.AvisoContacto
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.EstadoSenal
import com.uade.estoybien.domain.model.IntentoAviso
import com.uade.estoybien.domain.model.NumeroEmergencia
import com.uade.estoybien.domain.model.PasoEscalamiento
import com.uade.estoybien.domain.model.Perfil
import com.uade.estoybien.domain.model.PosibleCaida
import com.uade.estoybien.domain.model.ProgresoAlerta
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.model.ResultadoLlamada
import com.uade.estoybien.domain.model.TipoAviso
import com.uade.estoybien.domain.model.Ubicacion
import com.uade.estoybien.domain.model.aEvento
import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.AlertasRepository
import com.uade.estoybien.domain.repository.ContactosRepository
import com.uade.estoybien.domain.repository.EstadoSenalRepository
import com.uade.estoybien.domain.repository.EventosRepository
import com.uade.estoybien.domain.repository.PerfilRepository
import com.uade.estoybien.domain.repository.UbicacionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import java.time.Clock
import java.time.Instant
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject

/**
 * RF04: ejecuta la escalada y deja todo registrado en el historial.
 *
 * Qué paso sigue lo decide [PoliticaDeEscalamiento] (P-10); acá solo se hace cada paso:
 * - **EnviandoSms**: SMS a todos con mensaje, hora, ubicación y datos médicos. La primera llamada
 *   sale apenas se mandan (la ubicación se espera hasta [TIMEOUT_UBICACION_MS] y cada SMS tiene
 *   [MARGEN_ENVIO_SMS_MS] para salir): a los 5 s como máximo. Si un SMS falla, se reintenta hasta
 *   [MAX_REINTENTOS_SMS] veces (RNF12) en paralelo con las llamadas.
 * - **Llamando**: del contacto 1 al último, 40 s cada uno, aunque alguno parezca atender (puede
 *   ser un contestador).
 * - **Emergencia** (P-12): 2.º SMS a los contactos y botón "Llamar al 911" en la alerta.
 * - **EsperandoVuelta**: pausa de [PAUSA_ENTRE_VUELTAS_MS] sin llamadas y **2.ª vuelta** a todos.
 *   Si la persona toca "Llamar al 911" ([FrenoCascada]) o ya está en una llamada, no se llama más.
 *
 * En paralelo, si un contacto **llama**, la app atiende sola y la cascada se frena: es la
 * confirmación de que alguien se enteró. Si en ese momento la app está llamando a otro, esa
 * llamada termina primero (a los 40 s) para que no se crucen.
 *
 * Si se cancela con avisos ya hechos, les manda el SMS de falsa alarma (P-15).
 */
class EscalarAlertaUseCase @Inject constructor(
    private val perfilRepository: PerfilRepository,
    private val contactosRepository: ContactosRepository,
    private val ajustesRepository: AjustesRepository,
    private val eventosRepository: EventosRepository,
    private val ubicacionRepository: UbicacionRepository,
    private val alertasRepository: AlertasRepository,
    private val estadoSenalRepository: EstadoSenalRepository,
    private val construirMensajeSms: ConstruirMensajeSms,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        caida: PosibleCaida,
        freno: FrenoCascada = FrenoCascada(),
        alActualizar: (ProgresoAlerta) -> Unit,
    ): ResultadoEvento {
        val perfil = perfilRepository.perfil.first()
        val contactos = contactosRepository.obtenerContactos().sortedBy { it.prioridad }
        val ajustes = ajustesRepository.ajustes.first()

        val eventoId = eventosRepository.crearEvento(caida.aEvento(ResultadoEvento.PENDIENTE))

        val avisos = contactos.map { AvisoContacto(it) }
        val progreso = MutableStateFlow(
            ProgresoAlerta(
                eventoId = eventoId,
                sms = avisos,
                llamadas = avisos,
                paso = PoliticaDeEscalamiento.primerPaso(contactos.size),
                numeroEmergencia = ajustes.numeroEmergencia,
            ),
        )
        val actualizar: ((ProgresoAlerta) -> ProgresoAlerta) -> Unit = { cambio ->
            alActualizar(progreso.updateAndGet(cambio))
        }
        alActualizar(progreso.value)

        val ultimoPaso = try {
            coroutineScope {
                // P-36: el 1.er SMS espera la ubicación hasta 4 s. La búsqueda sigue mientras dure
                // la alerta y, si llega tarde, va en un SMS de seguimiento.
                val busqueda = async {
                    withTimeoutOrNull(TIMEOUT_SEGUIMIENTO_MS) { ubicacionRepository.obtenerUbicacionActual() }
                }
                val ubicacion = async {
                    val obtenida = withTimeoutOrNull(TIMEOUT_UBICACION_MS) { busqueda.await() }
                    if (obtenida != null) eventosRepository.actualizarUbicacion(eventoId, obtenida)
                    actualizar { it.copy(buscandoUbicacion = false, ubicacion = obtenida) }
                    obtenida
                }
                launch {
                    if (ubicacion.await() != null) return@launch
                    val tardia = busqueda.await() ?: return@launch
                    eventosRepository.actualizarUbicacion(eventoId, tardia)
                    actualizar { it.copy(ubicacion = tardia) }
                    enviarUnaVez(eventoId, contactos, construirMensajeSms.seguimientoUbicacion(perfil, tardia))
                }

                // Se empieza a escuchar antes de la primera llamada, para no perder ninguna.
                val telefonos = contactos.map { it.telefono }
                val llamo = AtomicReference<ContactoEmergencia?>(null)
                val escucha = if (telefonos.isEmpty()) {
                    null
                } else {
                    launch {
                        val telefono = alertasRepository.atenderLlamadasDe(telefonos).first()
                        llamo.set(contactos.first { it.telefono == telefono })
                    }
                }
                // Los SMS se lanzan en este alcance: siguen saliendo aunque la cascada se frene.
                val paso = ejecutarCascada(this, eventoId, caida, perfil, contactos, ajustes, ubicacion, progreso, llamo, freno, actualizar)
                escucha?.cancel()
                actualizar { it.copy(paso = paso) }
                // Primero se resuelve el 1.er SMS (depende de la búsqueda); después, terminada la
                // alerta, se deja de buscar para no demorar la pantalla final ni gastar batería.
                ubicacion.join()
                busqueda.cancel()
                paso
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) {
                eventosRepository.actualizarResultado(eventoId, ResultadoEvento.CANCELADA)
                avisarFalsaAlarma(eventoId, progreso.value.contactosAvisados, perfil, caida.detectadaEn)
            }
            throw e
        }

        val resultado = PoliticaDeEscalamiento.resultadoFinal(
            paso = ultimoPaso,
            smsEnviados = progreso.value.smsEnviados,
            algunaAtendida = progreso.value.atendieron.isNotEmpty(),
        )
        eventosRepository.actualizarResultado(eventoId, resultado)
        actualizar { it.copy(resultado = resultado) }
        return resultado
    }

    /** La escalada paso a paso, según [PoliticaDeEscalamiento]. */
    private suspend fun ejecutarCascada(
        alcance: CoroutineScope,
        eventoId: Long,
        caida: PosibleCaida,
        perfil: Perfil?,
        contactos: List<ContactoEmergencia>,
        ajustes: Ajustes,
        ubicacion: Deferred<Ubicacion?>,
        progreso: MutableStateFlow<ProgresoAlerta>,
        llamo: AtomicReference<ContactoEmergencia?>,
        freno: FrenoCascada,
        actualizar: ((ProgresoAlerta) -> ProgresoAlerta) -> Unit,
    ): PasoEscalamiento.Finalizada {
        var paso = progreso.value.paso
        while (true) {
            // Si un contacto llamó, se frena acá, entre paso y paso: la llamada en curso ya terminó
            // y no se cruza con la del contacto. yield() deja llegar un aviso recién emitido.
            yield()
            llamo.get()?.let { contacto -> return confirmar(eventoId, contacto, actualizar) }
            paso = when (val actual = paso) {
                is PasoEscalamiento.Finalizada -> return actual
                PasoEscalamiento.EnviandoSms -> {
                    // El SMS espera la ubicación (hasta TIMEOUT_UBICACION_MS) para incluir el link
                    // del mapa. La primera llamada sale apenas se mandan los SMS: cuando suena el
                    // teléfono, el mensaje ya está llegando (qué pasó, dónde y "llamá, la app atiende
                    // sola"). Se le da a cada SMS hasta MARGEN_ENVIO_SMS_MS para salir; los reintentos
                    // de uno que falló no demoran las llamadas.
                    val mensajeListo = CompletableDeferred<Unit>()
                    val primerosIntentos = contactos.map { CompletableDeferred<Unit>() }
                    alcance.launch {
                        val mensaje = construirMensajeSms.construir(perfil, caida.detectadaEn, ubicacion.await())
                        contactos.forEachIndexed { indice, contacto ->
                            launch {
                                enviarSms(eventoId, indice, contacto, mensaje, actualizar) {
                                    primerosIntentos[indice].complete(Unit)
                                }
                            }
                        }
                        mensajeListo.complete(Unit)
                    }
                    mensajeListo.await()
                    withTimeoutOrNull(MARGEN_ENVIO_SMS_MS) { primerosIntentos.awaitAll() }
                    PoliticaDeEscalamiento.despuesDeEnviarSms(estadoSenalRepository.estadoActual())
                }
                is PasoEscalamiento.Llamando -> {
                    if (freno.activo || alertasRepository.hayLlamadaEnCurso()) {
                        // La persona tocó "Llamar al 911" o ya está hablando (por ejemplo, con el
                        // 911): no se llama a nadie más, para no dejar esa llamada en espera.
                        PoliticaDeEscalamiento.sinLlamarMas(actual.vuelta)
                    } else {
                        val resultado = llamar(eventoId, actual.indice, contactos[actual.indice], actualizar)
                        // Si el contacto llamó mientras sonaba la llamada de la app (llamada en espera),
                        // algunos celulares (Samsung A70) recién avisan cuando esa llamada termina:
                        // se espera un momento antes de pasar al siguiente o al 911.
                        delay(ESPERA_TRAS_LLAMADA_MS)
                        PoliticaDeEscalamiento.despuesDeLlamar(
                            indice = actual.indice,
                            resultado = resultado,
                            cantidadContactos = contactos.size,
                            senal = estadoSenalRepository.estadoActual(),
                            vuelta = actual.vuelta,
                        )
                    }
                }
                is PasoEscalamiento.EsperandoVuelta -> {
                    // Pausa sin llamadas: la persona ve "Ya estoy bien" y "Llamar al 911", y un
                    // contacto puede devolver la llamada con la línea libre.
                    esperarVuelta(llamo, freno)
                    if (freno.activo || alertasRepository.hayLlamadaEnCurso()) {
                        PoliticaDeEscalamiento.sinLlamarMas(actual.vuelta)
                    } else {
                        PoliticaDeEscalamiento.despuesDeEsperar(actual.vuelta, estadoSenalRepository.estadoActual())
                    }
                }
                PasoEscalamiento.Emergencia -> {
                    // El 2.º SMS solo puede salir con servicio; no demora el paso del 911.
                    if (contactos.isNotEmpty() && estadoSenalRepository.estadoActual() == EstadoSenal.CON_SERVICIO) {
                        alcance.launch { avisarNadieAtendio(eventoId, contactos, perfil, ajustes.numeroEmergencia, ubicacion.await()) }
                    }
                    val abrio = abrirMarcadorEmergencia(eventoId, ajustes.numeroEmergencia, actualizar)
                    PoliticaDeEscalamiento.despuesDeEmergencia(
                        abrioMarcador = abrio,
                        cantidadContactos = contactos.size,
                        senal = estadoSenalRepository.estadoActual(),
                        frenada = freno.activo,
                    )
                }
            }
            val siguiente = paso
            actualizar { it.copy(paso = siguiente) }
        }
    }

    /** Espera [PAUSA_ENTRE_VUELTAS_MS], o menos si un contacto llama o la persona toca el 911. */
    private suspend fun esperarVuelta(llamo: AtomicReference<ContactoEmergencia?>, freno: FrenoCascada) {
        var restante = PAUSA_ENTRE_VUELTAS_MS
        while (restante > 0 && llamo.get() == null && !freno.activo) {
            delay(PASO_PAUSA_MS)
            restante -= PASO_PAUSA_MS
        }
    }

    /** Un contacto llamó (la app atiende sola): alguien se enteró. */
    private suspend fun confirmar(
        eventoId: Long,
        contacto: ContactoEmergencia,
        actualizar: ((ProgresoAlerta) -> ProgresoAlerta) -> Unit,
    ): PasoEscalamiento.Finalizada {
        eventosRepository.registrarIntento(intento(eventoId, contacto, TipoAviso.LLAMADA).copy(estado = EstadoAviso.ATENDIDA))
        actualizar { it.copy(contactoQueConfirmo = contacto) }
        return PoliticaDeEscalamiento.alConfirmar()
    }

    private suspend fun enviarSms(
        eventoId: Long,
        indice: Int,
        contacto: ContactoEmergencia,
        mensaje: String,
        actualizar: ((ProgresoAlerta) -> ProgresoAlerta) -> Unit,
        alPrimerIntento: () -> Unit = {},
    ) {
        val intentoId = eventosRepository.registrarIntento(intento(eventoId, contacto, TipoAviso.SMS))
        var reintentos = 0
        while (true) {
            val enviado = alertasRepository.enviarSms(contacto.telefono, mensaje)
            // Salió o falló el 1.er intento: la cascada ya puede llamar.
            alPrimerIntento()
            if (enviado) {
                eventosRepository.actualizarIntento(intentoId, EstadoAviso.ENVIADO, reintentos)
                actualizar { it.copy(sms = it.sms.conEstado(indice, EstadoAviso.ENVIADO, reintentos)) }
                return
            }
            if (reintentos == MAX_REINTENTOS_SMS) {
                eventosRepository.actualizarIntento(intentoId, EstadoAviso.FALLIDO, reintentos)
                actualizar { it.copy(sms = it.sms.conEstado(indice, EstadoAviso.FALLIDO, reintentos)) }
                return
            }
            reintentos++
            eventosRepository.actualizarIntento(intentoId, EstadoAviso.PENDIENTE, reintentos)
            actualizar { it.copy(sms = it.sms.conEstado(indice, EstadoAviso.PENDIENTE, reintentos)) }
            delay(ESPERA_ENTRE_REINTENTOS_MS * reintentos)
        }
    }

    private suspend fun llamar(
        eventoId: Long,
        indice: Int,
        contacto: ContactoEmergencia,
        actualizar: ((ProgresoAlerta) -> ProgresoAlerta) -> Unit,
    ): ResultadoLlamada {
        val intentoId = eventosRepository.registrarIntento(intento(eventoId, contacto, TipoAviso.LLAMADA))
        val resultado = alertasRepository.llamar(contacto.telefono)
        val estado = when (resultado) {
            ResultadoLlamada.ATENDIDA -> EstadoAviso.ATENDIDA
            ResultadoLlamada.NO_ATENDIDA -> EstadoAviso.NO_ATENDIDA
            ResultadoLlamada.FALLIDA -> EstadoAviso.FALLIDO
        }
        eventosRepository.actualizarIntento(intentoId, estado, 0)
        actualizar { actual ->
            // En la 2.ª vuelta no se pierde que atendió en la 1.ª: define el final "Juan atendió".
            val previo = actual.llamadas[indice].estado
            val mostrar = if (previo == EstadoAviso.ATENDIDA) previo else estado
            actual.copy(llamadas = actual.llamadas.conEstado(indice, mostrar, 0))
        }
        return resultado
    }

    private suspend fun abrirMarcadorEmergencia(
        eventoId: Long,
        numero: NumeroEmergencia,
        actualizar: ((ProgresoAlerta) -> ProgresoAlerta) -> Unit,
    ): Boolean {
        actualizar { it.copy(emergencia = EstadoAviso.PENDIENTE) }
        val intentoId = eventosRepository.registrarIntento(
            IntentoAviso(
                eventoId = eventoId,
                contactoId = null,
                nombreContacto = NOMBRE_EMERGENCIAS,
                telefonoContacto = numero.numero,
                tipo = TipoAviso.EMERGENCIA,
                estado = EstadoAviso.PENDIENTE,
                fechaHora = clock.instant(),
            ),
        )
        val abrio = alertasRepository.abrirMarcadorEmergencia(numero.numero)
        val estado = if (abrio) EstadoAviso.ENVIADO else EstadoAviso.FALLIDO
        eventosRepository.actualizarIntento(intentoId, estado, 0)
        actualizar { it.copy(emergencia = estado) }
        return abrio
    }

    /** Un solo intento por contacto: la escalada no se demora esperando estos SMS. */
    private suspend fun avisarNadieAtendio(
        eventoId: Long,
        contactos: List<ContactoEmergencia>,
        perfil: Perfil?,
        numero: NumeroEmergencia,
        ubicacion: Ubicacion?,
    ) {
        enviarUnaVez(eventoId, contactos, construirMensajeSms.nadieAtendio(perfil, numero, ubicacion))
    }

    private suspend fun avisarFalsaAlarma(
        eventoId: Long,
        avisados: List<ContactoEmergencia>,
        perfil: Perfil?,
        horaAlerta: Instant,
    ) {
        if (avisados.isEmpty()) return
        enviarUnaVez(eventoId, avisados, construirMensajeSms.falsaAlarma(perfil, horaAlerta))
    }

    private suspend fun enviarUnaVez(eventoId: Long, contactos: List<ContactoEmergencia>, mensaje: String) =
        coroutineScope {
            contactos.forEach { contacto ->
                launch {
                    val intentoId = eventosRepository.registrarIntento(intento(eventoId, contacto, TipoAviso.SMS))
                    val enviado = alertasRepository.enviarSms(contacto.telefono, mensaje)
                    eventosRepository.actualizarIntento(intentoId, if (enviado) EstadoAviso.ENVIADO else EstadoAviso.FALLIDO, 0)
                }
            }
        }

    private fun intento(eventoId: Long, contacto: ContactoEmergencia, tipo: TipoAviso) = IntentoAviso(
        eventoId = eventoId,
        contactoId = contacto.id,
        nombreContacto = contacto.nombre,
        telefonoContacto = contacto.telefono,
        tipo = tipo,
        estado = EstadoAviso.PENDIENTE,
        fechaHora = clock.instant(),
    )

    private fun List<AvisoContacto>.conEstado(indice: Int, estado: EstadoAviso, reintentos: Int) =
        mapIndexed { i, aviso -> if (i == indice) aviso.copy(estado = estado, reintentos = reintentos) else aviso }

    companion object {
        /** Margen después de cada llamada para que llegue el aviso de un contacto que llamó (P-78). */
        const val ESPERA_TRAS_LLAMADA_MS = 2_000L

        /**
         * Una vez armado el mensaje, cuánto espera la primera llamada a que salgan los SMS. Si la red
         * demora más, se llama igual y el SMS sigue saliendo en paralelo. Con la ubicación, la
         * primera llamada sale a los 5 s como máximo.
         */
        const val MARGEN_ENVIO_SMS_MS = 1_000L

        /** Pausa entre la 1.ª y la 2.ª vuelta de llamadas. */
        const val PAUSA_ENTRE_VUELTAS_MS = 20_000L
        private const val PASO_PAUSA_MS = 500L

        const val MAX_REINTENTOS_SMS = 3
        const val ESPERA_ENTRE_REINTENTOS_MS = 15_000L
        /** El 1.er SMS espera la ubicación hasta acá; si llega después, va en un SMS de seguimiento. */
        const val TIMEOUT_UBICACION_MS = 4_000L
        const val TIMEOUT_SEGUIMIENTO_MS = 120_000L
        /** Nombre con el que el intento al 911 / 107 aparece en el historial. */
        const val NOMBRE_EMERGENCIAS = "Emergencias"
    }
}
