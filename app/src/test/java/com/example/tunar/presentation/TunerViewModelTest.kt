package com.example.tunar.presentation

import com.example.tunar.data.repository.InMemoryDetectionConfigRepository
import com.example.tunar.data.repository.InMemoryTuningProfileRepository
import com.example.tunar.domain.model.AudioCaptureException
import com.example.tunar.domain.model.BuiltInPresets
import com.example.tunar.domain.model.DetectionConfig
import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.PitchSample
import com.example.tunar.domain.model.SampleRateMeasurement
import com.example.tunar.domain.model.TuningStatus
import com.example.tunar.domain.model.TuningSystem
import com.example.tunar.domain.music.TuningMath
import com.example.tunar.domain.repository.AudioRepository
import com.example.tunar.domain.usecase.AnalyzePitchUseCase
import com.example.tunar.domain.usecase.EditProProfileUseCase
import com.example.tunar.domain.usecase.ObservePitchUseCase
import com.example.tunar.domain.usecase.SaveProfileUseCase
import com.example.tunar.presentation.common.MicPermission
import com.example.tunar.presentation.tuner.TunerDisplay
import com.example.tunar.presentation.tuner.SaveNameError
import com.example.tunar.presentation.tuner.TunerMessage
import com.example.tunar.presentation.tuner.TunerMode
import com.example.tunar.presentation.tuner.TunerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TunerViewModelTest {

    /** Micrófono falso: emite lo que el test le manda. */
    private class FakeAudio : AudioRepository {
        val samples = MutableSharedFlow<PitchSample>()
        var failWith: Throwable? = null
        override fun pitchSamples(config: DetectionConfig): Flow<PitchSample> = flow {
            failWith?.let { throw it }
            samples.collect { emit(it) }
        }
        override suspend fun measureSampleRate(nominalRate: Int, durationMillis: Long) =
            SampleRateMeasurement(nominalRate, nominalRate.toDouble(), durationMillis, "fake")
    }

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var audio: FakeAudio
    private lateinit var profiles: InMemoryTuningProfileRepository
    private var ids = 0

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        audio = FakeAudio()
        profiles = InMemoryTuningProfileRepository()
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(mode: TunerMode) = TunerViewModel(
        mode = mode,
        observePitch = ObservePitchUseCase(audio),
        analyzePitch = AnalyzePitchUseCase(),
        editProProfile = EditProProfileUseCase(profiles),
        saveProfile = SaveProfileUseCase(profiles) { "id-" + (++ids) },
        profileRepository = profiles,
        detectionConfigRepository = InMemoryDetectionConfigRepository(),
    )

    private fun pitched(hz: Double) = PitchSample(hz, 0.95, -20.0, 0L, 0L)

    @Test
    fun `sin permiso no abre el microfono y al concederlo muestra la lectura`() = runTest(dispatcher) {
        val vm = viewModel(TunerMode.BASIC)
        backgroundScope.launch { vm.uiState.collect {} }
        assertEquals(TunerDisplay.NeedsPermission, vm.uiState.value.display)

        vm.onPermissionResult(MicPermission.GRANTED)
        assertEquals(TunerDisplay.Starting, vm.uiState.value.display)

        val e2 = TuningMath.frequencyOf(Pitch(NoteName.E, 2), 440.0)
        audio.samples.emit(pitched(TuningMath.applyCents(e2, -20.0)))
        audio.samples.emit(pitched(TuningMath.applyCents(e2, -20.0)))
        val reading = (vm.uiState.value.display as TunerDisplay.Reading).reading
        assertEquals(0, reading.targetStringIndex)
        assertEquals(TuningStatus.FLAT, reading.status)
        assertEquals(-20.0, reading.centsFromTarget, 1e-6)
    }

    @Test
    fun `rechazo permanente y error de microfono`() = runTest(dispatcher) {
        val vm = viewModel(TunerMode.BASIC)
        backgroundScope.launch { vm.uiState.collect {} }
        vm.onPermissionResult(MicPermission.PERMANENTLY_DENIED)
        assertEquals(TunerDisplay.PermissionBlocked, vm.uiState.value.display)

        audio.failWith = AudioCaptureException.Unavailable("ocupado")
        vm.onPermissionChecked(granted = true)
        assertTrue(vm.uiState.value.display is TunerDisplay.Error)

        audio.failWith = null
        vm.onRetry()
        assertEquals(TunerDisplay.Starting, vm.uiState.value.display)
    }

    @Test
    fun `modo Pro edita el perfil y el Basico queda en estandar`() = runTest(dispatcher) {
        val pro = viewModel(TunerMode.PRO)
        val basic = viewModel(TunerMode.BASIC)
        backgroundScope.launch { pro.uiState.collect {} }
        backgroundScope.launch { basic.uiState.collect {} }

        pro.onToggleEditing()
        pro.onAddString()
        pro.onStringTapped(0)
        pro.onStringEdited(Pitch(NoteName.A, 1), centsOffset = -3.04)
        assertEquals(7, pro.uiState.value.profile.strings.size)
        assertEquals("A1", pro.uiState.value.profile.strings.first().pitch.label)
        assertEquals(-3.0, pro.uiState.value.profile.strings.first().centsOffset, 0.0)
        assertEquals(null, pro.uiState.value.matchingPreset)

        // Básico ignora la edición y sigue en estándar.
        basic.onAddString()
        assertEquals(BuiltInPresets.STANDARD.strings, basic.uiState.value.profile.strings)

        // RF03: un nuevo ViewModel Pro (volver al modo) recupera el último perfil.
        val proAgain = viewModel(TunerMode.PRO)
        backgroundScope.launch { proAgain.uiState.collect {} }
        assertEquals(7, proAgain.uiState.value.profile.strings.size)

        pro.onPresetSelected(BuiltInPresets.DROP_D)
        assertEquals(BuiltInPresets.DROP_D.id, pro.uiState.value.matchingPreset?.id)
    }

    @Test
    fun `sistema y tonica en modo Pro`() = runTest(dispatcher) {
        val pro = viewModel(TunerMode.PRO)
        backgroundScope.launch { pro.uiState.collect {} }
        pro.onPermissionResult(MicPermission.GRANTED)
        pro.onPresetSelected(BuiltInPresets.OPEN_D)
        pro.onTuningSystemSelected(TuningSystem.JUST_INTONATION)
        assertEquals(TuningSystem.JUST_INTONATION, pro.uiState.value.profile.tuningSystem)
        assertEquals(null, pro.uiState.value.matchingPreset)

        // Un F#3 temperado queda 13,7 ¢ agudo para la tercera justa sobre D.
        val fSharp = TuningMath.frequencyOf(Pitch(NoteName.F_SHARP, 3), 440.0)
        repeat(2) { audio.samples.emit(pitched(fSharp)) }
        val reading = (pro.uiState.value.display as TunerDisplay.Reading).reading
        assertEquals(3, reading.targetStringIndex)
        assertEquals(13.69, reading.centsFromTarget, 0.01)

        pro.onTonicSelected(NoteName.F_SHARP)
        assertEquals(NoteName.F_SHARP, pro.uiState.value.profile.tonic)

        // Volver a temperamento igual recupera el preset (la tónica no cuenta).
        pro.onTuningSystemSelected(TuningSystem.EQUAL_TEMPERAMENT)
        assertEquals(BuiltInPresets.OPEN_D.id, pro.uiState.value.matchingPreset?.id)
    }

    @Test
    fun `guardar el perfil con nombre y confirmar el reemplazo`() = runTest(dispatcher) {
        val pro = viewModel(TunerMode.PRO)
        backgroundScope.launch { pro.uiState.collect {} }
        pro.onPresetSelected(BuiltInPresets.DROP_D)
        pro.onTuningSystemSelected(TuningSystem.JUST_INTONATION)

        // Desde un preset incluido no se propone su nombre.
        pro.onSaveClicked()
        assertEquals("", pro.uiState.value.saveDialog?.name)
        pro.onSaveConfirmed()
        assertEquals(SaveNameError.EMPTY, pro.uiState.value.saveDialog?.error)
        pro.onSaveNameChanged("drop d")
        pro.onSaveConfirmed()
        assertEquals(SaveNameError.RESERVED, pro.uiState.value.saveDialog?.error)

        pro.onSaveNameChanged("  Drop D   justa ")
        pro.onSaveConfirmed()
        assertEquals(null, pro.uiState.value.saveDialog)
        assertEquals(TunerMessage.Saved("Drop D justa", replaced = false), pro.uiState.value.message)
        assertEquals(listOf("Drop D justa"), pro.uiState.value.savedProfiles.map { it.name })
        assertEquals("Drop D justa", pro.uiState.value.matchingPreset?.name)

        // Editar y volver a guardar con el mismo nombre pide confirmación y reemplaza.
        pro.onReferenceChanged(432.0)
        assertEquals(null, pro.uiState.value.matchingPreset)
        pro.onSaveClicked()
        assertEquals("Drop D justa", pro.uiState.value.saveDialog?.name)
        pro.onSaveConfirmed()
        assertEquals("Drop D justa", pro.uiState.value.saveDialog?.replacing)
        pro.onSaveConfirmed()
        assertEquals(TunerMessage.Saved("Drop D justa", replaced = true), pro.uiState.value.message)
        assertEquals(1, pro.uiState.value.savedProfiles.size)
        assertEquals(432.0, pro.uiState.value.savedProfiles.single().referenceA4Hz, 0.0)
    }

    @Test
    fun `fijar una cuerda cambia el objetivo`() = runTest(dispatcher) {
        val vm = viewModel(TunerMode.BASIC)
        backgroundScope.launch { vm.uiState.collect {} }
        vm.onPermissionResult(MicPermission.GRANTED)
        vm.onStringTapped(1) // A2
        val e2 = TuningMath.frequencyOf(Pitch(NoteName.E, 2), 440.0)
        repeat(2) { audio.samples.emit(pitched(e2)) }
        val reading = (vm.uiState.value.display as TunerDisplay.Reading).reading
        assertEquals(1, reading.targetStringIndex)
        assertEquals(-500.0, reading.centsFromTarget, 1e-6)
    }
}
