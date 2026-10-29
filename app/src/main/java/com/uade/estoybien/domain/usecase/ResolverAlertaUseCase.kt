package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.PosibleCaida
import com.uade.estoybien.domain.model.ProgresoAlerta
import com.uade.estoybien.domain.model.RespuestaAlerta
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.repository.EventosRepository
import javax.inject.Inject

/**
 * RF03: decide qué hacer con la respuesta de "¿Te caíste?".
 * "Estoy bien" registra una falsa alarma; "Me caí" y sin respuesta disparan la misma
 * escalada: SMS a todos, llamadas en cascada y, si nadie atiende, emergencias.
 */
class ResolverAlertaUseCase @Inject constructor(
    private val eventosRepository: EventosRepository,
    private val escalarAlerta: EscalarAlertaUseCase,
) {
    suspend operator fun invoke(
        caida: PosibleCaida,
        respuesta: RespuestaAlerta,
        alActualizar: (ProgresoAlerta) -> Unit,
    ): ResultadoEvento = when (respuesta) {
        RespuestaAlerta.ESTOY_BIEN -> {
            eventosRepository.crearEvento(
                EventoCaida(
                    fechaHora = caida.detectadaEn,
                    actividadDetectada = caida.actividad,
                    magnitudImpactoG = caida.magnitudImpactoG,
                    resultado = ResultadoEvento.FALSA_ALARMA,
                ),
            )
            ResultadoEvento.FALSA_ALARMA
        }
        RespuestaAlerta.ME_CAI, RespuestaAlerta.SIN_RESPUESTA -> escalarAlerta(caida, alActualizar)
    }
}
