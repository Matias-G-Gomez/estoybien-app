package com.uade.estoybien.presentation.permisos

import android.Manifest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.uade.estoybien.data.dispositivo.Permisos
import com.uade.estoybien.presentation.theme.EstoyBienTheme
import org.junit.Assume.assumeFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * P-73: tests de UI del onboarding (P-52). Solo se toca "Empezar" y "Ahora no", así nunca
 * se abre un diálogo del sistema. Los recorridos necesitan que los permisos todavía no
 * estén dados: si la app ya se usó en el emulador, esos tests se saltean (assume).
 */
@RunWith(AndroidJUnit4::class)
class OnboardingScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun mostrar() {
        compose.setContent { EstoyBienTheme { OnboardingScreen(onTerminar = {}) } }
    }

    private fun saltearSiYaHayPermisos(vararg permisos: String) {
        assumeFalse(
            "Los permisos ya están dados en este dispositivo",
            permisos.any { Permisos.concedido(context, it) },
        )
    }

    @Test
    fun arrancaEnLaBienvenida() {
        mostrar()

        compose.onNodeWithText("Tus familiares no necesitan instalar nada.").assertIsDisplayed()
        compose.onNodeWithText("Empezar").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun empezarLlevaAlPrimerPermiso() {
        saltearSiYaHayPermisos(Manifest.permission.READ_CONTACTS)
        mostrar()

        compose.onNodeWithText("Empezar").performScrollTo().performClick()

        compose.onNodeWithText("Tus contactos").assertIsDisplayed()
        compose.onNodeWithText("Paso 1 de 4").assertIsDisplayed()
    }

    @Test
    fun unPermisoOpcionalSePuedeSaltear() {
        saltearSiYaHayPermisos(Manifest.permission.READ_CONTACTS, Manifest.permission.SEND_SMS)
        mostrar()

        compose.onNodeWithText("Empezar").performScrollTo().performClick()
        compose.onNodeWithText("Ahora no").performScrollTo().performClick()

        compose.onNodeWithText("Teléfono y mensajes").assertIsDisplayed()
    }

    @Test
    fun saltearUnPermisoEsencialMuestraPermisoRechazado() {
        saltearSiYaHayPermisos(Manifest.permission.READ_CONTACTS, Manifest.permission.SEND_SMS)
        mostrar()

        compose.onNodeWithText("Empezar").performScrollTo().performClick()
        compose.onNodeWithText("Ahora no").performScrollTo().performClick()
        compose.mainClock.advanceTimeBy(SNACKBAR_MS) // que se vaya el aviso "Vas a poder cargar…"
        compose.onNodeWithText("Ahora no").performScrollTo().performClick()

        compose.onNodeWithText("Falta este permiso").assertIsDisplayed()
        compose.onNodeWithText("Seguir sin este permiso").performScrollTo().assertIsDisplayed()
    }

    private companion object {
        /** Un snackbar corto dura 4 s; con 5 s ya no tapa ningún botón. */
        const val SNACKBAR_MS = 5_000L
    }
}
