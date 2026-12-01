package com.example.tunar.presentation

import com.example.tunar.data.repository.InMemoryTuningProfileRepository
import com.example.tunar.domain.model.ProfileStorageException
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.repository.TuningProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/** Perfiles en memoria que pueden fallar como si el sistema no dejara abrir la base. */
internal class FlakyProfiles(
    val real: InMemoryTuningProfileRepository = InMemoryTuningProfileRepository(),
) : TuningProfileRepository by real {
    var failReads = false
    var failWrites = false

    private fun error() = ProfileStorageException(IllegalStateException("SQLITE_CANTOPEN"))

    override fun observeActiveProProfile(): Flow<TuningProfile> = flow {
        if (failReads) throw error()
        emitAll(real.observeActiveProProfile())
    }

    override fun observeSavedProfiles(): Flow<List<TuningProfile>> = flow {
        if (failReads) throw error()
        emitAll(real.observeSavedProfiles())
    }

    override suspend fun setActiveProProfile(profile: TuningProfile) {
        if (failWrites) throw error()
        real.setActiveProProfile(profile)
    }

    override suspend fun saveProfile(profile: TuningProfile) {
        if (failWrites) throw error()
        real.saveProfile(profile)
    }

    override suspend fun deleteProfile(id: String) {
        if (failWrites) throw error()
        real.deleteProfile(id)
    }
}
