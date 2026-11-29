package com.uade.estoybien.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.ResultadoEvento
import kotlinx.coroutines.flow.Flow

@Dao
interface EventoDao {
    @Transaction
    @Query("SELECT * FROM eventos ORDER BY fechaHora DESC")
    fun observarConIntentos(): Flow<List<EventoConIntentos>>

    @Transaction
    @Query("SELECT * FROM eventos WHERE id = :id")
    fun observarConIntentosPorId(id: Long): Flow<EventoConIntentos?>

    @Insert
    suspend fun insertar(evento: EventoCaidaEntity): Long

    @Query("UPDATE eventos SET resultado = :resultado WHERE id = :id")
    suspend fun actualizarResultado(id: Long, resultado: ResultadoEvento)

    @Query("UPDATE eventos SET latitud = :latitud, longitud = :longitud, precisionMetros = :precision WHERE id = :id")
    suspend fun actualizarUbicacion(id: Long, latitud: Double, longitud: Double, precision: Float?)

    @Insert
    suspend fun insertarIntento(intento: IntentoAvisoEntity): Long

    @Query("UPDATE intentos_aviso SET estado = :estado, reintentos = :reintentos WHERE id = :id")
    suspend fun actualizarIntento(id: Long, estado: EstadoAviso, reintentos: Int)
}
