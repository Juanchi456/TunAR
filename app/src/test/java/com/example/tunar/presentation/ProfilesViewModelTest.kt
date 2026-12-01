package com.example.tunar.presentation

import androidx.lifecycle.SavedStateHandle
import com.example.tunar.domain.model.BuiltInPresets
import com.example.tunar.domain.usecase.DeleteProfileUseCase
import com.example.tunar.domain.usecase.EditProProfileUseCase
import com.example.tunar.domain.usecase.ExportProfileUseCase
import com.example.tunar.domain.usecase.ImportProfileUseCase
import com.example.tunar.domain.usecase.RenameProfileUseCase
import com.example.tunar.presentation.profiles.ImportError
import com.example.tunar.presentation.profiles.ProfileList
import com.example.tunar.presentation.profiles.ProfilesEvent
import com.example.tunar.presentation.profiles.ProfilesMessage
import com.example.tunar.presentation.profiles.ProfilesViewModel
import com.example.tunar.presentation.profiles.RenameError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** «Mis perfiles»: renombrar, recuperar los diálogos y avisar los errores del almacenamiento sin cerrarse. */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfilesViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val profiles = FlakyProfiles()
    private val slide = BuiltInPresets.OPEN_D.copy(id = "slide", name = "Slide")
    private var ids = 0

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val editPro = EditProProfileUseCase(profiles)

    private fun viewModel(savedState: SavedStateHandle = SavedStateHandle()) = ProfilesViewModel(
        repository = profiles,
        editProProfile = editPro,
        deleteProfile = DeleteProfileUseCase(profiles),
        exportProfile = ExportProfileUseCase(),
        importProfile = ImportProfileUseCase(profiles) { "id-" + (++ids) },
        renameProfile = RenameProfileUseCase(profiles, editPro),
        savedState = savedState,
    )

    @Test
    fun `si no se puede leer la lista muestra el error y reintentar lo resuelve`() = runTest(dispatcher) {
        profiles.real.saveProfile(slide)
        profiles.failReads = true
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }

        assertEquals(ProfileList.Unavailable, vm.uiState.value.list)

        profiles.failReads = false
        vm.onStorageRetry()

        assertEquals(ProfileList.Loaded(listOf(slide)), vm.uiState.value.list)
    }

    @Test
    fun `un borrado que no se puede guardar se avisa y el perfil sigue en la lista`() = runTest(dispatcher) {
        profiles.real.saveProfile(slide)
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        profiles.failWrites = true

        vm.onDeleteRequested(slide)
        vm.onDeleteConfirmed()

        assertEquals(ProfilesMessage.StorageError, vm.uiState.value.message)
        assertEquals(ProfileList.Loaded(listOf(slide)), vm.uiState.value.list)
    }

    @Test
    fun `deshacer y cargar en el Modo Pro avisan si no se pueden guardar`() = runTest(dispatcher) {
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        profiles.failWrites = true

        vm.onUndoDelete(slide)
        assertEquals(ProfilesMessage.StorageError, vm.uiState.value.message)

        vm.onMessageShown()
        vm.onLoad(slide)
        assertEquals(ProfilesMessage.StorageError, vm.uiState.value.message)
    }

    @Test
    fun `importar sin poder guardar deja el dialogo abierto con el codigo`() = runTest(dispatcher) {
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        val code = vm.shareCode(slide)
        profiles.failWrites = true

        vm.onImportClicked()
        vm.onImportTextChanged(code)
        vm.onImportConfirmed()

        val dialog = vm.uiState.value.importDialog!!
        assertEquals(code, dialog.text)
        assertEquals(ImportError.STORAGE, dialog.error)
        assertNull(vm.uiState.value.message)
        assertTrue(profiles.real.observeSavedProfiles().first().isEmpty())
    }

    @Test
    fun `renombrar actualiza la lista y un nombre de otro perfil se rechaza con su nombre`() = runTest(dispatcher) {
        val otro = slide.copy(id = "otro", name = "Otro")
        profiles.real.saveProfile(slide)
        profiles.real.saveProfile(otro)
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }

        vm.onRenameRequested(slide)
        assertEquals("Slide", vm.uiState.value.renameDialog?.name)
        vm.onRenameTextChanged("otro")
        vm.onRenameConfirmed()
        assertEquals(RenameError.TAKEN, vm.uiState.value.renameDialog?.error)
        assertEquals("Otro", vm.uiState.value.renameDialog?.takenBy)

        vm.onRenameTextChanged("Slide en Re")
        assertNull(vm.uiState.value.renameDialog?.error)
        vm.onRenameConfirmed()

        assertNull(vm.uiState.value.renameDialog)
        val names = (vm.uiState.value.list as ProfileList.Loaded).profiles.map { it.id to it.name }.toSet()
        assertEquals(setOf("slide" to "Slide en Re", "otro" to "Otro"), names)
    }

    @Test
    fun `renombrar sin poder guardar deja el dialogo abierto con el error`() = runTest(dispatcher) {
        profiles.real.saveProfile(slide)
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        profiles.failWrites = true

        vm.onRenameRequested(slide)
        vm.onRenameTextChanged("Nuevo")
        vm.onRenameConfirmed()

        assertEquals(RenameError.STORAGE, vm.uiState.value.renameDialog?.error)
        assertEquals("Nuevo", vm.uiState.value.renameDialog?.name)
    }

    @Test
    fun `los dialogos de importar y renombrar se recuperan si Android cierra el proceso`() = runTest(dispatcher) {
        profiles.real.saveProfile(slide)
        val savedState = SavedStateHandle()
        val before = viewModel(savedState)
        backgroundScope.launch { before.uiState.collect {} }
        before.onImportClicked()
        before.onImportTextChanged("TUNAR1-a medio pegar")
        before.onRenameRequested(slide)
        before.onRenameTextChanged("Slide 2")

        val after = viewModel(savedState)
        backgroundScope.launch { after.uiState.collect {} }
        assertEquals("TUNAR1-a medio pegar", after.uiState.value.importDialog?.text)
        assertEquals("Slide 2", after.uiState.value.renameDialog?.name)

        // El diálogo recuperado sigue funcionando: confirma sobre el perfil guardado.
        after.onRenameConfirmed()
        assertEquals(listOf("Slide 2"), (after.uiState.value.list as ProfileList.Loaded).profiles.map { it.name })

        after.onImportDismissed()
        assertNull(viewModel(savedState).uiState.value.importDialog)
    }

    @Test
    fun `cargar un perfil avisa que hay que volver al Pro solo despues de guardarlo`() = runTest(dispatcher) {
        val vm = viewModel()
        val events = mutableListOf<ProfilesEvent>()
        backgroundScope.launch { vm.uiState.collect {} }
        backgroundScope.launch { vm.events.collect { events += it } }

        profiles.failWrites = true
        vm.onLoad(slide)
        assertEquals(emptyList<ProfilesEvent>(), events)
        assertEquals(ProfilesMessage.StorageError, vm.uiState.value.message)

        profiles.failWrites = false
        vm.onLoad(slide)
        assertEquals(listOf<ProfilesEvent>(ProfilesEvent.ProfileLoaded), events)
        assertEquals(slide, profiles.real.getActiveProProfile())
    }
}
