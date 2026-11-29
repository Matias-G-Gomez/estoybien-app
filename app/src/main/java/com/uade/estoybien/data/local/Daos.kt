package com.uade.estoybien.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.ResultadoEvento
import kotlinx.coroutines.flow.Flow

@Dao
interface PerfilDao {
    @Query("SELECT * FROM perfil WHERE id = ${PerfilEntity.ID_UNICO}")
    fun observar(): Flow<PerfilEntity?>

    @Upsert
    suspend fun guardar(perfil: PerfilEntity)
}

@Dao
abstract class ContactoDao {
    @Query("SELECT * FROM contactos ORDER BY prioridad")
    abstract fun observar(): Flow<List<ContactoEntity>>

    @Query("SELECT * FROM contactos ORDER BY prioridad")
    abstract suspend fun obtenerTodos(): List<ContactoEntity>

    @Query("SELECT * FROM contactos WHERE id = :id")
    abstract suspend fun obtener(id: Long): ContactoEntity?

    @Insert
    abstract suspend fun insertar(contacto: ContactoEntity): Long

    @Update
    abstract suspend fun actualizar(contacto: ContactoEntity)

    @Query("DELETE FROM contactos WHERE id = :id")
    abstract suspend fun eliminar(id: Long)

    @Query("UPDATE contactos SET prioridad = :prioridad WHERE id = :id")
    abstract suspend fun actualizarPrioridad(id: Long, prioridad: Int)

    @Transaction
    open suspend fun reordenar(idsEnOrden: List<Long>) {
        idsEnOrden.forEachIndexed { indice, id -> actualizarPrioridad(id, indice + 1) }
    }
}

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
