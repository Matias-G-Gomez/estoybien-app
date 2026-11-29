package com.uade.estoybien.domain.usecase

/**
 * Reglas de teléfono válido: 8 a 15 dígitos, con + opcional. Acepta espacios, guiones y paréntesis.
 * Con letras no es válido: normalizar las descartaría y "abc12345678" pasaría como número (P-72).
 */
object ValidadorTelefono {
    private val formato = Regex("^\\+?\\d{8,15}$")

    fun normalizar(telefono: String): String = telefono.filter { it.isDigit() || it == '+' }

    fun esValido(telefono: String): Boolean = telefono.none { it.isLetter() } && formato.matches(normalizar(telefono))
}
