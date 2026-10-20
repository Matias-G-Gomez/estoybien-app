package com.uade.estoybien.domain.model

import java.time.LocalDate

/** Datos de la persona monitoreada. Es un registro único; los datos médicos son opcionales. */
data class Perfil(
    val nombre: String,
    val fechaNacimiento: LocalDate? = null,
    val tipoSangre: TipoSangre? = null,
    val antecedentes: String = "",
    val alergias: String = "",
    val medicacion: String = "",
) {
    val tieneDatosMedicos: Boolean
        get() = tipoSangre != null ||
            antecedentes.isNotBlank() ||
            alergias.isNotBlank() ||
            medicacion.isNotBlank()
}

enum class TipoSangre(val etiqueta: String) {
    A_POSITIVO("A+"),
    A_NEGATIVO("A-"),
    B_POSITIVO("B+"),
    B_NEGATIVO("B-"),
    AB_POSITIVO("AB+"),
    AB_NEGATIVO("AB-"),
    O_POSITIVO("0+"),
    O_NEGATIVO("0-"),
}
