package com.example.tunar.data

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.tunar.data.local.TunarDatabase
import com.example.tunar.data.repository.RoomTuningProfileRepository
import com.example.tunar.domain.model.BuiltInPresets
import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.model.TuningSystem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.system.measureNanoTime

/**
 * Persistencia de perfiles con Room (RF04), sobre una base real del dispositivo.
 * Criterio del plan: perfiles idénticos después de cerrar y reabrir; prueba con 20 perfiles;
 * guardado o lectura en menos de 100 ms.
 */
@RunWith(AndroidJUnit4::class)
class ProfilePersistenceTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dbName = "tunar-test.db"

    @get:Rule
    val migrationHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        TunarDatabase::class.java,
    )

    private fun open(): TunarDatabase = Room.databaseBuilder(context, TunarDatabase::class.java, dbName).build()

    @After
    fun cleanUp() {
        context.deleteDatabase(dbName)
    }

    private fun sample(i: Int): TuningProfile {
        var p = if (i % 2 == 0) BuiltInPresets.STANDARD else BuiltInPresets.OPEN_D
        repeat(i % 3) { p = p.withAddedString() }
        return p.withTuningSystem(TuningSystem.entries[i % 3])
            .withTonic(NoteName.entries[i % 12])
            .withReference(430.0 + i * 0.5)
            .withStringCents(0, (i - 10) * 1.3)
            .copy(id = "perfil-$i", name = "Perfil %02d".format(i))
    }

    @Test
    fun veinte_perfiles_identicos_al_reabrir_la_base() = runTest {
        val profiles = (1..20).map(::sample)
        var db = open()
        var repo = RoomTuningProfileRepository(db.profileDao())
        val saveNanos = profiles.map { p -> measureNanoTime { repo.saveProfile(p) } }
        db.close() // equivale a cerrar la app: lo que queda es el archivo de la base

        db = open()
        repo = RoomTuningProfileRepository(db.profileDao())
        lateinit var read: List<TuningProfile>
        val readNanos = measureNanoTime { read = repo.observeSavedProfiles().first() }
        db.close()

        assertEquals(profiles.map { it.name }, read.map { it.name })
        profiles.zip(read).forEach { (expected, actual) ->
            assertEquals(expected.id, actual.id)
            assertTrue("${expected.name}: $expected\n$actual", expected.hasSameTuningAs(actual))
            assertEquals(expected.tonic, actual.tonic)
        }
        val maxSaveMs = saveNanos.max() / 1e6
        val readMs = readNanos / 1e6
        println("Room: guardado máx. %.1f ms, lectura de 20 perfiles %.1f ms".format(maxSaveMs, readMs))
        assertTrue("Guardado: $maxSaveMs ms", maxSaveMs < 100)
        assertTrue("Lectura: $readMs ms", readMs < 100)
    }

    @Test
    fun perfil_de_trabajo_se_conserva_y_no_aparece_en_la_lista() = runTest {
        var db = open()
        var repo = RoomTuningProfileRepository(db.profileDao())
        // Primer uso: sin perfil de trabajo guardado se usa el estándar.
        assertTrue(repo.getActiveProProfile().hasSameTuningAs(BuiltInPresets.STANDARD))

        val working = BuiltInPresets.DROP_D.withTuningSystem(TuningSystem.JUST_INTONATION).withStringCents(2, -4.5)
        repo.setActiveProProfile(working)
        db.close()

        db = open()
        repo = RoomTuningProfileRepository(db.profileDao())
        val restored = repo.getActiveProProfile()
        assertTrue(restored.hasSameTuningAs(working))
        assertEquals(working.name, restored.name)
        assertEquals(emptyList<TuningProfile>(), repo.observeSavedProfiles().first())
        db.close()
    }

    @Test
    fun reemplazar_conserva_las_cuerdas_y_borrar_las_elimina_en_cascada() = runTest {
        val db = open()
        val dao = db.profileDao()
        val repo = RoomTuningProfileRepository(dao)
        val eight = sample(6).withAddedString().withAddedString() // 6 cuerdas + 2
        repo.saveProfile(eight)
        // Reemplazar con menos cuerdas no deja cuerdas viejas sueltas.
        repo.saveProfile(eight.withRemovedString().withRemovedString().withRemovedString())
        assertEquals(eight.strings.size - 3, repo.findSavedByName(eight.name.uppercase())!!.strings.size)

        repo.deleteProfile(eight.id)
        assertEquals(null, repo.findSavedByName(eight.name))
        val orphanStrings = db.openHelper.readableDatabase
            .query("SELECT COUNT(*) FROM profile_strings WHERE profile_id = ?", arrayOf(eight.id))
            .use { it.moveToFirst(); it.getInt(0) }
        assertEquals(0, orphanStrings)
        db.close()
    }

    /** El esquema exportado (app/schemas) coincide con las entidades: base para futuras migraciones. */
    @Test
    fun esquema_version_1_exportado() {
        migrationHelper.createDatabase("tunar-schema-test.db", 1).close()
        migrationHelper.runMigrationsAndValidate("tunar-schema-test.db", 1, true).close()
        context.deleteDatabase("tunar-schema-test.db")
    }
}
