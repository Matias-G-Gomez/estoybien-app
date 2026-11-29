package com.uade.estoybien.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.TipoAviso
import java.time.Instant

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
