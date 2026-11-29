package com.uade.estoybien.data.local

import androidx.room.Embedded
import androidx.room.Relation

data class EventoConIntentos(
    @Embedded val evento: EventoCaidaEntity,
    @Relation(parentColumn = "id", entityColumn = "eventoId")
    val intentos: List<IntentoAvisoEntity>,
)
