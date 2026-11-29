package com.uade.estoybien.presentation.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * P-50: paleta del diseño (Figma, pantallas 01–11).
 *
 * - Verde azulado para todo lo que es calma y acción normal.
 * - Rojo SOLO para la urgencia: "Pedir ayuda", "¿Estás bien?" y avisos que fallaron.
 * - Ámbar (tertiary) para "atendió, pero nadie confirmó" en el historial: ni bien ni mal.
 * - Todos los pares texto/fondo tienen contraste ≥ 4,5:1 (RNF06). Lo verifica ContrasteTest.
 *
 * El rojo del diseño (#C0392B) se oscureció apenas (#B83526) porque como texto sobre
 * el rojo claro daba 4,32:1; con este da 4,67:1 y a la vista es casi igual.
 */

// ---- Modo claro ----
private val Verde = Color(0xFF1A6E61)
private val VerdeContenedor = Color(0xFFC8EAE5)
private val SobreVerdeContenedor = Color(0xFF00201B)
private val VerdeSuave = Color(0xFFD6EFEA)
private val SobreVerdeSuave = Color(0xFF062019)
private val VerdeGris = Color(0xFF4A635E)

private val FondoMenta = Color(0xFFEBF5F2)
private val Texto = Color(0xFF0D1B1A)
private val TextoSecundario = Color(0xFF3D5350)
private val Buscador = Color(0xFFE4EDEA)
private val Borde = Color(0xFF6F7977)
private val BordeSuave = Color(0xFFD3E3DF)

private val Rojo = Color(0xFFB83526)
private val RojoContenedor = Color(0xFFFDDEDE)
private val SobreRojoContenedor = Color(0xFF5C1A12)

private val Ambar = Color(0xFF8A5100)
private val AmbarContenedor = Color(0xFFFFE6C2)
private val SobreAmbarContenedor = Color(0xFF2D1600)

internal val EsquemaClaro = lightColorScheme(
    primary = Verde,
    onPrimary = Color.White,
    primaryContainer = VerdeContenedor,
    onPrimaryContainer = SobreVerdeContenedor,
    secondary = VerdeGris,
    onSecondary = Color.White,
    secondaryContainer = VerdeSuave,
    onSecondaryContainer = SobreVerdeSuave,
    tertiary = Ambar,
    onTertiary = Color.White,
    tertiaryContainer = AmbarContenedor,
    onTertiaryContainer = SobreAmbarContenedor,
    background = FondoMenta,
    onBackground = Texto,
    surface = FondoMenta,
    onSurface = Texto,
    surfaceVariant = Buscador,
    onSurfaceVariant = TextoSecundario,
    // Las tarjetas de Material 3 usan estos tonos: en el diseño son verde muy claro.
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFE7F4F0),
    surfaceContainer = Color(0xFFE2F2EE),
    surfaceContainerHigh = Color(0xFFDCF0EC),
    surfaceContainerHighest = VerdeSuave,
    outline = Borde,
    outlineVariant = BordeSuave,
    error = Rojo,
    onError = Color.White,
    errorContainer = RojoContenedor,
    onErrorContainer = SobreRojoContenedor,
)

// ---- Modo oscuro (mismos tonos, invertidos) ----
internal val EsquemaOscuro = darkColorScheme(
    primary = Color(0xFF84D6C9),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF005045),
    onPrimaryContainer = Color(0xFFA0F2E4),
    secondary = Color(0xFFB1CCC6),
    onSecondary = Color(0xFF1C3530),
    secondaryContainer = Color(0xFF334B46),
    onSecondaryContainer = Color(0xFFCCE8E2),
    tertiary = Color(0xFFFFB95C),
    onTertiary = Color(0xFF4A2800),
    tertiaryContainer = Color(0xFF6A3C00),
    onTertiaryContainer = Color(0xFFFFDDB5),
    background = Color(0xFF0F1513),
    onBackground = Color(0xFFDEE4E2),
    surface = Color(0xFF0F1513),
    onSurface = Color(0xFFDEE4E2),
    surfaceVariant = Color(0xFF3F4947),
    onSurfaceVariant = Color(0xFFBEC9C6),
    outline = Color(0xFF899390),
    outlineVariant = Color(0xFF3F4947),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)
