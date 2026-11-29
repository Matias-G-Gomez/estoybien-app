package com.uade.estoybien.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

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
