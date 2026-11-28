package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.alerta.FrenoCascada
import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.Ajustes
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.EstadoSenal
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.IntentoAviso
import com.uade.estoybien.domain.model.NumeroEmergencia
import com.uade.estoybien.domain.model.OrigenAlerta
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/**
 * P-71: la escalada completa con fakes y tiempo virtual (los reintentos de 15 s no demoran el test).
 * Ninguno de estos tests toca el teléfono: el "marcador" y los SMS son listas en memoria.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EscalarAlertaUseCaseTest {

    private val hora = Instant.parse("2026-10-20T13:30:00Z")
    private val clock = Clock.fixed(hora, ZoneId.of("America/Argentina/Buenos_Aires"))
    private val caida = PosibleCaida(hora, magnitudImpactoG = 3f, actividad = Actividad.QUIETO)

    private val juan = ContactoEmergencia(id = 1, nombre = "Juan", telefono = "1111", prioridad = 1)
    private val ana = ContactoEmergencia(id = 2, nombre = "Ana", telefono = "2222", prioridad = 2)
    private val luis = ContactoEmergencia(id = 3, nombre = "Luis", telefono = "3333", prioridad = 3)

    private val alertas = FakeAlertas()
    private val eventos = FakeEventos()
    private val senal = FakeSenal()
    private val ubicacion = FakeUbicacion()
    private val progresos = mutableListOf<ProgresoAlerta>()

    /** Sin confirmación se llama dos veces a todos, en orden. */
    private val dosVueltas = listOf("1111", "2222", "3333", "1111", "2222", "3333")

    private fun escalar(
        contactos: List<ContactoEmergencia> = listOf(juan, ana, luis),
        ajustes: Ajustes = Ajustes(),
    ) = EscalarAlertaUseCase(
        perfilRepository = FakePerfil(Perfil(nombre = "Rosa")),
        contactosRepository = FakeContactos(contactos),
        ajustesRepository = FakeAjustes(ajustes),
        eventosRepository = eventos,
        ubicacionRepository = ubicacion,
        alertasRepository = alertas,
        estadoSenalRepository = senal,
        construirMensajeSms = ConstruirMensajeSms(clock),
        clock = clock,
    )

    private suspend fun TestScope.ejecutar(
        contactos: List<ContactoEmergencia> = listOf(juan, ana, luis),
        ajustes: Ajustes = Ajustes(),
    ): ResultadoEvento {
        val resultado = escalar(contactos, ajustes)(caida) { progresos += it }
        advanceUntilIdle()
        return resultado
    }

    @Test
    fun `si un contacto devuelve la llamada se frena la cascada`() = runTest {
        alertas.devuelveLaLlamada = "1111"

        val resultado = ejecutar()

        assertEquals(ResultadoEvento.LLAMADA_ATENDIDA, resultado)
        assertEquals(listOf("1111"), alertas.llamadas)
        assertEquals(setOf("1111", "2222", "3333"), alertas.smsA().toSet())
        assertTrue(alertas.marcador.isEmpty())
        assertEquals(ResultadoEvento.LLAMADA_ATENDIDA, eventos.resultado)
        assertEquals(juan, progresos.last().contactoQueConfirmo)
    }

    @Test
    fun `la devolucion del tercero frena despues de llamar en orden`() = runTest {
        alertas.devuelveLaLlamada = "3333"

        val resultado = ejecutar()

        assertEquals(ResultadoEvento.LLAMADA_ATENDIDA, resultado)
        assertEquals(listOf("1111", "2222", "3333"), alertas.llamadas)
        assertTrue(alertas.marcador.isEmpty())
        assertEquals(luis, progresos.last().contactoQueConfirmo)
    }

    /**
     * P-78: una llamada que "parece atendida" puede ser el contestador; no frena la cascada.
     * El final dice que atendió (no "Nadie confirmó"), pero igual se ofrece el 911.
     */
    @Test
    fun `aunque parezca atendida llama a todos, ofrece el 911 y termina como atendio sin confirmar`() = runTest {
        alertas.respuestas["1111"] = ResultadoLlamada.ATENDIDA

        val resultado = ejecutar()

        assertEquals(ResultadoEvento.ATENDIO_SIN_CONFIRMAR, resultado)
        assertEquals(ResultadoEvento.ATENDIO_SIN_CONFIRMAR, eventos.resultado)
        assertEquals(listOf(juan), progresos.last().atendieron)
        assertEquals(dosVueltas, alertas.llamadas)
        assertEquals(listOf("911"), alertas.marcador)
        assertNull(progresos.last().contactoQueConfirmo)
    }

    @Test
    fun `si nadie atiende manda el segundo SMS y abre el marcador de emergencias`() = runTest {
        val resultado = ejecutar()

        assertEquals(ResultadoEvento.EMERGENCIAS, resultado)
        assertEquals(dosVueltas, alertas.llamadas)
        assertEquals(listOf("911"), alertas.marcador)
        val segundos = alertas.sms.filter { it.second.contains("nadie nos devolvió la llamada") }
        assertEquals(setOf("1111", "2222", "3333"), segundos.map { it.first }.toSet())
        assertTrue(segundos.first().second.contains("llamá al 911"))
        val emergencia = eventos.intentos.single { it.tipo == TipoAviso.EMERGENCIA }
        assertEquals(EstadoAviso.ENVIADO, emergencia.estado)
        assertEquals(EstadoAviso.ENVIADO, progresos.last().emergencia)
    }

    @Test
    fun `usa el numero de emergencias elegido en ajustes`() = runTest {
        ejecutar(ajustes = Ajustes(numeroEmergencia = NumeroEmergencia.SAME_107))

        assertEquals(listOf("107"), alertas.marcador)
    }

    @Test
    fun `sin contactos va directo a emergencias`() = runTest {
        val resultado = ejecutar(contactos = emptyList())

        assertEquals(ResultadoEvento.EMERGENCIAS, resultado)
        assertTrue(alertas.sms.isEmpty())
        assertTrue(alertas.llamadas.isEmpty())
        assertEquals(listOf("911"), alertas.marcador)
    }

    @Test
    fun `sin contactos y sin poder abrir el marcador no se pudo avisar`() = runTest {
        alertas.marcadorDisponible = false

        val resultado = ejecutar(contactos = emptyList())

        assertEquals(ResultadoEvento.AVISO_FALLIDO, resultado)
    }

    @Test
    fun `en solo emergencias no llama a los contactos y va al 911`() = runTest {
        senal.estado = EstadoSenal.SOLO_EMERGENCIAS
        alertas.smsDisponible = false

        val resultado = ejecutar()

        assertEquals(ResultadoEvento.EMERGENCIAS, resultado)
        assertTrue(alertas.llamadas.isEmpty())
        assertEquals(listOf("911"), alertas.marcador)
        // Sin servicio el 2.º SMS no sale: ni se intenta.
        assertTrue(alertas.sms.none { it.second.contains("nadie atendió") })
    }

    @Test
    fun `sin senal no llama ni abre el marcador y reintenta los SMS`() = runTest {
        senal.estado = EstadoSenal.SIN_SERVICIO
        alertas.smsDisponible = false

        val resultado = ejecutar()

        assertEquals(ResultadoEvento.AVISO_FALLIDO, resultado)
        assertTrue(alertas.llamadas.isEmpty())
        assertTrue(alertas.marcador.isEmpty())
        // 1 intento + 3 reintentos por contacto.
        assertEquals(4 * 3, alertas.sms.size)
        assertTrue(eventos.intentos.filter { it.tipo == TipoAviso.SMS }.all { it.estado == EstadoAviso.FALLIDO && it.reintentos == 3 })
    }

    @Test
    fun `sin senal pero con algun SMS enviado queda como SMS enviado`() = runTest {
        senal.estado = EstadoSenal.SIN_SERVICIO

        val resultado = ejecutar()

        assertEquals(ResultadoEvento.SMS_ENVIADO, resultado)
        assertTrue(alertas.llamadas.isEmpty())
    }

    @Test
    fun `cancelar durante una llamada avisa la falsa alarma a quienes ya se enteraron`() = runTest {
        alertas.llamadaQueNoTermina = "2222"
        alertas.smsFallan += "3333"

        val trabajo = launch { escalar()(caida) { progresos += it } }
        advanceUntilIdle()
        assertEquals(listOf("1111", "2222"), alertas.llamadas)

        trabajo.cancel()
        advanceUntilIdle()

        assertEquals(ResultadoEvento.CANCELADA, eventos.resultado)
        val falsaAlarma = alertas.sms.filter { it.second.contains("falsa alarma") }
        // Juan: SMS y llamada. Ana: SMS (su llamada no terminó). Luis: su SMS nunca salió.
        assertEquals(setOf("1111", "2222"), falsaAlarma.map { it.first }.toSet())
        assertTrue(falsaAlarma.first().second.startsWith("Rosa está bien"))
    }

    @Test
    fun `cancelar antes de que salga algun aviso no manda falsa alarma`() = runTest {
        ubicacion.demoraMs = 10_000
        alertas.llamadaQueNoTermina = "1111"

        val trabajo = launch { escalar()(caida) { progresos += it } }
        advanceTimeBy(1_000)
        runCurrent()
        trabajo.cancel()
        advanceUntilIdle()

        assertEquals(ResultadoEvento.CANCELADA, eventos.resultado)
        assertTrue(alertas.sms.isEmpty())
    }

    @Test
    fun `el SMS de alerta lleva la ubicacion`() = runTest {
        ubicacion.ubicacion = Ubicacion(-34.6037, -58.3816)
        alertas.devuelveLaLlamada = "1111"

        ejecutar()

        assertTrue(alertas.sms.all { it.second.contains("maps.google.com") })
        assertNull(progresos.last().emergencia)
    }

    // --- Dos vueltas ---

    @Test
    fun `sin confirmacion hace una pausa de 20 s y llama otra vez a todos`() = runTest {
        val trabajo = launch { escalar()(caida) { progresos += it } }
        // Vuelta 1: 3 llamadas instantáneas con 2 s de margen después de cada una.
        advanceTimeBy(3 * EscalarAlertaUseCase.ESPERA_TRAS_LLAMADA_MS + 1)
        runCurrent()
        assertEquals(listOf("1111", "2222", "3333"), alertas.llamadas)
        assertEquals(listOf("911"), alertas.marcador)
        assertTrue(progresos.last().esperandoVuelta)

        advanceTimeBy(EscalarAlertaUseCase.PAUSA_ENTRE_VUELTAS_MS)
        runCurrent()
        assertEquals(4, alertas.llamadas.size)
        assertEquals(2, progresos.last().vueltaActual)

        advanceUntilIdle()
        assertEquals(dosVueltas, alertas.llamadas)
        assertEquals(ResultadoEvento.EMERGENCIAS, eventos.resultado)
        trabajo.join()
    }

    @Test
    fun `si un contacto llama durante la pausa no hay segunda vuelta`() = runTest {
        alertas.devuelveLaLlamada = "3333"
        alertas.demoraDevolucionMs = 10_000
        alertas.alcanceDevoluciones = this

        val resultado = ejecutar()

        assertEquals(ResultadoEvento.LLAMADA_ATENDIDA, resultado)
        assertEquals(listOf("1111", "2222", "3333"), alertas.llamadas)
        assertEquals(luis, progresos.last().contactoQueConfirmo)
    }

    @Test
    fun `si la persona toca llamar al 911 no hay segunda vuelta`() = runTest {
        val freno = FrenoCascada()
        val trabajo = launch { escalar()(caida, freno) { progresos += it } }
        advanceTimeBy(3 * EscalarAlertaUseCase.ESPERA_TRAS_LLAMADA_MS + 1)
        runCurrent()
        freno.frenar()

        advanceUntilIdle()
        trabajo.join()

        assertEquals(listOf("1111", "2222", "3333"), alertas.llamadas)
        assertEquals(ResultadoEvento.EMERGENCIAS, eventos.resultado)
    }

    @Test
    fun `si la persona ya esta en una llamada no se llama a nadie mas`() = runTest {
        val trabajo = launch { escalar()(caida) { progresos += it } }
        runCurrent()
        // Terminó la llamada al primer contacto y la persona llamó a alguien (por ejemplo, al 911).
        assertEquals(listOf("1111"), alertas.llamadas)
        alertas.enLlamada = true

        advanceUntilIdle()
        trabajo.join()

        assertEquals(listOf("1111"), alertas.llamadas)
        assertEquals(listOf("911"), alertas.marcador)
    }

    @Test
    fun `si atendio en la primera vuelta no se pierde aunque no atienda en la segunda`() = runTest {
        alertas.respuestasPorVuelta["1111"] = mutableListOf(ResultadoLlamada.ATENDIDA, ResultadoLlamada.NO_ATENDIDA)

        val resultado = ejecutar()

        assertEquals(ResultadoEvento.ATENDIO_SIN_CONFIRMAR, resultado)
        assertEquals(listOf(juan), progresos.last().atendieron)
    }

    // --- SMS antes de la primera llamada ---

    @Test
    fun `la primera llamada sale a los 5 s como maximo aunque no haya ubicacion`() = runTest {
        ubicacion.demoraMs = 60_000
        alertas.llamadaQueNoTermina = "1111"

        val trabajo = launch { escalar()(caida) { progresos += it } }
        advanceTimeBy(5_000)
        runCurrent()

        assertEquals(listOf("1111"), alertas.llamadas)
        assertEquals(3, alertas.sms.size)
        trabajo.cancel()
        advanceUntilIdle()
    }

    @Test
    fun `el SMS sale a todos antes de la primera llamada`() = runTest {
        ubicacion.demoraMs = 5_000
        alertas.devuelveLaLlamada = "1111"

        ejecutar()

        val primeraLlamada = alertas.orden.indexOf("llamada:1111")
        assertTrue(primeraLlamada > 0)
        listOf("1111", "2222", "3333").forEach { telefono ->
            assertTrue("sms:$telefono antes de llamar", alertas.orden.indexOf("sms:$telefono") in 0 until primeraLlamada)
        }
    }

    @Test
    fun `los reintentos de un SMS que fallo no demoran la primera llamada`() = runTest {
        alertas.smsFallan += "3333"
        alertas.llamadaQueNoTermina = "1111"

        val trabajo = launch { escalar()(caida) { progresos += it } }
        runCurrent()

        assertEquals(listOf("1111"), alertas.llamadas)
        trabajo.cancel()
        advanceUntilIdle()
    }

    @Test
    fun `si un SMS se demora la primera llamada no espera mas del margen`() = runTest {
        alertas.smsQueNoTermina = "2222"
        alertas.llamadaQueNoTermina = "1111"

        val trabajo = launch { escalar()(caida) { progresos += it } }
        advanceTimeBy(EscalarAlertaUseCase.MARGEN_ENVIO_SMS_MS - 1)
        runCurrent()
        assertTrue(alertas.llamadas.isEmpty())

        advanceTimeBy(2)
        runCurrent()
        assertEquals(listOf("1111"), alertas.llamadas)
        trabajo.cancel()
        advanceUntilIdle()
    }

    // --- Ubicación (P-36) ---

    private fun smsDeSeguimiento() = alertas.sms.filter { it.second.startsWith("Ubicación de Rosa") }

    @Test
    fun `si la ubicacion llega a tiempo va en el primer SMS y no hay seguimiento`() = runTest {
        ubicacion.ubicacion = Ubicacion(-34.6037, -58.3816)
        ubicacion.demoraMs = 3_000
        alertas.devuelveLaLlamada = "1111"

        escalar()(caida) { progresos += it }

        assertTrue(alertas.sms.first().second.contains("maps.google.com"))
        assertTrue(smsDeSeguimiento().isEmpty())
    }

    @Test
    fun `el primer SMS no espera mas de 4 s a la ubicacion`() = runTest {
        ubicacion.ubicacion = Ubicacion(-34.6037, -58.3816)
        ubicacion.demoraMs = 60_000
        alertas.llamadaQueNoTermina = "1111"

        val trabajo = launch { escalar()(caida) { progresos += it } }
        advanceTimeBy(EscalarAlertaUseCase.TIMEOUT_UBICACION_MS - 1)
        runCurrent()
        assertTrue(alertas.sms.isEmpty())

        advanceTimeBy(2)
        runCurrent()
        assertEquals(3, alertas.sms.size)
        assertTrue(alertas.sms.none { it.second.contains("maps.google.com") })
        trabajo.cancel()
    }

    @Test
    fun `si la ubicacion llega tarde se manda el seguimiento a todos`() = runTest {
        ubicacion.ubicacion = Ubicacion(-34.6037, -58.3816)
        ubicacion.demoraMs = 30_000
        alertas.demoraLlamadaMs = 60_000
        alertas.devuelveLaLlamada = "1111"

        escalar()(caida) { progresos += it }

        assertEquals(listOf("1111", "2222", "3333"), smsDeSeguimiento().map { it.first })
        assertTrue(smsDeSeguimiento().all { it.second.contains("maps.google.com") })
        assertEquals(ubicacion.ubicacion, progresos.last().ubicacion)
    }

    @Test
    fun `si la alerta termina antes no sigue buscando ni demora el final`() = runTest {
        ubicacion.ubicacion = Ubicacion(-34.6037, -58.3816)
        ubicacion.demoraMs = 100_000
        alertas.devuelveLaLlamada = "1111"
        val inicio = testScheduler.currentTime

        escalar()(caida) { progresos += it }

        // La primera llamada espera al SMS (que espera la ubicación) y el margen tras la llamada.
        assertEquals(
            EscalarAlertaUseCase.TIMEOUT_UBICACION_MS + EscalarAlertaUseCase.ESPERA_TRAS_LLAMADA_MS,
            testScheduler.currentTime - inicio,
        )
        assertTrue(smsDeSeguimiento().isEmpty())
    }

    @Test
    fun `sin ubicacion no se manda seguimiento`() = runTest {
        ubicacion.ubicacion = null
        ubicacion.demoraMs = 30_000
        alertas.demoraLlamadaMs = 60_000
        alertas.devuelveLaLlamada = "1111"

        escalar()(caida) { progresos += it }

        assertEquals(3, alertas.sms.size)
        assertTrue(smsDeSeguimiento().isEmpty())
    }

    @Test
    fun `pedir ayuda queda en el historial con origen manual`() = runTest {
        alertas.devuelveLaLlamada = "1111"

        escalar()(caida.copy(origen = OrigenAlerta.MANUAL)) { progresos += it }
        advanceUntilIdle()

        assertEquals(OrigenAlerta.MANUAL, eventos.creado?.origen)
        assertEquals(false, eventos.creado?.esPrueba)
    }

    // --- Fakes ---

    private class FakeAlertas : AlertasRepository {
        val sms = mutableListOf<Pair<String, String>>()
        val llamadas = mutableListOf<String>()
        val marcador = mutableListOf<String>()
        val respuestas = mutableMapOf<String, ResultadoLlamada>()
        /** Respuesta de cada vuelta, en orden; tiene prioridad sobre [respuestas]. */
        val respuestasPorVuelta = mutableMapOf<String, MutableList<ResultadoLlamada>>()
        var demoraDevolucionMs = 0L
        var alcanceDevoluciones: CoroutineScope? = null
        val smsFallan = mutableSetOf<String>()
        var smsDisponible = true
        var marcadorDisponible = true
        var llamadaQueNoTermina: String? = null
        var smsQueNoTermina: String? = null
        var enLlamada = false
        var cortesDeLaCascada = 0
        var demoraLlamadaMs = 0L

        /** SMS y llamadas en el orden en que salieron: "sms:1111", "llamada:1111". */
        val orden = mutableListOf<String>()

        /**
         * El contacto con este número llama de vuelta mientras la app lo está llamando. La llamada
         * de la app termina igual ([demoraLlamadaMs]) y recién ahí se frena la cascada.
         */
        var devuelveLaLlamada: String? = null
        // replay = 1: la devolución no se pierde aunque llegue antes de empezar a escuchar.
        private val devoluciones = MutableSharedFlow<String>(replay = 1)

        fun smsA(): List<String> = sms.map { it.first }

        override suspend fun enviarSms(telefono: String, mensaje: String): Boolean {
            orden += "sms:$telefono"
            if (telefono == smsQueNoTermina) awaitCancellation()
            sms += telefono to mensaje
            return smsDisponible && telefono !in smsFallan
        }

        override suspend fun llamar(telefono: String): ResultadoLlamada {
            orden += "llamada:$telefono"
            llamadas += telefono
            if (telefono == llamadaQueNoTermina) awaitCancellation()
            if (telefono == devuelveLaLlamada) {
                if (demoraDevolucionMs == 0L) {
                    devoluciones.emit(telefono)
                } else {
                    // Llama un rato después de que terminó la llamada de la app (en la pausa).
                    alcanceDevoluciones?.launch {
                        delay(demoraDevolucionMs)
                        devoluciones.emit(telefono)
                    }
                }
            }
            delay(demoraLlamadaMs)
            respuestasPorVuelta[telefono]?.let { if (it.isNotEmpty()) return it.removeAt(0) }
            return respuestas[telefono] ?: ResultadoLlamada.NO_ATENDIDA
        }

        override suspend fun abrirMarcadorEmergencia(numero: String): Boolean {
            marcador += numero
            return marcadorDisponible
        }

        override fun atenderLlamadasDe(telefonos: List<String>): Flow<String> =
            devoluciones.filter { it in telefonos }

        override fun hayLlamadaEnCurso(): Boolean = enLlamada

        override fun cortarLlamadaDeLaCascada() {
            cortesDeLaCascada++
        }
    }

    private class FakeEventos : EventosRepository {
        var creado: EventoCaida? = null
        var resultado: ResultadoEvento? = null
        val intentos = mutableListOf<IntentoAviso>()

        override val eventos: Flow<List<EventoCaida>> = flowOf(emptyList())
        override fun observarEvento(id: Long): Flow<EventoCaida?> = flowOf(null)
        override suspend fun crearEvento(evento: EventoCaida): Long {
            creado = evento
            resultado = evento.resultado
            return 1
        }
        override suspend fun actualizarResultado(eventoId: Long, resultado: ResultadoEvento) {
            this.resultado = resultado
        }
        override suspend fun actualizarUbicacion(eventoId: Long, ubicacion: Ubicacion) = Unit
        override suspend fun registrarIntento(intento: IntentoAviso): Long {
            intentos += intento.copy(id = intentos.size + 1L)
            return intentos.size.toLong()
        }
        override suspend fun actualizarIntento(intentoId: Long, estado: EstadoAviso, reintentos: Int) {
            val i = (intentoId - 1).toInt()
            intentos[i] = intentos[i].copy(estado = estado, reintentos = reintentos)
        }
    }

    private class FakeSenal : EstadoSenalRepository {
        var estado = EstadoSenal.CON_SERVICIO
        override suspend fun estadoActual() = estado
        override fun observarEstado(): Flow<EstadoSenal> = flowOf(estado)
    }

    private class FakeUbicacion : UbicacionRepository {
        var ubicacion: Ubicacion? = null
        var demoraMs = 0L
        override suspend fun obtenerUbicacionActual(): Ubicacion? {
            delay(demoraMs)
            return ubicacion
        }
    }

    private class FakePerfil(perfil: Perfil) : PerfilRepository {
        override val perfil: Flow<Perfil?> = flowOf(perfil)
        override suspend fun guardar(perfil: Perfil) = Unit
    }

    private class FakeContactos(private val lista: List<ContactoEmergencia>) : ContactosRepository {
        override val contactos: Flow<List<ContactoEmergencia>> = flowOf(lista)
        override suspend fun obtenerContactos() = lista
        override suspend fun obtenerContacto(id: Long) = lista.firstOrNull { it.id == id }
        override suspend fun guardar(contacto: ContactoEmergencia) = contacto.id
        override suspend fun eliminar(id: Long) = Unit
        override suspend fun reordenar(idsEnOrden: List<Long>) = Unit
    }

    private class FakeAjustes(ajustes: Ajustes) : AjustesRepository {
        private val estado = MutableStateFlow(ajustes)
        override val ajustes: Flow<Ajustes> = estado.map { it }
        override suspend fun actualizar(cambio: (Ajustes) -> Ajustes) {
            estado.value = cambio(estado.value)
        }
    }
}
