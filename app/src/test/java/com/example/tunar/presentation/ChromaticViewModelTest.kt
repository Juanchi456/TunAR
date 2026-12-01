package com.example.tunar.presentation

import com.example.tunar.data.repository.InMemoryChromaticReferenceRepository
import com.example.tunar.data.repository.InMemoryDetectionConfigRepository
import com.example.tunar.domain.model.AudioCaptureException
import com.example.tunar.domain.model.DetectionConfig
import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.PitchSample
import com.example.tunar.domain.model.SampleRateMeasurement
import com.example.tunar.domain.model.TuningStatus
import com.example.tunar.domain.music.TuningMath
import com.example.tunar.domain.repository.AudioRepository
import com.example.tunar.domain.usecase.AnalyzeNoteUseCase
import com.example.tunar.domain.usecase.ObservePitchUseCase
import com.example.tunar.presentation.chromatic.ChromaticViewModel
import com.example.tunar.presentation.common.MicPermission
import com.example.tunar.presentation.tuner.MicError
import com.example.tunar.presentation.tuner.TunerDisplay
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChromaticViewModelTest {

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
    private lateinit var reference: InMemoryChromaticReferenceRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        audio = FakeAudio()
        reference = InMemoryChromaticReferenceRepository()
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = ChromaticViewModel(
        observePitch = ObservePitchUseCase(audio),
        analyzeNote = AnalyzeNoteUseCase(),
        referenceRepository = reference,
        detectionConfigRepository = InMemoryDetectionConfigRepository(),
    )

    private fun pitched(hz: Double) = PitchSample(hz, 0.95, -20.0, 0L, 0L)

    @Test
    fun `muestra la nota mas cercana a lo que suena`() = runTest(dispatcher) {
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        assertEquals(TunerDisplay.NeedsPermission, vm.uiState.value.display)

        vm.onPermissionResult(MicPermission.GRANTED)
        assertEquals(TunerDisplay.Starting, vm.uiState.value.display)

        // Un C#3 temperado 20 ¢ agudo: no hay cuerdas, se compara con la nota más cercana.
        val cSharp3 = TuningMath.frequencyOf(Pitch(NoteName.C_SHARP, 3), 440.0)
        repeat(2) { audio.samples.emit(pitched(TuningMath.applyCents(cSharp3, 20.0))) }
        val reading = (vm.uiState.value.display as TunerDisplay.Note).reading
        assertEquals(Pitch(NoteName.C_SHARP, 3), reading.pitch)
        assertEquals(20.0, reading.centsFromPitch, 1e-6)
        assertEquals(TuningStatus.SHARP, reading.status)
    }

    @Test
    fun `la referencia se ajusta dentro de 400 a 480 Hz y cambia la lectura`() = runTest(dispatcher) {
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        vm.onPermissionResult(MicPermission.GRANTED)

        vm.onReferenceChanged(432.0)
        assertEquals(432.0, vm.uiState.value.referenceA4Hz, 0.0)
        assertEquals(432.0, reference.referenceA4Hz.value, 0.0)
        repeat(2) { audio.samples.emit(pitched(432.0)) }
        val reading = (vm.uiState.value.display as TunerDisplay.Note).reading
        assertEquals(Pitch(NoteName.A, 4), reading.pitch)
        assertEquals(TuningStatus.IN_TUNE, reading.status)

        vm.onReferenceChanged(400.0)
        assertFalse(vm.uiState.value.canDecreaseReference)
        assertTrue(vm.uiState.value.canIncreaseReference)
        vm.onReferenceChanged(399.0)
        assertEquals(400.0, vm.uiState.value.referenceA4Hz, 0.0)

        vm.onReferenceChanged(480.0)
        assertFalse(vm.uiState.value.canIncreaseReference)
        vm.onReferenceChanged(481.0)
        assertEquals(480.0, vm.uiState.value.referenceA4Hz, 0.0)
    }

    @Test
    fun `rechazo permanente, error de microfono y reintento`() = runTest(dispatcher) {
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        vm.onPermissionResult(MicPermission.PERMANENTLY_DENIED)
        assertEquals(TunerDisplay.PermissionBlocked, vm.uiState.value.display)

        audio.failWith = AudioCaptureException.Unavailable("ocupado")
        vm.onPermissionChecked(granted = true)
        assertEquals(TunerDisplay.Error(MicError.UNAVAILABLE), vm.uiState.value.display)

        audio.failWith = null
        vm.onRetry()
        assertEquals(TunerDisplay.Starting, vm.uiState.value.display)
    }
}
