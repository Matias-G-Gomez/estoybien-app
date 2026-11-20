package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.detector.SimuladorLecturas
import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.Ajustes
import com.uade.estoybien.domain.model.LecturaSensor
import com.uade.estoybien.domain.model.Sensibilidad
import com.uade.estoybien.domain.repository.ActividadRepository
import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.SensoresRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** P-70: el contexto que el caso de uso le suma al detector (RF02). */
class DetectarCaidaUseCaseTest {

    private val hora = Instant.parse("2026-11-04T13:30:00Z")
    private val caida = SimuladorLecturas().reposo().caida(impactoG = 2.7f).lecturas

    private fun detectar(
        lecturas: List<LecturaSensor> = caida,
        actividad: Actividad = Actividad.QUIETO,
        sensibilidad: Sensibilidad = Sensibilidad.MEDIA,
    ) = DetectarCaidaUseCase(
        sensoresRepository = FakeSensores(lecturas),
        actividadRepository = FakeActividad(actividad),
        ajustesRepository = FakeAjustes(Ajustes(sensibilidad = sensibilidad)),
        clock = Clock.fixed(hora, ZoneOffset.UTC),
    )()

    @Test
    fun `una caida informa la hora y la actividad`() = runTest {
        val posible = detectar(actividad = Actividad.A_PIE).toList().single()

        assertEquals(hora, posible.detectadaEn)
        assertEquals(Actividad.A_PIE, posible.actividad)
        assertEquals(2.7f, posible.magnitudImpactoG, 0.01f)
    }

    @Test
    fun `yendo en un vehiculo se descarta`() = runTest {
        assertTrue(detectar(actividad = Actividad.EN_VEHICULO).toList().isEmpty())
    }

    @Test
    fun `en bicicleta no se descarta`() = runTest {
        assertEquals(1, detectar(actividad = Actividad.EN_BICICLETA).toList().size)
    }

    @Test
    fun `usa la sensibilidad de los ajustes`() = runTest {
        assertEquals(1, detectar(sensibilidad = Sensibilidad.MEDIA).toList().size)
        assertTrue(detectar(sensibilidad = Sensibilidad.BAJA).toList().isEmpty())
    }

    private class FakeSensores(private val lecturas: List<LecturaSensor>) : SensoresRepository {
        override fun lecturas(): Flow<LecturaSensor> = lecturas.asFlow()
        override fun acelerometroDisponible() = true
        override fun usaSensoresWakeUp() = true
    }

    private class FakeActividad(actividad: Actividad) : ActividadRepository {
        override val actividadActual: StateFlow<Actividad> = MutableStateFlow(actividad)
        override suspend fun iniciar() = Unit
        override fun detener() = Unit
    }

    private class FakeAjustes(ajustes: Ajustes) : AjustesRepository {
        override val ajustes: Flow<Ajustes> = flowOf(ajustes)
        override suspend fun actualizar(cambio: (Ajustes) -> Ajustes) = Unit
    }
}
