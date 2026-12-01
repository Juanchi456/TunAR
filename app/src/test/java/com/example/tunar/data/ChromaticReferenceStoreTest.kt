package com.example.tunar.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import com.example.tunar.data.repository.DataStoreChromaticReferenceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Referencia del afinador cromático guardada con DataStore, sobre un archivo temporal real. */
class ChromaticReferenceStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scopes = mutableListOf<CoroutineScope>()

    @After
    fun tearDown() = scopes.forEach { it.cancel() }

    private fun open(file: File): DataStore<Preferences> {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob()).also { scopes += it }
        return PreferenceDataStoreFactory.create(scope = scope) { file }
    }

    private fun newFile() = File(folder.root, "user_${scopes.size}.preferences_pb")

    @Test
    fun `sin nada guardado la referencia es 440 Hz`() = runBlocking {
        assertEquals(440.0, DataStoreChromaticReferenceRepository(open(newFile())).referenceA4Hz.first(), 0.0)
    }

    @Test
    fun `la referencia se conserva al reabrir`() = runBlocking {
        val file = newFile()
        DataStoreChromaticReferenceRepository(open(file)).setReferenceA4Hz(432.0)
        scopes.last().cancel() // se cierra el DataStore: queda solo el archivo

        val reopened = DataStoreChromaticReferenceRepository(open(file))
        assertEquals(432.0, reopened.referenceA4Hz.first(), 0.0)
    }

    @Test
    fun `un valor fuera de rango vuelve a 440 Hz`() = runBlocking {
        val store = open(newFile())
        store.edit { it[doublePreferencesKey("chromatic_reference_a4_hz")] = 1_000.0 }
        assertEquals(440.0, DataStoreChromaticReferenceRepository(store).referenceA4Hz.first(), 0.0)
    }
}
