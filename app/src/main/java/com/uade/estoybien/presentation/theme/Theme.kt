package com.uade.estoybien.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * Tema de EstoyBien (P-50): colores ([EsquemaClaro], [EsquemaOscuro]), tipografía grande
 * ([Tipografia]) y formas ([Formas]). Las medidas de los botones están en [Medidas].
 *
 * No usa colores dinámicos (Material You): la identidad y el contraste tienen que ser siempre
 * los mismos, sin depender del fondo de pantalla de cada celular.
 */
@Composable
fun EstoyBienTheme(
    oscuro: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (oscuro) EsquemaOscuro else EsquemaClaro,
        typography = Tipografia,
        shapes = Formas,
        content = content,
    )
}
