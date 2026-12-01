package com.example.tunar.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.example.tunar.data.local.DetectionConfigPreferences
import com.example.tunar.domain.model.DetectionConfig
import com.example.tunar.domain.model.SettingsStorageException
import com.example.tunar.domain.repository.DetectionConfigRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Configuración de detección guardada con Preferences DataStore. Son pocos valores sueltos de
 * configuración del dispositivo: no justifican una tabla de Room y no viajan en el código para
 * compartir perfiles (la calibración depende de cada teléfono).
 */
class DataStoreDetectionConfigRepository(
    private val dataStore: DataStore<Preferences>,
) : DetectionConfigRepository {

    override val config: Flow<DetectionConfig> = dataStore.data
        // Si el archivo no se puede leer, el afinador sigue con los valores por defecto.
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map(DetectionConfigPreferences::read)
        .distinctUntilChanged()

    override suspend fun update(config: DetectionConfig) {
        try {
            dataStore.edit { prefs -> DetectionConfigPreferences.write(prefs, config) }
        } catch (e: IOException) {
            throw SettingsStorageException(e)
        }
    }
}
