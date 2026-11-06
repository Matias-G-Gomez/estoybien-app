package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.alerta.PoliticaDeEscalamiento
import com.uade.estoybien.domain.model.AvisoContacto
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.EstadoSenal
import com.uade.estoybien.domain.model.EventoCaida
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
import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.AlertasRepository
import com.uade.estoybien.domain.repository.ContactosRepository
import com.uade.estoybien.domain.repository.EstadoSenalRepository
import com.uade.estoybien.domain.repository.EventosRepository
import com.uade.estoybien.domain.repository.PerfilRepository
import com.uade.estoybien.domain.repository.UbicacionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

/**
 * RF04: ejecuta la escalada y deja todo registrado en el historial.
 *
 * Qué paso sigue lo decide [PoliticaDeEscalamiento] (P-10); acá solo se hace cada paso:
 * - **EnviandoSms**: SMS a todos con mensaje, hora, ubicación y datos médicos. Salen en paralelo
 *   con las llamadas y cada uno se reintenta hasta [MAX_REINTENTOS_SMS] veces (RNF12).
 * - **Llamando**: del contacto 1 al último hasta que alguien atiende.
 * - **Emergencia** (P-12): 2.º SMS a los contactos y marcador con el 911 / 107 cargado.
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
        alActualizar: (ProgresoAlerta) -> Unit,
    ): ResultadoEvento {
        val perfil = perfilRepository.perfil.first()
        val contactos = contactosRepository.obtenerContactos().sortedBy { it.prioridad }
        val ajustes = ajustesRepository.ajustes.first()

        val eventoId = eventosRepository.crearEvento(
            EventoCaida(
                fechaHora = caida.detectadaEn,
                actividadDetectada = caida.actividad,
                magnitudImpactoG = caida.magnitudImpactoG,
                resultado = ResultadoEvento.PENDIENTE,
            ),
        )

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
                // P-36: el 1.er SMS espera la ubicación hasta 10 s. La búsqueda sigue mientras dure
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

                var paso = progreso.value.paso
                while (paso !is PasoEscalamiento.Finalizada) {
                    paso = when (val actual = paso) {
                        PasoEscalamiento.EnviandoSms -> {
                            // La llamada no espera a la ubicación; el SMS sí, para incluir el link de mapa.
                            launch {
                                val mensaje = construirMensajeSms.construir(ajustes.textoSms, perfil, caida.detectadaEn, ubicacion.await())
                                contactos.forEachIndexed { indice, contacto ->
                                    launch { enviarSms(eventoId, indice, contacto, mensaje, actualizar) }
                                }
                            }
                            PoliticaDeEscalamiento.despuesDeEnviarSms(estadoSenalRepository.estadoActual())
                        }
                        is PasoEscalamiento.Llamando -> {
                            val resultado = llamar(eventoId, actual.indice, contactos[actual.indice], actualizar)
                            PoliticaDeEscalamiento.despuesDeLlamar(
                                indice = actual.indice,
                                resultado = resultado,
                                cantidadContactos = contactos.size,
                                senal = estadoSenalRepository.estadoActual(),
                            )
                        }
                        PasoEscalamiento.Emergencia -> {
                            // El 2.º SMS solo puede salir con servicio; no demora la llamada al 911.
                            if (contactos.isNotEmpty() && estadoSenalRepository.estadoActual() == EstadoSenal.CON_SERVICIO) {
                                launch { avisarNadieAtendio(eventoId, contactos, perfil, ajustes.numeroEmergencia, ubicacion.await()) }
                            }
                            val abrio = abrirMarcadorEmergencia(eventoId, ajustes.numeroEmergencia, actualizar)
                            PoliticaDeEscalamiento.despuesDeEmergencia(abrio, contactos.size)
                        }
                        is PasoEscalamiento.Finalizada -> actual
                    }
                    val siguiente = paso
                    actualizar { it.copy(paso = siguiente) }
                }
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

        val resultado = PoliticaDeEscalamiento.resultadoFinal(ultimoPaso, progreso.value.smsEnviados)
        eventosRepository.actualizarResultado(eventoId, resultado)
        actualizar { it.copy(resultado = resultado) }
        return resultado
    }

    private suspend fun enviarSms(
        eventoId: Long,
        indice: Int,
        contacto: ContactoEmergencia,
        mensaje: String,
        actualizar: ((ProgresoAlerta) -> ProgresoAlerta) -> Unit,
    ) {
        val intentoId = eventosRepository.registrarIntento(intento(eventoId, contacto, TipoAviso.SMS))
        var reintentos = 0
        while (true) {
            if (alertasRepository.enviarSms(contacto.telefono, mensaje)) {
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
        actualizar { it.copy(llamadas = it.llamadas.conEstado(indice, estado, 0)) }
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
        const val MAX_REINTENTOS_SMS = 3
        const val ESPERA_ENTRE_REINTENTOS_MS = 15_000L
        const val TIMEOUT_UBICACION_MS = 10_000L
        const val TIMEOUT_SEGUIMIENTO_MS = 120_000L
        /** Nombre con el que el intento al 911 / 107 aparece en el historial. */
        const val NOMBRE_EMERGENCIAS = "Emergencias"
    }
}
