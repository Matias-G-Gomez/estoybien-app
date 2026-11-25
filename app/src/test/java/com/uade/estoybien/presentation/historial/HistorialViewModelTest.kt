package com.uade.estoybien.presentation.historial

import app.cash.turbine.test
import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.IntentoAviso
import com.uade.estoybien.domain.model.OrigenAlerta
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.model.Ubicacion
import com.uade.estoybien.domain.repository.EventosRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HistorialViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fakeRepo = FakeEventosRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `inicialmente emite Vacio si no hay eventos`() = runTest(testDispatcher) {
        val viewModel = HistorialViewModel(fakeRepo)

        viewModel.estado.test {
            assertEquals(HistorialUiState.Cargando, awaitItem())
            assertTrue(awaitItem() is HistorialUiState.Vacio)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `emite Contenido con metricas correctas si hay eventos`() = runTest(testDispatcher) {
        fakeRepo.eventosFlow.value = listOf(
            EventoCaida(
                id = 1,
                fechaHora = Instant.now(),
                actividadDetectada = Actividad.A_PIE,
                magnitudImpactoG = 2.5f,
                resultado = ResultadoEvento.LLAMADA_ATENDIDA,
            ),
            EventoCaida(
                id = 2,
                fechaHora = Instant.now(),
                actividadDetectada = Actividad.QUIETO,
                magnitudImpactoG = 1.0f,
                resultado = ResultadoEvento.FALSA_ALARMA,
            ),
        )

        val viewModel = HistorialViewModel(fakeRepo)

        viewModel.estado.test {
            assertEquals(HistorialUiState.Cargando, awaitItem())
            val item = awaitItem()
            assertTrue(item is HistorialUiState.Contenido)
            val contenido = item as HistorialUiState.Contenido
            assertEquals(2, contenido.totalEventos)
            assertEquals(1, contenido.falsasAlarmas)
            assertEquals(1, contenido.alertasReales)
            assertEquals(2, contenido.eventos.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `las pruebas se listan pero no suman como aviso ni como falsa alarma`() = runTest(testDispatcher) {
        fakeRepo.eventosFlow.value = listOf(
            EventoCaida(
                id = 1,
                fechaHora = Instant.now(),
                actividadDetectada = Actividad.DESCONOCIDA,
                magnitudImpactoG = 0f,
                resultado = ResultadoEvento.FALSA_ALARMA,
                esPrueba = true,
            ),
            EventoCaida(
                id = 2,
                fechaHora = Instant.now(),
                actividadDetectada = Actividad.DESCONOCIDA,
                magnitudImpactoG = 0f,
                resultado = ResultadoEvento.SMS_ENVIADO,
                origen = OrigenAlerta.MANUAL,
            ),
        )

        val viewModel = HistorialViewModel(fakeRepo)

        viewModel.estado.test {
            assertEquals(HistorialUiState.Cargando, awaitItem())
            val contenido = awaitItem() as HistorialUiState.Contenido
            assertEquals(2, contenido.eventos.size)
            assertEquals(0, contenido.falsasAlarmas)
            assertEquals(1, contenido.alertasReales)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private class FakeEventosRepository : EventosRepository {
        val eventosFlow = MutableStateFlow<List<EventoCaida>>(emptyList())

        override val eventos: Flow<List<EventoCaida>> = eventosFlow

        override fun observarEvento(id: Long): Flow<EventoCaida?> =
            eventosFlow.map { lista -> lista.firstOrNull { it.id == id } }

        override suspend fun crearEvento(evento: EventoCaida): Long = 1L
        override suspend fun actualizarResultado(eventoId: Long, resultado: ResultadoEvento) {}
        override suspend fun actualizarUbicacion(eventoId: Long, ubicacion: Ubicacion) {}
        override suspend fun registrarIntento(intento: IntentoAviso): Long = 1L
        override suspend fun actualizarIntento(intentoId: Long, estado: com.uade.estoybien.domain.model.EstadoAviso, reintentos: Int) {}
    }
}
