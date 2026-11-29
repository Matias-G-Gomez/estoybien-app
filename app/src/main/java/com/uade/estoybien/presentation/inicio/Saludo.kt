package com.uade.estoybien.presentation.inicio

import java.time.LocalTime

/**
 * Saludo según la hora del día (pantalla 07 del diseño).
 *
 * Es una función pura (no usa Android ni el reloj del sistema): recibe la hora,
 * así se puede testear con cualquier horario.
 */
fun saludoPara(hora: LocalTime): String = when (hora.hour) {
    in 6..11 -> "Buen día"
    in 12..19 -> "Buenas tardes"
    else -> "Buenas noches"
}
