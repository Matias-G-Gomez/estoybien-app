package com.uade.estoybien.domain.alerta

/**
 * Si dos números son el mismo teléfono, aunque estén escritos distinto.
 *
 * El contacto puede estar guardado como "11 6031-7745" y la llamada entrante llegar como
 * "+54 9 11 6031-7745". Se comparan los últimos [DIGITOS_COMPARADOS] dígitos, que en Argentina
 * son el número de abonado sin característica ni prefijos (0, 15, +54 9).
 *
 * Es Kotlin puro para poder probarlo sin celular.
 */
object MismoTelefono {
    const val DIGITOS_COMPARADOS = 8

    fun coinciden(a: String, b: String): Boolean {
        val digitosA = a.filter(Char::isDigit)
        val digitosB = b.filter(Char::isDigit)
        if (digitosA.isEmpty() || digitosB.isEmpty()) return false
        if (digitosA.length < DIGITOS_COMPARADOS || digitosB.length < DIGITOS_COMPARADOS) return digitosA == digitosB
        return digitosA.takeLast(DIGITOS_COMPARADOS) == digitosB.takeLast(DIGITOS_COMPARADOS)
    }
}
