package com.example.tunar.data.repository

import android.database.sqlite.SQLiteException
import com.example.tunar.data.local.ProfileDao
import com.example.tunar.data.local.ProfileWithStrings
import com.example.tunar.data.local.ProfileEntity.Companion.WORKING_PROFILE_ID
import com.example.tunar.data.local.toDomainOrNull
import com.example.tunar.data.local.toEntity
import com.example.tunar.data.local.toStringEntities
import com.example.tunar.domain.model.BuiltInPresets
import com.example.tunar.domain.model.ProfileStorageException
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.repository.TuningProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Perfiles persistidos con Room (RF04). Los presets incluidos viven en el código; los perfiles
 * del usuario y el perfil de trabajo del Modo Pro, en la base.
 *
 * El perfil de trabajo se guarda en la fila [WORKING_PROFILE_ID] con el nombre del perfil del que
 * se cargó (sirve para proponerlo al guardar). Si todavía no hay ninguno (primer uso) se usa la
 * afinación estándar.
 *
 * Los errores de SQLite (por ejemplo, que el sistema no deje crear o abrir la base) se entregan
 * como [ProfileStorageException], tanto en los flujos como en las operaciones. Una fila que no
 * forma un perfil válido se omite de la lista (y el perfil de trabajo vuelve al estándar).
 */
class RoomTuningProfileRepository(
    private val dao: ProfileDao,
    private val clock: () -> Long = System::currentTimeMillis,
) : TuningProfileRepository {

    override val builtInPresets: List<TuningProfile> = BuiltInPresets.ALL

    override fun observeSavedProfiles(): Flow<List<TuningProfile>> =
        dao.observeSaved().map { rows -> rows.mapNotNull { it.toDomainOrNull() } }.distinctUntilChanged().storageErrors()

    override suspend fun findSavedByName(name: String): TuningProfile? = storage { dao.findSavedByName(name)?.toDomainOrNull() }

    override suspend fun saveProfile(profile: TuningProfile) {
        require(profile.id != WORKING_PROFILE_ID && profile.id.isNotBlank()) { "Id de perfil inválido" }
        storage { dao.save(profile.toEntity(), profile.toStringEntities(), clock()) }
    }

    override suspend fun deleteProfile(id: String) {
        if (id != WORKING_PROFILE_ID) storage { dao.delete(id) }
    }

    override fun observeActiveProProfile(): Flow<TuningProfile> =
        dao.observeById(WORKING_PROFILE_ID).map { it.toWorkingProfile() }.distinctUntilChanged().storageErrors()

    override suspend fun getActiveProProfile(): TuningProfile = storage { dao.getById(WORKING_PROFILE_ID).toWorkingProfile() }

    override suspend fun setActiveProProfile(profile: TuningProfile) = storage {
        dao.save(
            profile.toEntity(id = WORKING_PROFILE_ID),
            profile.toStringEntities(id = WORKING_PROFILE_ID),
            clock(),
        )
    }

    private fun ProfileWithStrings?.toWorkingProfile(): TuningProfile =
        this?.toDomainOrNull() ?: BuiltInPresets.STANDARD

    private fun <T> Flow<T>.storageErrors(): Flow<T> =
        catch { throw if (it is SQLiteException) ProfileStorageException(it) else it }

    private inline fun <T> storage(block: () -> T): T =
        try {
            block()
        } catch (e: SQLiteException) {
            throw ProfileStorageException(e)
        }
}
