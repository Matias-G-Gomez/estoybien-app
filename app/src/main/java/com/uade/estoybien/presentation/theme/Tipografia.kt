package com.uade.estoybien.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Activa los "números tabulares" de Roboto: todos los dígitos ocupan el mismo ancho.
 *
 * El diseño pide Roboto Mono para números y horas, para que la cuenta regresiva y los
 * horarios no "bailen" al cambiar. Con esta opción de la propia Roboto se logra lo mismo
 * sin agregar una fuente nueva al proyecto.
 */
const val NUMEROS_TABULARES = "tnum"

/**
 * Tipografía grande (RNF06): texto base de 18 sp como mínimo. Al usar sp, respeta el tamaño
 * de fuente elegido en el sistema.
 */
internal val Tipografia = Typography(
    // Cuenta regresiva de "¿Estás bien?".
    displayLarge = TextStyle(
        fontSize = 96.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 104.sp,
        fontFeatureSettings = NUMEROS_TABULARES,
    ),
    headlineLarge = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Bold, lineHeight = 44.sp),
    headlineMedium = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.SemiBold, lineHeight = 38.sp),
    headlineSmall = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, lineHeight = 34.sp),
    titleLarge = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold, lineHeight = 32.sp),
    titleMedium = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 28.sp),
    titleSmall = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontSize = 20.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontSize = 18.sp, lineHeight = 26.sp),
    // Horas y fechas (historial): mismos números tabulares.
    bodySmall = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontFeatureSettings = NUMEROS_TABULARES),
    labelLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 26.sp),
    labelMedium = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium, lineHeight = 24.sp),
    labelSmall = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium, lineHeight = 24.sp),
)
