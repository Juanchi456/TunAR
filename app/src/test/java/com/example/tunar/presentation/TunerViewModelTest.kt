package com.example.tunar.presentation

import androidx.lifecycle.SavedStateHandle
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
import com.example.tunar.presentation.tuner.TunerViewModel
import com.example.tunar.domain.repository.ReferenceTonePlayer
import com.example.tunar.domain.repository.TuningProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.advanceTimeBy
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
class TunerViewModelTest {

    /** Micrófono falso: emite lo que el test le manda. */
    private class FakeAudio : AudioRepository {
        val samples = MutableSharedFlow<PitchSample>()
        var failWith: Throwable? = null
        var opened = 0
        override fun pitchSamples(config: DetectionConfig): Flow<PitchSample> = flow {
            opened++
            failWith?.let { throw it }
            samples.collect { emit(it) }
        }
        override suspend fun measureSampleRate(nominalRate: Int, durationMillis: Long) =
            SampleRateMeasurement(nominalRate, nominalRate.toDouble(), durationMillis, "fake")
    }

    /** Reproductor falso: anota cada tono y suena hasta que el test lo termina con [finish]. */
    private class FakeTonePlayer : ReferenceTonePlayer {
        val played = mutableListOf<Double>()
        var cancelled = 0
        private var current: CompletableDeferred<Unit>? = null

        override suspend fun play(frequencyHz: Double) {
            played += frequencyHz
            val done = CompletableDeferred<Unit>().also { current = it }
            try {
                done.await()
            } catch (e: CancellationException) {
                cancelled++
                throw e
            }
        }

        fun finish() = current?.complete(Unit)
    }

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var tone: FakeTonePlayer
    private lateinit var audio: FakeAudio
    private lateinit var profiles: InMemoryTuningProfileRepository
    private var ids = 0

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        audio = FakeAudio()
        tone = FakeTonePlayer()
        profiles = InMemoryTuningProfileRepository()
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        repository: TuningProfileRepository = profiles,
        savedState: SavedStateHandle = SavedStateHandle(),
    ) = TunerViewModel(
        observePitch = ObservePitchUseCase(audio),
        analyzePitch = AnalyzePitchUseCase(),
        editProProfile = EditProProfileUseCase(repository),
        saveProfile = SaveProfileUseCase(repository) { "id-" + (++ids) },
        profileRepository = repository,
        detectionConfigRepository = InMemoryDetectionConfigRepository(),
        tonePlayer = tone,
        savedState = savedState,
    )

    private fun pitched(hz: Double) = PitchSample(hz, 0.95, -20.0, 0L, 0L)

    /** Una ventana con altura capturada a los [atMillis] ms. */
    private fun pitchedAt(hz: Double, atMillis: Long) = PitchSample(hz, 0.95, -20.0, atMillis * 1_000_000L, 0L)

    /** Lecturas cada 23 ms durante [millis] ms, a partir de [fromMillis]. */
    private suspend fun playFor(hz: Double, fromMillis: Long, millis: Long) {
        var t = fromMillis
        while (t <= fromMillis + millis) {
            audio.samples.emit(pitchedAt(hz, t))
            t += 23
        }
    }

    @Test
    fun `fijar una cuerda hace sonar su referencia y mientras suena no se leen ni marcan cuerdas`() = runTest(dispatcher) {
        val pro = viewModel()
        backgroundScope.launch { pro.uiState.collect {} }
        pro.onPermissionResult(MicPermission.GRANTED)
        val e2 = TuningMath.frequencyOf(Pitch(NoteName.E, 2), 440.0)

        pro.onStringTapped(0)
        assertEquals(listOf(e2), tone.played)
        assertEquals(0, pro.uiState.value.lockedStringIndex)
        // Todavía sin lecturas el micrófono está abriendo: ese aviso tiene prioridad.
        assertEquals(TunerDisplay.Starting, pro.uiState.value.display)

        // El micrófono escucha el propio tono: no se muestra como lectura ni marca la cuerda.
        playFor(e2, fromMillis = 0, millis = 1_000)
        val playing = pro.uiState.value.display as TunerDisplay.PlayingReference
        assertEquals(0, playing.stringIndex)
        assertEquals(e2, playing.frequencyHz, 1e-9)
        assertEquals(emptySet<Int>(), pro.uiState.value.tunedStringIndices)

        // Al terminar quedan unos instantes sin lecturas y después vuelve a afinar.
        tone.finish()
        playFor(e2, fromMillis = 1_023, millis = 100)
        assertEquals(TunerDisplay.Listening, pro.uiState.value.display)
        advanceTimeBy(300)
        playFor(e2, fromMillis = 1_200, millis = 100)
        assertTrue(pro.uiState.value.display is TunerDisplay.Reading)
    }

    @Test
    fun `tocar la cuerda fijada repite el tono y el boton automatico la libera`() = runTest(dispatcher) {
        val pro = viewModel()
        backgroundScope.launch { pro.uiState.collect {} }
        pro.onPermissionResult(MicPermission.GRANTED)
        playFor(110.0, fromMillis = 0, millis = 50)

        pro.onStringTapped(1)
        pro.onStringTapped(2) // otra cuerda: reemplaza el tono
        assertEquals(1, tone.cancelled)
        assertEquals(2, (pro.uiState.value.display as TunerDisplay.PlayingReference).stringIndex)

        // Tocar la cuerda fijada vuelve a hacer sonar su nota desde el principio y la deja fijada.
        pro.onStringTapped(2)
        assertEquals(2, tone.cancelled)
        assertEquals(3, tone.played.size)
        assertEquals(tone.played[1], tone.played[2], 0.0)
        assertEquals(2, pro.uiState.value.lockedStringIndex)
        assertEquals(2, (pro.uiState.value.display as TunerDisplay.PlayingReference).stringIndex)

        // Tocarla cuando el tono ya terminó también lo repite.
        tone.finish()
        advanceTimeBy(300)
        pro.onStringTapped(2)
        assertEquals(4, tone.played.size)
        assertEquals(2, pro.uiState.value.lockedStringIndex)

        // El botón de automático libera la cuerda y corta el tono.
        pro.onAutoSelected()
        assertEquals(3, tone.cancelled)
        assertEquals(null, pro.uiState.value.lockedStringIndex)
        assertEquals(TunerDisplay.Listening, pro.uiState.value.display)
        advanceTimeBy(300)

        // En edición tocar una cuerda abre el selector y no suena.
        pro.onToggleEditing()
        pro.onStringTapped(4)
        assertEquals(4, pro.uiState.value.pickerStringIndex)
        assertEquals(4, tone.played.size)

        // Salir de la pantalla corta el tono.
        pro.onToggleEditing()
        pro.onStringTapped(5)
        pro.onScreenLeft()
        assertEquals(4, tone.cancelled)
    }

    @Test
    fun `una cuerda afinada medio segundo queda marcada hasta salir de la pantalla`()= runTest(dispatcher) {
        val pro = viewModel()
        backgroundScope.launch { pro.uiState.collect {} }
        pro.onPermissionResult(MicPermission.GRANTED)
        val e2 = TuningMath.frequencyOf(Pitch(NoteName.E, 2), 440.0)
        val a2 = TuningMath.frequencyOf(Pitch(NoteName.A, 2), 440.0)

        playFor(e2, fromMillis = 0, millis = 300)
        assertEquals(emptySet<Int>(), pro.uiState.value.tunedStringIndices)
        playFor(e2, fromMillis = 322, millis = 300)
        assertEquals(setOf(0), pro.uiState.value.tunedStringIndices)

        // Desafinarla no la desmarca; afinar otra la suma.
        playFor(TuningMath.applyCents(e2, -30.0), fromMillis = 700, millis = 300)
        playFor(a2, fromMillis = 1_100, millis = 600)
        assertEquals(setOf(0, 1), pro.uiState.value.tunedStringIndices)

        // Fijar otra cuerda o abrir la edición no borra las marcas.
        pro.onStringTapped(3)
        pro.onToggleEditing()
        pro.onToggleEditing()
        assertEquals(setOf(0, 1), pro.uiState.value.tunedStringIndices)

        // Si cambia el objetivo de la sexta cuerda (Drop D), deja de mostrarse afinada.
        pro.onPresetSelected(BuiltInPresets.DROP_D)
        assertEquals(setOf(1), pro.uiState.value.tunedStringIndices)

        pro.onScreenLeft()
        assertEquals(emptySet<Int>(), pro.uiState.value.tunedStringIndices)
        pro.onPresetSelected(BuiltInPresets.STANDARD)
        assertEquals(emptySet<Int>(), pro.uiState.value.tunedStringIndices)
    }

    @Test
    fun `sin permiso no abre el microfono y al concederlo muestra la lectura`() = runTest(dispatcher) {
        val vm = viewModel()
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
        val vm = viewModel()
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
    fun `el Modo Pro edita el perfil y lo recupera al volver`() = runTest(dispatcher) {
        val pro = viewModel()
        backgroundScope.launch { pro.uiState.collect {} }

        pro.onToggleEditing()
        pro.onAddString()
        pro.onStringTapped(0)
        pro.onStringEdited(Pitch(NoteName.A, 1), centsOffset = -3.04)
        assertEquals(7, pro.uiState.value.profile.strings.size)
        assertEquals("A1", pro.uiState.value.profile.strings.first().pitch.label)
        assertEquals(-3.0, pro.uiState.value.profile.strings.first().centsOffset, 0.0)
        assertEquals(null, pro.uiState.value.matchingPreset)

        // RF03: un nuevo ViewModel Pro (volver al modo) recupera el último perfil.
        val proAgain = viewModel()
        backgroundScope.launch { proAgain.uiState.collect {} }
        assertEquals(7, proAgain.uiState.value.profile.strings.size)

        pro.onPresetSelected(BuiltInPresets.DROP_D)
        assertEquals(BuiltInPresets.DROP_D.id, pro.uiState.value.matchingPreset?.id)
    }

    @Test
    fun `sistema y tonica en modo Pro`() = runTest(dispatcher) {
        val pro = viewModel()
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
        val pro = viewModel()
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
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        vm.onPermissionResult(MicPermission.GRANTED)
        vm.onStringTapped(1) // A2
        // Se espera a que termine el tono de referencia: mientras suena no hay lecturas.
        tone.finish()
        advanceTimeBy(300)
        val e2 = TuningMath.frequencyOf(Pitch(NoteName.E, 2), 440.0)
        repeat(2) { audio.samples.emit(pitched(e2)) }
        val reading = (vm.uiState.value.display as TunerDisplay.Reading).reading
        assertEquals(1, reading.targetStringIndex)
        assertEquals(-500.0, reading.centsFromTarget, 1e-6)
    }

    @Test
    fun `la cuerda fijada, la edicion y el nombre a guardar se recuperan si Android cierra el proceso`() =
        runTest(dispatcher) {
            val savedState = SavedStateHandle()
            val before = viewModel(savedState = savedState)
            backgroundScope.launch { before.uiState.collect {} }
            before.onStringTapped(2)
            before.onToggleEditing()
            before.onStringTapped(4) // en edición abre el selector de la cuerda
            before.onSaveClicked()
            before.onSaveNameChanged("Mi afinación")

            // Un ViewModel nuevo con el mismo SavedStateHandle es lo que pasa al recrear el proceso.
            val after = viewModel(savedState = savedState)
            backgroundScope.launch { after.uiState.collect {} }
            val state = after.uiState.value
            assertEquals(2, state.lockedStringIndex)
            assertTrue(state.isEditing)
            assertEquals(4, state.pickerStringIndex)
            assertEquals("Mi afinación", state.saveDialog?.name)

            after.onAutoSelected()
            after.onToggleEditing()
            after.onSaveDismissed()
            val cleared = viewModel(savedState = savedState)
            backgroundScope.launch { cleared.uiState.collect {} }
            assertEquals(null, cleared.uiState.value.lockedStringIndex)
            assertFalse(cleared.uiState.value.isEditing)
            assertEquals(null, cleared.uiState.value.saveDialog)
        }

    @Test
    fun `si no se pueden leer los perfiles muestra el error sin abrir el microfono y reintentar lo resuelve`() =
        runTest(dispatcher) {
            val flaky = FlakyProfiles().apply { failReads = true }
            val pro = viewModel(flaky)
            backgroundScope.launch { pro.uiState.collect {} }
            pro.onPermissionResult(MicPermission.GRANTED)

            assertTrue(pro.uiState.value.storageUnavailable)
            assertEquals(0, audio.opened)

            flaky.failReads = false
            pro.onStorageRetry()

            assertFalse(pro.uiState.value.storageUnavailable)
            assertEquals(BuiltInPresets.STANDARD, pro.uiState.value.profile)
            assertEquals(1, audio.opened)
        }

    @Test
    fun `un cambio que no se puede guardar se avisa sin cerrar la app`() = runTest(dispatcher) {
        val flaky = FlakyProfiles()
        val pro = viewModel(flaky)
        backgroundScope.launch { pro.uiState.collect {} }
        flaky.failWrites = true

        pro.onAddString()
        assertEquals(TunerMessage.StorageError, pro.uiState.value.message)
        assertEquals(6, pro.uiState.value.profile.strings.size)

        pro.onMessageShown()
        pro.onPresetSelected(BuiltInPresets.ALL.last())
        assertEquals(TunerMessage.StorageError, pro.uiState.value.message)
    }

    @Test
    fun `editar el perfil no vuelve a abrir el microfono`() = runTest(dispatcher) {
        val pro = viewModel()
        backgroundScope.launch { pro.uiState.collect {} }
        pro.onPermissionResult(MicPermission.GRANTED)

        pro.onAddString()
        pro.onRemoveString()

        assertEquals(6, pro.uiState.value.profile.strings.size)
        assertEquals(1, audio.opened)
    }
}
