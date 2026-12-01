package com.example.tunar.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Base local de TunAR. Versión 1: perfiles y sus cuerdas. El esquema se exporta en
 * `app/schemas/` para revisar y probar las migraciones de versiones futuras.
 */
@Database(
    entities = [ProfileEntity::class, ProfileStringEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class TunarDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao

    companion object {
        const val NAME = "tunar.db"
    }
}
