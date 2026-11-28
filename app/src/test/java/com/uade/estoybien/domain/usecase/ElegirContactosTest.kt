package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.model.ContactoAgenda
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.model.Perfil
import com.uade.estoybien.domain.model.ResultadoLlamada
import com.uade.estoybien.domain.repository.AlertasRepository
import com.uade.estoybien.domain.repository.ContactosRepository
import com.uade.estoybien.domain.repository.PerfilRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock

/** P-53: guardar lo elegido en la agenda y avisar a quienes fueron elegidos por primera vez. */
class ElegirContactosTest {

    private val juan = ContactoAgenda("Juan", "1111111111")
    private val ana = ContactoAgenda("Ana", "22 2222-2222")
    private val luis = ContactoAgenda("Luis", "3333333333")

    private val contactos = FakeContactos()
    private val guardar = GuardarEleccionContactosUseCase(contactos)
    private val alertas = FakeAlertas()
    private val avisar = AvisarDesignacionUseCase(FakePerfil(), alertas, ConstruirMensajeSms(Clock.systemUTC()))

    @Test
    fun `guarda en el orden elegido con el telefono normalizado`() = runTest {
        val resultado = guardar(listOf(ana, juan))

        assertEquals(GuardarEleccionContactosUseCase.Resultado.Guardado(listOf(ana, juan)), resultado)
        assertEquals(listOf("2222222222", "1111111111"), contactos.obtenerContactos().map { it.telefono })
        assertEquals(listOf(1, 2), contactos.obtenerContactos().map { it.prioridad })
    }

    @Test
    fun `quien ya estaba conserva la relacion y no cuenta como nuevo`() = runTest {
        contactos.guardar(ContactoEmergencia(nombre = "Juan", telefono = "1111111111", relacion = "hijo", prioridad = 1))

        val resultado = guardar(listOf(ana, juan))

        assertEquals(GuardarEleccionContactosUseCase.Resultado.Guardado(listOf(ana)), resultado)
        val guardados = contactos.obtenerContactos()
        assertEquals(listOf("Ana", "Juan"), guardados.map { it.nombre })
        assertEquals("hijo", guardados[1].relacion)
    }

    @Test
    fun `quien ya no esta elegido se borra`() = runTest {
        guardar(listOf(juan, ana))

        guardar(listOf(luis))

        assertEquals(listOf("Luis"), contactos.obtenerContactos().map { it.nombre })
        assertEquals(1, contactos.obtenerContactos().single().prioridad)
    }

    @Test
    fun `un error no toca los contactos que habia`() = runTest {
        guardar(listOf(juan))

        val invalido = guardar(listOf(ContactoAgenda("Corto", "123")))
        val demasiados = guardar(listOf(juan, ana, luis, ContactoAgenda("Marta", "4444444444")))
        val sinNombre = guardar(listOf(ContactoAgenda(" ", "4444444444")))

        assertEquals(GuardarEleccionContactosUseCase.Resultado.Error(ErrorContacto.TELEFONO_INVALIDO), invalido)
        assertEquals(GuardarEleccionContactosUseCase.Resultado.Error(ErrorContacto.LIMITE_ALCANZADO), demasiados)
        assertEquals(GuardarEleccionContactosUseCase.Resultado.Error(ErrorContacto.NOMBRE_VACIO), sinNombre)
        assertEquals(listOf("Juan"), contactos.obtenerContactos().map { it.nombre })
    }

    @Test
    fun `avisa a cada contacto con el SMS de designacion`() = runTest {
        avisar(listOf(juan, ana))

        assertEquals(listOf("1111111111", "2222222222"), alertas.sms.map { it.first })
        assertTrue(alertas.sms.all { it.second.contains("Rosa te eligió como contacto de emergencia") })
    }

    @Test
    fun `sin contactos nuevos no manda nada`() = runTest {
        avisar(emptyList())

        assertTrue(alertas.sms.isEmpty())
    }

    @Test
    fun `si un SMS falla no interrumpe a los demas`() = runTest {
        alertas.fallan += "1111111111"

        avisar(listOf(juan, ana))

        assertEquals(2, alertas.sms.size)
    }

    private class FakeContactos : ContactosRepository {
        private var lista = emptyList<ContactoEmergencia>()
        private var ultimoId = 0L

        override val contactos: Flow<List<ContactoEmergencia>> = flowOf()
        override suspend fun obtenerContactos() = lista.sortedBy { it.prioridad }
        override suspend fun obtenerContacto(id: Long) = lista.firstOrNull { it.id == id }
        override suspend fun guardar(contacto: ContactoEmergencia): Long {
            if (contacto.id == 0L) {
                lista = lista + contacto.copy(id = ++ultimoId)
                return ultimoId
            }
            lista = lista.map { if (it.id == contacto.id) contacto else it }
            return contacto.id
        }
        override suspend fun eliminar(id: Long) {
            lista = lista.filter { it.id != id }
        }
        override suspend fun reordenar(idsEnOrden: List<Long>) {
            lista = lista.map { it.copy(prioridad = idsEnOrden.indexOf(it.id) + 1) }
        }
    }

    private class FakeAlertas : AlertasRepository {
        val sms = mutableListOf<Pair<String, String>>()
        val fallan = mutableSetOf<String>()
        override suspend fun enviarSms(telefono: String, mensaje: String): Boolean {
            sms += telefono to mensaje
            return telefono !in fallan
        }
        override suspend fun llamar(telefono: String) = ResultadoLlamada.NO_ATENDIDA
        override suspend fun abrirMarcadorEmergencia(numero: String) = false
        override fun atenderLlamadasDe(telefonos: List<String>): Flow<String> = emptyFlow()
    }

    private class FakePerfil : PerfilRepository {
        override val perfil: Flow<Perfil?> = flowOf(Perfil(nombre = "Rosa"))
        override suspend fun guardar(perfil: Perfil) = Unit
    }
}
