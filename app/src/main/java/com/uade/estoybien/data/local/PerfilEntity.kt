package com.uade.estoybien.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.uade.estoybien.domain.model.TipoSangre
import java.time.LocalDate

@Entity(tableName = "perfil")
data class PerfilEntity(
    /** Registro único: siempre se guarda con id 1. */
    @PrimaryKey val id: Int = ID_UNICO,
    val nombre: String,
    val fechaNacimiento: LocalDate?,
    val tipoSangre: TipoSangre?,
    val antecedentes: String,
    val alergias: String,
    val medicacion: String,
) {
    companion object {
        const val ID_UNICO = 1
    }
}
