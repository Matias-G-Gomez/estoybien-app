package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.model.Ajustes
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.model.Perfil
import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.ContactosRepository
import com.uade.estoybien.domain.repository.PerfilRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** P-72: reglas de RF01 sobre los contactos (1 a 3, con prioridad) y sobre activar el monitoreo. */
class GestionarContactosUseCaseTest {

    private val contactos = FakeContactos()
    private val ajustes = FakeAjustes()
    private val perfil = FakePerfil()
    private val gestionar = GestionarContactosUseCase(contactos, ajustes)
    private val monitoreo = CambiarMonitoreoUseCase(perfil, contactos, ajustes)

    private fun nuevo(nombre: String = "Juan", telefono: String = "1112345678") =
        ContactoEmergencia(nombre = nombre, telefono = telefono)

    private suspend fun cargar(vararg nombres: String) {
        nombres.forEach { assertNull(gestionar.guardar(nuevo(it))) }
    }

    private suspend fun nombresEnOrden() = contactos.obtenerContactos().map { it.nombre }

    // --- Guardar ---

    @Test
    fun `sin nombre no se guarda`() = runTest {
        assertEquals(ErrorContacto.NOMBRE_VACIO, gestionar.guardar(nuevo(nombre = "   ")))
        assertTrue(contactos.obtenerContactos().isEmpty())
    }

    @Test
    fun `con telefono invalido no se guarda`() = runTest {
        assertEquals(ErrorContacto.TELEFONO_INVALIDO, gestionar.guardar(nuevo(telefono = "123")))
        assertTrue(contactos.obtenerContactos().isEmpty())
    }

    @Test
    fun `guarda limpio y con el telefono normalizado`() = runTest {
        gestionar.guardar(ContactoEmergencia(nombre = "  Juan ", telefono = "11 1234-5678", relacion = " hijo "))

        val guardado = contactos.obtenerContactos().single()
        assertEquals("Juan", guardado.nombre)
        assertEquals("1112345678", guardado.telefono)
        assertEquals("hijo", guardado.relacion)
    }

    @Test
    fun `los nuevos van al final de la prioridad`() = runTest {
        cargar("Juan", "Ana", "Luis")

        assertEquals(listOf(1, 2, 3), contactos.obtenerContactos().map { it.prioridad })
        assertEquals(listOf("Juan", "Ana", "Luis"), nombresEnOrden())
    }

    @Test
    fun `no deja agregar un cuarto contacto`() = runTest {
        cargar("Juan", "Ana", "Luis")

        assertEquals(ErrorContacto.LIMITE_ALCANZADO, gestionar.guardar(nuevo("Marta")))
        assertEquals(ContactoEmergencia.MAX_CONTACTOS, contactos.obtenerContactos().size)
    }

    @Test
    fun `editar con el maximo cargado esta permitido y mantiene la prioridad`() = runTest {
        cargar("Juan", "Ana", "Luis")
        val ana = contactos.obtenerContactos()[1]

        assertNull(gestionar.guardar(ana.copy(nombre = "Ana María", prioridad = 0)))

        assertEquals(listOf("Juan", "Ana María", "Luis"), nombresEnOrden())
        assertEquals(2, contactos.obtenerContactos()[1].prioridad)
    }

    // --- Eliminar ---

    @Test
    fun `eliminar reordena las prioridades sin huecos`() = runTest {
        cargar("Juan", "Ana", "Luis")

        assertNull(gestionar.eliminar(contactos.obtenerContactos()[0].id))

        assertEquals(listOf("Ana", "Luis"), nombresEnOrden())
        assertEquals(listOf(1, 2), contactos.obtenerContactos().map { it.prioridad })
    }

    @Test
    fun `con el monitoreo activo no deja borrar el ultimo contacto`() = runTest {
        cargar("Juan")
        ajustes.actualizar { it.copy(monitoreoActivo = true) }

        val error = gestionar.eliminar(contactos.obtenerContactos()[0].id)

        assertEquals(ErrorContacto.ULTIMO_CONTACTO_CON_MONITOREO, error)
        assertEquals(1, contactos.obtenerContactos().size)
    }

    @Test
    fun `con el monitoreo pausado se puede borrar el ultimo contacto`() = runTest {
        cargar("Juan")

        assertNull(gestionar.eliminar(contactos.obtenerContactos()[0].id))

        assertTrue(contactos.obtenerContactos().isEmpty())
    }

    @Test
    fun `con el monitoreo activo se puede borrar si quedan otros`() = runTest {
        cargar("Juan", "Ana")
        ajustes.actualizar { it.copy(monitoreoActivo = true) }

        assertNull(gestionar.eliminar(contactos.obtenerContactos()[0].id))

        assertEquals(listOf("Ana"), nombresEnOrden())
    }

    // --- Mover ---

    @Test
    fun `mover cambia a quien se llama primero`() = runTest {
        cargar("Juan", "Ana", "Luis")

        gestionar.mover(contactos.obtenerContactos()[2].id, -1)

        assertEquals(listOf("Juan", "Luis", "Ana"), nombresEnOrden())
        assertEquals(listOf(1, 2, 3), contactos.obtenerContactos().map { it.prioridad })
    }

    @Test
    fun `mover fuera de la lista no cambia nada`() = runTest {
        cargar("Juan", "Ana")
        val orden = contactos.obtenerContactos()

        gestionar.mover(orden[0].id, -1)
        gestionar.mover(orden[1].id, +1)
        gestionar.mover(id = 99, desplazamiento = 1)

        assertEquals(listOf("Juan", "Ana"), nombresEnOrden())
    }

    // --- Monitoreo ---

    @Test
    fun `no se activa el monitoreo sin perfil`() = runTest {
        cargar("Juan")

        assertEquals(ErrorMonitoreo.SIN_PERFIL, monitoreo.activar())
        assertFalse(ajustes.ajustes.first().monitoreoActivo)
    }

    @Test
    fun `no se activa el monitoreo sin contactos`() = runTest {
        perfil.guardar(Perfil(nombre = "Rosa"))

        assertEquals(ErrorMonitoreo.SIN_CONTACTOS, monitoreo.activar())
        assertFalse(ajustes.ajustes.first().monitoreoActivo)
    }

    @Test
    fun `no se activa el monitoreo si ningun contacto tiene telefono valido`() = runTest {
        perfil.guardar(Perfil(nombre = "Rosa"))
        contactos.guardar(nuevo(telefono = "123"))

        assertEquals(ErrorMonitoreo.SIN_CONTACTOS, monitoreo.activar())
    }

    @Test
    fun `con perfil y contacto el monitoreo se activa y se puede pausar`() = runTest {
        perfil.guardar(Perfil(nombre = "Rosa"))
        cargar("Juan")

        assertNull(monitoreo.activar())
        assertTrue(ajustes.ajustes.first().monitoreoActivo)

        monitoreo.desactivar()
        assertFalse(ajustes.ajustes.first().monitoreoActivo)
    }

    // --- Fakes ---

    /** Se comporta como Room: el id 0 inserta y [reordenar] reasigna las prioridades 1..N. */
    private class FakeContactos : ContactosRepository {
        private val lista = MutableStateFlow<List<ContactoEmergencia>>(emptyList())
        private var ultimoId = 0L

        override val contactos: Flow<List<ContactoEmergencia>> = lista
        override suspend fun obtenerContactos() = lista.value.sortedBy { it.prioridad }
        override suspend fun obtenerContacto(id: Long) = lista.value.firstOrNull { it.id == id }
        override suspend fun guardar(contacto: ContactoEmergencia): Long {
            if (contacto.id == 0L) {
                lista.value = lista.value + contacto.copy(id = ++ultimoId)
                return ultimoId
            }
            lista.value = lista.value.map { if (it.id == contacto.id) contacto else it }
            return contacto.id
        }
        override suspend fun eliminar(id: Long) {
            lista.value = lista.value.filter { it.id != id }
        }
        override suspend fun reordenar(idsEnOrden: List<Long>) {
            lista.value = lista.value.map { it.copy(prioridad = idsEnOrden.indexOf(it.id) + 1) }
        }
    }

    private class FakeAjustes : AjustesRepository {
        private val estado = MutableStateFlow(Ajustes())
        override val ajustes: Flow<Ajustes> = estado
        override suspend fun actualizar(cambio: (Ajustes) -> Ajustes) {
            estado.value = cambio(estado.value)
        }
    }

    private class FakePerfil : PerfilRepository {
        private val estado = MutableStateFlow<Perfil?>(null)
        override val perfil: Flow<Perfil?> = estado
        override suspend fun guardar(perfil: Perfil) {
            estado.value = perfil
        }
    }
}
