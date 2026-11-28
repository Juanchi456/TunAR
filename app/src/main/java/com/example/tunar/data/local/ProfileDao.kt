package com.example.tunar.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.tunar.data.local.ProfileEntity.Companion.WORKING_PROFILE_ID
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ProfileDao {

    @Transaction
    @Query("SELECT * FROM profiles WHERE id <> '$WORKING_PROFILE_ID' ORDER BY name COLLATE NOCASE")
    abstract fun observeSaved(): Flow<List<ProfileWithStrings>>

    @Transaction
    @Query("SELECT * FROM profiles WHERE id = :id")
    abstract fun observeById(id: String): Flow<ProfileWithStrings?>

    @Transaction
    @Query("SELECT * FROM profiles WHERE id = :id")
    abstract suspend fun getById(id: String): ProfileWithStrings?

    @Transaction
    @Query(
        "SELECT * FROM profiles WHERE id <> '$WORKING_PROFILE_ID' AND name = :name COLLATE NOCASE LIMIT 1",
    )
    abstract suspend fun findSavedByName(name: String): ProfileWithStrings?

    @Query("SELECT created_at FROM profiles WHERE id = :id")
    protected abstract suspend fun createdAt(id: String): Long?

    /** Inserta o actualiza la fila del perfil sin borrarla (un REPLACE borraría sus cuerdas en cascada). */
    @Upsert
    protected abstract suspend fun upsertProfile(profile: ProfileEntity)

    @Query("DELETE FROM profile_strings WHERE profile_id = :profileId")
    protected abstract suspend fun deleteStrings(profileId: String)

    @Insert
    protected abstract suspend fun insertStrings(strings: List<ProfileStringEntity>)

    @Query("DELETE FROM profiles WHERE id = :id")
    abstract suspend fun delete(id: String): Int

    /**
     * Guarda un perfil con sus cuerdas en una sola transacción: nunca queda un perfil con la
     * mitad de las cuerdas. Conserva la fecha de creación si el perfil ya existía.
     */
    @Transaction
    open suspend fun save(profile: ProfileEntity, strings: List<ProfileStringEntity>, now: Long) {
        upsertProfile(profile.copy(createdAt = createdAt(profile.id) ?: now, updatedAt = now))
        deleteStrings(profile.id)
        insertStrings(strings)
    }
}
