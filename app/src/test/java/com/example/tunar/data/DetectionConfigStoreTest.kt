package com.example.tunar.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.tunar.data.repository.DataStoreDetectionConfigRepository
import com.example.tunar.domain.model.DetectionConfig
import com.example.tunar.domain.model.PitchAlgorithm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Configuración de detección guardada con DataStore, sobre un archivo temporal real. */
class DetectionConfigStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scopes = mutableListOf<CoroutineScope>()

    @After
    fun tearDown() = scopes.forEach { it.cancel() }

    /** Abre el archivo como lo haría la app en un arranque nuevo. */
    private fun open(file: File): DataStore<Preferences> {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob()).also { scopes += it }
        return PreferenceDataStoreFactory.create(scope = scope) { file }
    }

    private fun newFile() = File(folder.root, "detection_${scopes.size}.preferences_pb")

    @Test
    fun `fastyin es el algoritmo por defecto`() {
        assertEquals(PitchAlgorithm.FAST_YIN, DetectionConfig().algorithm)
        assertTrue(DetectionConfig(sampleRateCorrection = 1.0001).hasDefaultParameters)
        assertFalse(DetectionConfig(algorithm = PitchAlgorithm.YIN).hasDefaultParameters)
    }

    @Test
    fun `sin nada guardado se usan los valores por defecto`() = runBlocking {
        val repo = DataStoreDetectionConfigRepository(open(newFile()))
        assertEquals(DetectionConfig(), repo.config.first())
    }

    @Test
    fun `la configuracion se conserva al reabrir`() = runBlocking {
        val file = newFile()
        val custom = DetectionConfig(
            algorithm = PitchAlgorithm.MPM,
            sampleRate = 48_000,
            bufferSize = 8192,
            hopSize = 2048,
            algorithmThreshold = 0.93,
            minProbability = 0.7,
            silenceThresholdDb = -60.0,
            sampleRateCorrection = 1.000_004_5,
        )
        DataStoreDetectionConfigRepository(open(file)).update(custom)
        scopes.last().cancel() // se cierra el DataStore: queda solo el archivo

        val reopened = DataStoreDetectionConfigRepository(open(file))
        assertEquals(custom, reopened.config.first())
    }

    @Test
    fun `valores guardados invalidos o faltantes usan los por defecto`() = runBlocking {
        val store = open(newFile())
        store.edit {
            it[intPreferencesKey("schema_version")] = 1
            it[stringPreferencesKey("algorithm")] = "ALGORITMO_QUE_YA_NO_EXISTE"
            it[intPreferencesKey("buffer_size")] = 2048
        }
        val config = DataStoreDetectionConfigRepository(store).config.first()
        assertEquals(PitchAlgorithm.FAST_YIN, config.algorithm)
        assertEquals(2048, config.bufferSize)
        assertEquals(1024, config.hopSize)

        // Combinación imposible (hop mayor que el buffer): configuración por defecto completa.
        store.edit { it[intPreferencesKey("hop_size")] = 4096 }
        assertEquals(DetectionConfig(), DataStoreDetectionConfigRepository(store).config.first())
    }
}
