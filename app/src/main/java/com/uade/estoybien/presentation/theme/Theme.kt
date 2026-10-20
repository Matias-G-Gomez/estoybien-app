package com.uade.estoybien.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Paleta teal neutra. El rojo se reserva para la alerta y el botón "Me caí" (principios de 4.8).
private val Teal40 = Color(0xFF006A6A)
private val Teal90 = Color(0xFF6FF7F6)
private val Teal10 = Color(0xFF002020)
private val Teal80 = Color(0xFF4CDADA)
private val Teal20 = Color(0xFF003737)
private val Teal30 = Color(0xFF004F4F)
private val Gris40 = Color(0xFF4A6363)
private val Gris90 = Color(0xFFCCE8E7)

val RojoAlerta = Color(0xFFB3261E)
val RojoAlertaOscuro = Color(0xFF8C1D18)
val FondoAlerta = Color(0xFF1B1B1F)
val VerdeOk = Color(0xFF1E6B3A)

private val Claro = lightColorScheme(
    primary = Teal40,
    onPrimary = Color.White,
    primaryContainer = Teal90,
    onPrimaryContainer = Teal10,
    secondary = Gris40,
    onSecondary = Color.White,
    secondaryContainer = Gris90,
    onSecondaryContainer = Color(0xFF051F1F),
    error = RojoAlerta,
    background = Color(0xFFFAFDFC),
    surface = Color(0xFFFAFDFC),
)

private val Oscuro = darkColorScheme(
    primary = Teal80,
    onPrimary = Teal20,
    primaryContainer = Teal30,
    onPrimaryContainer = Teal90,
    secondary = Color(0xFFB0CCCB),
    onSecondary = Color(0xFF1B3534),
    error = Color(0xFFFFB4AB),
)

/**
 * Tipografía grande (RNF06): texto base de 18 sp como mínimo. Al usar sp, respeta el tamaño
 * de fuente elegido en el sistema.
 */
private val Tipografia = Typography(
    displayLarge = TextStyle(fontSize = 96.sp, fontWeight = FontWeight.Bold, lineHeight = 104.sp),
    headlineLarge = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Bold, lineHeight = 44.sp),
    headlineMedium = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.SemiBold, lineHeight = 38.sp),
    headlineSmall = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, lineHeight = 34.sp),
    titleLarge = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold, lineHeight = 32.sp),
    titleMedium = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 28.sp),
    titleSmall = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontSize = 20.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontSize = 18.sp, lineHeight = 26.sp),
    bodySmall = TextStyle(fontSize = 18.sp, lineHeight = 24.sp),
    labelLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 26.sp),
    labelMedium = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium, lineHeight = 24.sp),
    labelSmall = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium, lineHeight = 24.sp),
)

object Medidas {
    /** RNF05: botones de la alerta de al menos 96 dp de alto. */
    val BotonAlerta = 96.dp
    val BotonGrande = 64.dp
    val Margen = 20.dp
}

@Composable
fun EstoyBienTheme(
    oscuro: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (oscuro) Oscuro else Claro,
        typography = Tipografia,
        content = content,
    )
}
