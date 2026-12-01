package com.example.tunar.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.example.tunar.domain.model.SettingsStorageException
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.repository.ChromaticReferenceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Referencia del afinador cromático guardada con Preferences DataStore. Es una preferencia del
 * usuario, no de este teléfono: va en un archivo aparte de la calibración, que sí entra en el
 * respaldo de Android.
 */
class DataStoreChromaticReferenceRepository(
    private val dataStore: DataStore<Preferences>,
) : ChromaticReferenceRepository {

    override val referenceA4Hz: Flow<Double> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        // Un valor faltante o fuera de rango vuelve a la referencia por defecto.
        .map { prefs ->
            prefs[REFERENCE_A4_HZ]?.takeIf(TuningProfile::isValidReference) ?: TuningProfile.DEFAULT_REFERENCE_HZ
        }
        .distinctUntilChanged()

    override suspend fun setReferenceA4Hz(referenceHz: Double) {
        try {
            dataStore.edit { prefs -> prefs[REFERENCE_A4_HZ] = referenceHz }
        } catch (e: IOException) {
            throw SettingsStorageException(e)
        }
    }

    private companion object {
        val REFERENCE_A4_HZ = doublePreferencesKey("chromatic_reference_a4_hz")
    }
}
