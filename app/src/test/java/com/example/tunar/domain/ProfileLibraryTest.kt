package com.example.tunar.domain

import com.example.tunar.data.repository.InMemoryTuningProfileRepository
import com.example.tunar.domain.model.BuiltInPresets
import com.example.tunar.domain.model.ProfileName
import com.example.tunar.domain.share.ProfileShareCode
import com.example.tunar.domain.usecase.DeleteProfileUseCase
import com.example.tunar.domain.usecase.EditProProfileUseCase
import com.example.tunar.domain.usecase.ImportProfileUseCase
import com.example.tunar.domain.usecase.RenameProfileUseCase
import com.example.tunar.domain.usecase.SaveProfileUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileLibraryTest {

    private val repo = InMemoryTuningProfileRepository()
    private var ids = 0
    private val save = SaveProfileUseCase(repo) { "id-${++ids}" }
    private val import = ImportProfileUseCase(repo) { "id-${++ids}" }
    private val edit = EditProProfileUseCase(repo)

    private suspend fun savedNames() = repo.observeSavedProfiles().first().map { it.name }

    @Test
    fun `reglas del nombre`() {
        assertEquals("Drop C grave", ProfileName.normalize("  Drop   C\ngrave "))
        assertEquals(ProfileName.Error.EMPTY, ProfileName.validate(ProfileName.normalize("   ")))
        assertEquals(ProfileName.Error.TOO_LONG, ProfileName.validate("x".repeat(31)))
        assertEquals(null, ProfileName.validate("x".repeat(30)))
        assertEquals("A", ProfileName.firstFree("A", listOf("B")))
        assertEquals("A (2)", ProfileName.firstFree("A", listOf("a")))
        assertEquals("A (3)", ProfileName.firstFree("A", listOf("A", "a (2)")))
        val long = "x".repeat(30)
        assertEquals("x".repeat(26) + " (2)", ProfileName.firstFree(long, listOf(long)))
    }

    @Test
    fun `guardar crea, valida y pide confirmar el reemplazo`() = runTest {
        edit.load(BuiltInPresets.OPEN_D)
        assertEquals(SaveProfileUseCase.Result.ReservedName, save("open d"))
        assertTrue(save("") is SaveProfileUseCase.Result.InvalidName)

        val first = save("Slide") as SaveProfileUseCase.Result.Saved
        assertEquals(false, first.replaced)
        assertEquals("id-1", first.profile.id)
        // El perfil de trabajo pasa a llamarse como el guardado.
        assertEquals("Slide", repo.getActiveProProfile().name)

        edit.setReference(432.0)
        val conflict = save("SLIDE") as SaveProfileUseCase.Result.NeedsReplaceConfirmation
        assertEquals("Slide", conflict.existing.name)
        val replaced = save("SLIDE", replaceExisting = true) as SaveProfileUseCase.Result.Saved
        assertEquals(true, replaced.replaced)
        assertEquals("id-1", replaced.profile.id) // mismo perfil, no uno nuevo
        assertEquals(listOf("SLIDE"), savedNames())
        assertEquals(432.0, repo.observeSavedProfiles().first().single().referenceA4Hz, 0.0)
    }

    @Test
    fun `importar crea un perfil nuevo con nombre libre`() = runTest {
        edit.load(BuiltInPresets.DROP_D)
        save("Mío")
        val code = ProfileShareCode.encode(repo.getActiveProProfile())

        val imported = import("Te paso esta: $code") as ImportProfileUseCase.Result.Imported
        assertEquals("Mío (2)", imported.profile.name)
        assertTrue(imported.profile.hasSameTuningAs(BuiltInPresets.DROP_D))
        assertEquals(listOf("Mío", "Mío (2)"), savedNames())

        // Un código con el nombre de un preset incluido también se renombra.
        val preset = import(ProfileShareCode.encode(BuiltInPresets.STANDARD)) as ImportProfileUseCase.Result.Imported
        assertEquals("Estándar (2)", preset.profile.name)

        val invalid = import("cualquier cosa") as ImportProfileUseCase.Result.Invalid
        assertEquals(ProfileShareCode.DecodeError.NotACode, invalid.error)
        assertEquals(3, savedNames().size)
    }

    @Test
    fun `renombrar conserva el id y el contenido, valida el nombre y no pisa otro perfil`() = runTest {
        val rename = RenameProfileUseCase(repo, edit)
        edit.load(BuiltInPresets.DROP_D)
        save("Uno")
        save("Dos")
        val uno = repo.findSavedByName("Uno")!!

        assertEquals(RenameProfileUseCase.Result.ReservedName, rename(uno, "drop d"))
        assertTrue(rename(uno, "  ") is RenameProfileUseCase.Result.InvalidName)
        val taken = rename(uno, "dos") as RenameProfileUseCase.Result.NameTaken
        assertEquals("Dos", taken.existing.name)

        val renamed = rename(uno, "  Drop   D grave ") as RenameProfileUseCase.Result.Renamed
        assertEquals("Drop D grave", renamed.profile.name)
        assertEquals(uno.id, renamed.profile.id)
        assertTrue(renamed.profile.hasSameTuningAs(uno))
        assertEquals(listOf("Dos", "Drop D grave"), savedNames().sorted())

        // Cambiar solo mayúsculas del propio nombre está permitido.
        val cased = rename(renamed.profile, "drop d GRAVE") as RenameProfileUseCase.Result.Renamed
        assertEquals("drop d GRAVE", cased.profile.name)
    }

    @Test
    fun `renombrar el perfil cargado en el Modo Pro le cambia el nombre al perfil de trabajo`() = runTest {
        val rename = RenameProfileUseCase(repo, edit)
        edit.load(BuiltInPresets.OPEN_D)
        save("Slide")
        save("Otro") // el perfil de trabajo ahora conserva «Otro»
        edit.load(repo.findSavedByName("Slide")!!)

        rename(repo.findSavedByName("Otro")!!, "Otro nuevo")
        assertEquals("Slide", repo.getActiveProProfile().name)

        rename(repo.findSavedByName("Slide")!!, "Slide abierto")
        assertEquals("Slide abierto", repo.getActiveProProfile().name)
    }

    @Test
    fun `borrar y deshacer`() = runTest {
        val delete = DeleteProfileUseCase(repo)
        save("Uno")
        val profile = repo.observeSavedProfiles().first().single()
        delete(profile)
        assertEquals(emptyList<String>(), savedNames())
        delete.undo(profile)
        assertEquals(listOf("Uno"), savedNames())
    }
}
