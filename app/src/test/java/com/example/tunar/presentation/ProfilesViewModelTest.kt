package com.example.tunar.presentation

import com.example.tunar.domain.model.BuiltInPresets
import com.example.tunar.domain.usecase.DeleteProfileUseCase
import com.example.tunar.domain.usecase.EditProProfileUseCase
import com.example.tunar.domain.usecase.ExportProfileUseCase
import com.example.tunar.domain.usecase.ImportProfileUseCase
import com.example.tunar.presentation.profiles.ImportError
import com.example.tunar.presentation.profiles.ProfileList
import com.example.tunar.presentation.profiles.ProfilesMessage
import com.example.tunar.presentation.profiles.ProfilesViewModel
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

/** «Mis perfiles» ante errores del almacenamiento: la app avisa y no se cierra. */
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

    private fun viewModel() = ProfilesViewModel(
        repository = profiles,
        editProProfile = EditProProfileUseCase(profiles),
        deleteProfile = DeleteProfileUseCase(profiles),
        exportProfile = ExportProfileUseCase(),
        importProfile = ImportProfileUseCase(profiles) { "id-" + (++ids) },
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
}
