package com.example.tunar.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Un perfil de afinación. Además de los perfiles guardados por el usuario, la tabla tiene una
 * fila con id [WORKING_PROFILE_ID]: el perfil de trabajo del Modo Pro, que se guarda en cada
 * edición para no perderlo si el sistema cierra la app. Las consultas de la lista lo excluyen.
 */
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "reference_hz") val referenceHz: Double,
    /** Código estable del sistema de afinación: "EQUAL", "JUST" o "PYTHAGOREAN". */
    @ColumnInfo(name = "tuning_system") val tuningSystem: String,
    /** Tónica como número de clase de altura (0 = C … 11 = B). */
    val tonic: Int,
    /** Milisegundos desde 1970 (UTC). */
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
) {
    companion object {
        const val WORKING_PROFILE_ID = "working"
    }
}

/**
 * Una cuerda de un perfil. Relación 1 a N con [ProfileEntity]: al borrar el perfil se borran
 * sus cuerdas (CASCADE), porque una cuerda no tiene sentido sin su perfil.
 */
@Entity(
    tableName = "profile_strings",
    primaryKeys = ["profile_id", "position"],
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profile_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ProfileStringEntity(
    @ColumnInfo(name = "profile_id") val profileId: String,
    /** Orden de la cuerda: 0 es la más grave. */
    val position: Int,
    /** Nota como número MIDI (A4 = 69). */
    val midi: Int,
    @ColumnInfo(name = "cents_offset") val centsOffset: Double,
)

/** Resultado compuesto: un perfil con sus cuerdas. */
data class ProfileWithStrings(
    @Embedded val profile: ProfileEntity,
    @Relation(parentColumn = "id", entityColumn = "profile_id")
    val strings: List<ProfileStringEntity>,
)
