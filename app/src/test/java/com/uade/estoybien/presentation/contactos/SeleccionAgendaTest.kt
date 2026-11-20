package com.uade.estoybien.presentation.contactos

import com.uade.estoybien.domain.model.ContactoAgenda
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** P-53: el orden en que se toca es el orden de las llamadas. */
class SeleccionAgendaTest {

    private val juan = ContactoAgenda("Juan", "1111111111")
    private val ana = ContactoAgenda("Ana", "2222222222")
    private val luis = ContactoAgenda("Luis", "3333333333")
    private val marta = ContactoAgenda("Marta", "4444444444")

    @Test
    fun `el orden es el del toque`() {
        val seleccion = SeleccionAgenda().alternar(ana).alternar(juan)

        assertEquals(1, seleccion.orden(ana))
        assertEquals(2, seleccion.orden(juan))
        assertNull(seleccion.orden(luis))
    }

    @Test
    fun `tocar de nuevo saca al contacto y los demas suben`() {
        val seleccion = SeleccionAgenda().alternar(juan).alternar(ana).alternar(juan)

        assertNull(seleccion.orden(juan))
        assertEquals(1, seleccion.orden(ana))
    }

    @Test
    fun `el cuarto no entra pero se puede sacar a uno`() {
        val completa = SeleccionAgenda().alternar(juan).alternar(ana).alternar(luis)

        assertTrue(completa.completa)
        assertEquals(completa, completa.alternar(marta))
        assertEquals(listOf(ana, luis), completa.alternar(juan).elegidos)
    }

    @Test
    fun `el mismo numero con otro formato es el mismo contacto`() {
        val seleccion = SeleccionAgenda().alternar(juan)

        assertEquals(1, seleccion.orden(ContactoAgenda("Juan P.", "11 1111-1111")))
    }

    @Test
    fun `la lista no repite numeros ni muestra invalidos y empieza por los actuales`() {
        val agenda = listOf(ana, ContactoAgenda("Ana Celu", "22 2222-2222"), ContactoAgenda("Corto", "123"), ContactoAgenda("", "5555555555"))

        assertEquals(listOf(juan, ana), contactosParaElegir(agenda, actuales = listOf(juan)))
    }

    @Test
    fun `busca sin importar mayusculas ni tildes`() {
        val jose = ContactoAgenda("José Pérez", "5555555555")
        val lista = listOf(juan, jose)

        assertEquals(listOf(jose), filtrarContactos(lista, "jose"))
        assertEquals(listOf(jose), filtrarContactos(lista, " PÉREZ "))
    }

    @Test
    fun `busca por numero y sin texto muestra todos`() {
        val lista = listOf(juan, ana)

        assertEquals(listOf(ana), filtrarContactos(lista, "2222"))
        assertEquals(lista, filtrarContactos(lista, "  "))
    }
}
