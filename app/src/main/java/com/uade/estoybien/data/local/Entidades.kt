package com.uade.estoybien.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.OrigenAlerta
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.model.TipoAviso
import com.uade.estoybien.domain.model.TipoSangre
import java.time.Instant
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

@Entity(tableName = "contactos")
data class ContactoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val telefono: String,
    val relacion: String,
    val prioridad: Int,
)

@Entity(tableName = "eventos")
data class EventoCaidaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fechaHora: Instant,
    val latitud: Double?,
    val longitud: Double?,
    val precisionMetros: Float?,
    val actividadDetectada: Actividad,
    val magnitudImpacto: Float,
    val resultado: ResultadoEvento,
    /** Versión 2 (P-30). El valor por defecto completa los eventos guardados antes de la migración. */
    @ColumnInfo(defaultValue = "AUTOMATICA") val origen: OrigenAlerta = OrigenAlerta.AUTOMATICA,
    /** Versión 2 (P-30, P-20). En SQLite un Boolean es 0 o 1. */
    @ColumnInfo(defaultValue = "0") val esPrueba: Boolean = false,
)

@Entity(
    tableName = "intentos_aviso",
    foreignKeys = [
        ForeignKey(
            entity = EventoCaidaEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventoId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("eventoId")],
)
data class IntentoAvisoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventoId: Long,
    /** Sin clave foránea: el contacto puede borrarse y el historial debe quedar igual. */
    val contactoId: Long?,
    val nombreContacto: String,
    val telefonoContacto: String,
    val tipo: TipoAviso,
    val estado: EstadoAviso,
    val fechaHora: Instant,
    val reintentos: Int,
)

data class EventoConIntentos(
    @Embedded val evento: EventoCaidaEntity,
    @Relation(parentColumn = "id", entityColumn = "eventoId")
    val intentos: List<IntentoAvisoEntity>,
)
