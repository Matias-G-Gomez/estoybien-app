package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.detector.DetectorCaidas
import com.uade.estoybien.domain.detector.UmbralesDetector
import com.uade.estoybien.domain.model.PosibleCaida
import com.uade.estoybien.domain.repository.ActividadRepository
import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.SensoresRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import java.time.Clock
import javax.inject.Inject

/**
 * RF02: aplica el detector a las lecturas de los sensores y descarta los candidatos
 * que ocurren yendo en un vehículo (por ejemplo, una frenada brusca).
 * Si cambia la sensibilidad en Ajustes, el detector se recrea con los nuevos umbrales.
 */
class DetectarCaidaUseCase @Inject constructor(
    private val sensoresRepository: SensoresRepository,
    private val actividadRepository: ActividadRepository,
    private val ajustesRepository: AjustesRepository,
    private val clock: Clock,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<PosibleCaida> =
        ajustesRepository.ajustes
            .map { it.sensibilidad }
            .distinctUntilChanged()
            .flatMapLatest { sensibilidad ->
                val detector = DetectorCaidas(UmbralesDetector.para(sensibilidad))
                sensoresRepository.lecturas().mapNotNull { detector.procesar(it) }
            }
            .mapNotNull { candidato ->
                val actividad = actividadRepository.actividadActual.value
                if (actividad.descartaCaidas) {
                    null
                } else {
                    PosibleCaida(
                        detectadaEn = clock.instant(),
                        magnitudImpactoG = candidato.magnitudImpactoG,
                        actividad = actividad,
                    )
                }
            }
}
