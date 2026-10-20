package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.model.AvisoContacto
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.IntentoAviso
import com.uade.estoybien.domain.model.ModoAlerta
import com.uade.estoybien.domain.model.PosibleCaida
import com.uade.estoybien.domain.model.ProgresoAlerta
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.model.ResultadoLlamada
import com.uade.estoybien.domain.model.TipoAviso
import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.AlertasRepository
import com.uade.estoybien.domain.repository.ContactosRepository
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
import javax.inject.Inject

/**
 * RF04: avisa a los contactos de emergencia y deja todo registrado en el historial.
 *
 * - [ModoAlerta.SMS]: SMS a todos con mensaje, hora, ubicación y datos médicos.
 * - [ModoAlerta.LLAMADA]: llama del contacto 1 al último hasta que alguien atiende y,
 *   en paralelo, envía el mismo SMS a todos.
 *
 * Cada SMS fallido se reintenta hasta [MAX_REINTENTOS_SMS] veces (RNF12).
 */
class EnviarAlertaUseCase @Inject constructor(
    private val perfilRepository: PerfilRepository,
    private val contactosRepository: ContactosRepository,
    private val ajustesRepository: AjustesRepository,
    private val eventosRepository: EventosRepository,
    private val ubicacionRepository: UbicacionRepository,
    private val alertasRepository: AlertasRepository,
    private val construirMensajeSms: ConstruirMensajeSms,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        caida: PosibleCaida,
        modo: ModoAlerta,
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
                modo = modo,
                sms = avisos,
                llamadas = if (modo == ModoAlerta.LLAMADA) avisos else emptyList(),
            ),
        )
        val actualizar: ((ProgresoAlerta) -> ProgresoAlerta) -> Unit = { cambio ->
            alActualizar(progreso.updateAndGet(cambio))
        }
        alActualizar(progreso.value)

        try {
            coroutineScope {
                val ubicacion = async {
                    val obtenida = withTimeoutOrNull(TIMEOUT_UBICACION_MS) {
                        ubicacionRepository.obtenerUbicacionActual()
                    }
                    if (obtenida != null) eventosRepository.actualizarUbicacion(eventoId, obtenida)
                    actualizar { it.copy(buscandoUbicacion = false, ubicacion = obtenida) }
                    obtenida
                }

                // La llamada no espera a la ubicación; el SMS sí, para incluir el link de mapa.
                launch {
                    val mensaje = construirMensajeSms.construir(ajustes.textoSms, perfil, caida.detectadaEn, ubicacion.await())
                    contactos.forEachIndexed { indice, contacto ->
                        launch { enviarSms(eventoId, indice, contacto, mensaje, actualizar) }
                    }
                }

                if (modo == ModoAlerta.LLAMADA) llamarEnCascada(eventoId, contactos, actualizar)
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) {
                eventosRepository.actualizarResultado(eventoId, ResultadoEvento.CANCELADA)
            }
            throw e
        }

        val final = progreso.value
        val resultado = when {
            modo == ModoAlerta.LLAMADA && final.contactoQueAtendio != null -> ResultadoEvento.LLAMADA_ATENDIDA
            modo == ModoAlerta.LLAMADA -> ResultadoEvento.NADIE_ATENDIO
            final.smsEnviados > 0 -> ResultadoEvento.SMS_ENVIADO
            else -> ResultadoEvento.AVISO_FALLIDO
        }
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

    private suspend fun llamarEnCascada(
        eventoId: Long,
        contactos: List<ContactoEmergencia>,
        actualizar: ((ProgresoAlerta) -> ProgresoAlerta) -> Unit,
    ) {
        for ((indice, contacto) in contactos.withIndex()) {
            actualizar { it.copy(llamadaActual = indice) }
            val intentoId = eventosRepository.registrarIntento(intento(eventoId, contacto, TipoAviso.LLAMADA))
            val resultado = alertasRepository.llamar(contacto.telefono)
            val estado = when (resultado) {
                ResultadoLlamada.ATENDIDA -> EstadoAviso.ATENDIDA
                ResultadoLlamada.NO_ATENDIDA -> EstadoAviso.NO_ATENDIDA
                ResultadoLlamada.FALLIDA -> EstadoAviso.FALLIDO
            }
            eventosRepository.actualizarIntento(intentoId, estado, 0)
            actualizar { it.copy(llamadas = it.llamadas.conEstado(indice, estado, 0)) }
            if (resultado == ResultadoLlamada.ATENDIDA) break
        }
        actualizar { it.copy(llamadaActual = null) }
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
        const val TIMEOUT_UBICACION_MS = 15_000L
    }
}
