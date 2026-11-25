package com.uade.estoybien.presentation.alerta

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.uade.estoybien.presentation.theme.EstoyBienTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * P-73: tests de UI de "¿Estás bien?" (RF03). Corren en el emulador o en un celular
 * (no en GitHub Actions). La pantalla no tiene lógica propia: se prueba que muestre
 * lo que recibe y que cada botón llame a su acción.
 */
@RunWith(AndroidJUnit4::class)
class EstasBienScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private var estoyBien = 0
    private var necesitoAyuda = 0

    private fun mostrar(segundosRestantes: Int = 14, esPrueba: Boolean = false) {
        compose.setContent {
            EstoyBienTheme {
                EstasBienScreen(
                    segundosRestantes = segundosRestantes,
                    segundosTotales = 20,
                    esPrueba = esPrueba,
                    onEstoyBien = { estoyBien++ },
                    onNecesitoAyuda = { necesitoAyuda++ },
                )
            }
        }
    }

    @Test
    fun muestraLaPreguntaYLosDosBotones() {
        mostrar()

        compose.onNodeWithText("¿Estás bien?").assertIsDisplayed()
        compose.onNodeWithText("Estoy bien").assertIsDisplayed()
        compose.onNodeWithText("Necesito ayuda").assertIsDisplayed()
    }

    @Test
    fun laCuentaRegresivaSeLeeConTalkBack() {
        mostrar(segundosRestantes = 14)

        compose.onNodeWithContentDescription("Quedan 14 segundos").assertIsDisplayed()
    }

    @Test
    fun estoyBienLlamaSoloASuAccion() {
        mostrar()

        compose.onNodeWithText("Estoy bien").performClick()

        assertEquals(1, estoyBien)
        assertEquals(0, necesitoAyuda)
    }

    @Test
    fun necesitoAyudaLlamaSoloASuAccion() {
        mostrar()

        compose.onNodeWithText("Necesito ayuda").performClick()

        assertEquals(0, estoyBien)
        assertEquals(1, necesitoAyuda)
    }

    @Test
    fun enModoPruebaAvisaQueNoSeAvisaANadie() {
        mostrar(esPrueba = true)

        compose.onNodeWithText("Modo prueba: no se avisa a nadie").assertIsDisplayed()
    }

    @Test
    fun fueraDelModoPruebaNoMuestraElCartel() {
        mostrar(esPrueba = false)

        compose.onNodeWithText("Modo prueba: no se avisa a nadie").assertDoesNotExist()
    }
}
