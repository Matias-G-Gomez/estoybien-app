package com.uade.estoybien.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import java.time.Instant
import java.time.LocalDate

/**
 * Fuente de verdad local (Offline First): perfil, contactos, eventos e intentos de aviso.
 *
 * Versiones (los esquemas quedan en `app/schemas/`):
 * - 1: primera versión.
 * - 2 (P-30): `eventos` suma `origen` (detector o "Pedir ayuda") y `esPrueba`. La migración la
 *   genera Room comparando 1.json con 2.json, y conserva el historial que ya estaba guardado.
 */
@Database(
    entities = [
        PerfilEntity::class,
        ContactoEntity::class,
        EventoCaidaEntity::class,
        IntentoAvisoEntity::class,
    ],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@TypeConverters(Convertidores::class)
abstract class EstoyBienDatabase : RoomDatabase() {
    abstract fun perfilDao(): PerfilDao
    abstract fun contactoDao(): ContactoDao
    abstract fun eventoDao(): EventoDao

    companion object {
        const val NOMBRE = "estoybien.db"
    }
}

class Convertidores {
    @TypeConverter
    fun instantALong(valor: Instant?): Long? = valor?.toEpochMilli()

    @TypeConverter
    fun longAInstant(valor: Long?): Instant? = valor?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun fechaALong(valor: LocalDate?): Long? = valor?.toEpochDay()

    @TypeConverter
    fun longAFecha(valor: Long?): LocalDate? = valor?.let(LocalDate::ofEpochDay)
}
