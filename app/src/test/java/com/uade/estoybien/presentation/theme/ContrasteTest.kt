package com.uade.estoybien.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * RNF06: contraste de al menos 4,5:1 entre cada texto y su fondo (WCAG AA), en modo claro y oscuro.
 * Si alguien cambia un color de la paleta y deja de cumplir, este test falla.
 */
class ContrasteTest {

    @Test
    fun `modo claro cumple el contraste minimo en todos los pares de texto`() = verificar(EsquemaClaro)

    @Test
    fun `modo oscuro cumple el contraste minimo en todos los pares de texto`() = verificar(EsquemaOscuro)

    private fun verificar(esquema: ColorScheme) {
        val pares = mapOf(
            "texto sobre fondo" to (esquema.onBackground to esquema.background),
            "texto secundario sobre fondo" to (esquema.onSurfaceVariant to esquema.background),
            "texto sobre botón principal" to (esquema.onPrimary to esquema.primary),
            "links sobre fondo" to (esquema.primary to esquema.background),
            "texto sobre contenedor verde" to (esquema.onPrimaryContainer to esquema.primaryContainer),
            "texto sobre botón rojo" to (esquema.onError to esquema.error),
            "texto sobre fondo de alerta" to (esquema.onErrorContainer to esquema.errorContainer),
            "rojo sobre fondo de alerta" to (esquema.error to esquema.errorContainer),
            "texto sobre contenedor ámbar" to (esquema.onTertiaryContainer to esquema.tertiaryContainer),
            "texto sobre botón ámbar" to (esquema.onTertiary to esquema.tertiary),
        )
        pares.forEach { (nombre, par) ->
            val (texto, fondo) = par
            val contraste = contraste(texto, fondo)
            assertTrue("$nombre: ${"%.2f".format(contraste)}:1 es menor a 4,5:1", contraste >= 4.5)
        }
    }

    /** Fórmula de contraste de WCAG 2.1. */
    private fun contraste(a: Color, b: Color): Double {
        val la = luminancia(a)
        val lb = luminancia(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun luminancia(color: Color): Double {
        fun canal(c: Float): Double = if (c <= 0.03928f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        return 0.2126 * canal(color.red) + 0.7152 * canal(color.green) + 0.0722 * canal(color.blue)
    }
}
