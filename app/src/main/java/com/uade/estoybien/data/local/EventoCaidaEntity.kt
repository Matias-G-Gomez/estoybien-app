package com.uade.estoybien.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.OrigenAlerta
import com.uade.estoybien.domain.model.ResultadoEvento
import java.time.Instant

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
