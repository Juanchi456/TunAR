package com.example.tunar.presentation.tuner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tunar.domain.model.AudioCaptureException
import com.example.tunar.domain.model.BuiltInPresets
import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.ProfileName
import com.example.tunar.domain.model.PitchEstimate
import com.example.tunar.domain.model.TunerReading
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.model.TuningSystem
import com.example.tunar.domain.repository.DetectionConfigRepository
import com.example.tunar.domain.repository.TuningProfileRepository
import com.example.tunar.domain.signal.TunedStringsTracker
import com.example.tunar.domain.usecase.AnalyzePitchUseCase
import com.example.tunar.domain.usecase.EditProProfileUseCase
import com.example.tunar.domain.usecase.ObservePitchUseCase
import com.example.tunar.domain.usecase.SaveProfileUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import com.example.tunar.presentation.common.MicPermission
import com.example.tunar.domain.repository.ReferenceTonePlayer
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel de la pantalla del afinador, para el Modo Básico y el Modo Pro.
 *
 * Flujo de datos: micrófono → [ObservePitchUseCase] → [AnalyzePitchUseCase] (con el perfil
 * activo) → [TunerUiState] → Compose. El micrófono solo está abierto mientras la UI recolecta
 * el estado (`WhileSubscribed`): al salir de la pantalla o pasar a segundo plano se libera.
 *
 * Las cuerdas que quedan afinadas se marcan ([TunedStringsTracker]) hasta que el usuario sale
 * de la pantalla ([onScreenLeft]).
 *
 * Al fijar una cuerda suena su tono de referencia ([ReferenceTonePlayer]). Mientras suena, y un
 * momento después, las lecturas se ignoran: el micrófono escucha el propio tono.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = TunerViewModel.Factory::class)
class TunerViewModel @AssistedInject constructor(
    @Assisted private val mode: TunerMode,
    private val observePitch: ObservePitchUseCase,
    private val analyzePitch: AnalyzePitchUseCase,
    private val editProProfile: EditProProfileUseCase,
    private val saveProfile: SaveProfileUseCase,
    private val profileRepository: TuningProfileRepository,
    detectionConfigRepository: DetectionConfigRepository,
    private val tonePlayer: ReferenceTonePlayer,
) : ViewModel() {

    /** El modo (Básico o Pro) lo decide la ruta de navegación al crear el ViewModel. */
    @AssistedFactory
    interface Factory {
        fun create(mode: TunerMode): TunerViewModel
    }

    /** Lo que llega del micrófono, antes de compararlo con el perfil. */
    private sealed interface AudioState {
        data object NeedsPermission : AudioState
        data object Blocked : AudioState
        data object Starting : AudioState
        data class Estimate(val estimate: PitchEstimate) : AudioState
        data class Failed(val error: Throwable) : AudioState
    }

    /** Tono de referencia. */
    private sealed interface Tone {
        data object Idle : Tone

        /** Suena el tono de la cuerda [stringIndex]. */
        data class Playing(val stringIndex: Int) : Tone

        /** El tono terminó o se cortó, pero la ventana del micrófono todavía puede contenerlo. */
        data object Settling : Tone
    }

    private data class LocalState(
        val locked: Int? = null,
        val tone: Tone = Tone.Idle,
        val editing: Boolean = false,
        val picker: Int? = null,
        val message: TunerMessage? = null,
        val saveDialog: SaveDialogState? = null,
    )

    private val permission = MutableStateFlow(MicPermission.UNKNOWN)
    private val retry = MutableStateFlow(0)
    private val local = MutableStateFlow(LocalState())

    /** Cuenta las salidas de la pantalla: cada cambio borra las cuerdas marcadas como afinadas. */
    private val screenVisit = MutableStateFlow(0)
    private val tunedStrings = TunedStringsTracker()
    private var trackedVisit = 0
    private var toneJob: Job? = null

    /** RF03: el Modo Básico usa siempre la afinación estándar; el Pro, el perfil de trabajo guardado. */
    private val profile: Flow<TuningProfile> = when (mode) {
        TunerMode.BASIC -> flowOf(BuiltInPresets.STANDARD)
        TunerMode.PRO -> profileRepository.observeActiveProProfile()
    }

    private val savedProfiles: Flow<List<TuningProfile>> = when (mode) {
        TunerMode.BASIC -> flowOf(emptyList())
        TunerMode.PRO -> profileRepository.observeSavedProfiles()
    }

    private val audio: Flow<AudioState> =
        combine(permission, retry, detectionConfigRepository.config) { p, _, config -> p to config }
            .flatMapLatest { (p, config) ->
                when (p) {
                    MicPermission.GRANTED -> observePitch(config)
                        .map<PitchEstimate, AudioState> { AudioState.Estimate(it) }
                        .onStart { emit(AudioState.Starting) }
                        .catch { emit(AudioState.Failed(it)) }
                    MicPermission.PERMANENTLY_DENIED -> flowOf(AudioState.Blocked)
                    else -> flowOf(AudioState.NeedsPermission)
                }
            }

    val uiState: StateFlow<TunerUiState> =
        combine(audio, profile, savedProfiles, local, screenVisit) { audio, profile, saved, local, visit ->
            val locked = local.locked?.takeIf { it in profile.strings.indices }
            val presets = profileRepository.builtInPresets
            val reading = (audio as? AudioState.Estimate)?.let { analyzePitch(it.estimate, profile, locked) }
            // El rastreador se actualiza solo acá, en el orden en que llegan los cambios.
            if (visit != trackedVisit) {
                tunedStrings.reset()
                trackedVisit = visit
            }
            if (audio is AudioState.Estimate && reading != null && local.tone == Tone.Idle) {
                tunedStrings.onReading(reading, audio.estimate.sample.capturedAtNanos)
            } else {
                tunedStrings.interrupt()
            }
            TunerUiState(
                mode = mode,
                profile = profile,
                presets = presets,
                savedProfiles = saved,
                // Si varios coinciden, se prefiere el que tiene el nombre del perfil cargado.
                matchingPreset = (saved + presets).sortedByDescending { it.name == profile.name }
                    .firstOrNull { it.hasSameTuningAs(profile) },
                display = toneDisplay(audio, local.tone, profile) ?: toDisplay(audio, reading),
                lockedStringIndex = locked,
                tunedStringIndices = tunedStrings.tunedIndices(profile.strings.indices.map { profile.targetFrequencyHz(it) }),
                isEditing = local.editing && mode == TunerMode.PRO,
                pickerStringIndex = local.picker,
                message = local.message,
                saveDialog = local.saveDialog,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TunerUiState(mode = mode),
        )

    /**
     * Con el micrófono andando, el tono de referencia reemplaza a las lecturas. Los avisos de
     * permiso, carga y error tienen prioridad y se siguen mostrando.
     */
    private fun toneDisplay(audio: AudioState, tone: Tone, profile: TuningProfile): TunerDisplay? {
        if (audio !is AudioState.Estimate) return null
        return when (tone) {
            Tone.Idle -> null
            Tone.Settling -> TunerDisplay.Listening
            is Tone.Playing -> profile.strings.getOrNull(tone.stringIndex)?.let { string ->
                TunerDisplay.PlayingReference(
                    stringIndex = tone.stringIndex,
                    pitch = string.pitch,
                    targetOffsetCents = profile.totalOffsetCents(tone.stringIndex),
                    frequencyHz = profile.targetFrequencyHz(tone.stringIndex),
                )
            } ?: TunerDisplay.Listening
        }
    }

    private fun toDisplay(audio: AudioState, reading: TunerReading?): TunerDisplay = when (audio) {
        AudioState.NeedsPermission -> TunerDisplay.NeedsPermission
        AudioState.Blocked -> TunerDisplay.PermissionBlocked
        AudioState.Starting -> TunerDisplay.Starting
        is AudioState.Failed ->
            if (audio.error is AudioCaptureException.PermissionMissing) TunerDisplay.NeedsPermission
            else TunerDisplay.Error(audio.error.message ?: audio.error.toString())
        is AudioState.Estimate -> when (reading) {
            null, TunerReading.Silence -> TunerDisplay.Listening
            TunerReading.WeakSignal -> TunerDisplay.WeakSignal
            is TunerReading.OutOfRange -> TunerDisplay.OutOfRange(reading.frequencyHz)
            is TunerReading.Detected -> TunerDisplay.Reading(reading)
        }
    }

    // --- Permiso -------------------------------------------------------------------------

    /** Chequeo al volver a la pantalla: detecta permisos concedidos desde Ajustes o revocados. */
    fun onPermissionChecked(granted: Boolean) {
        permission.update { current ->
            when {
                granted -> MicPermission.GRANTED
                current == MicPermission.GRANTED -> MicPermission.DENIED
                else -> current
            }
        }
    }

    fun onPermissionResult(result: MicPermission) {
        permission.value = result
    }

    fun onRetry() {
        retry.update { it + 1 }
    }

    // --- Cuerdas ---------------------------------------------------------------------------

    /**
     * El usuario salió de la pantalla (otra pantalla, otro modo, segundo plano): se borran las
     * cuerdas marcadas como afinadas. Una rotación no cuenta como salida.
     */
    fun onScreenLeft() {
        toneJob?.cancel()
        toneJob = null
        local.update { it.copy(tone = Tone.Idle) }
        screenVisit.update { it + 1 }
    }

    /**
     * Fuera de edición, fija la cuerda y hace sonar su tono de referencia; si ya estaba fijada,
     * la libera y corta el tono. En edición abre el selector de nota.
     */
    fun onStringTapped(index: Int) {
        val current = local.value
        when {
            current.editing && mode == TunerMode.PRO -> local.update { it.copy(picker = index) }
            current.locked == index -> {
                local.update { it.copy(locked = null) }
                stopTone()
            }
            else -> {
                local.update { it.copy(locked = index) }
                val profile = uiState.value.profile
                if (index in profile.strings.indices) playTone(index, profile.targetFrequencyHz(index))
            }
        }
    }

    private fun playTone(index: Int, frequencyHz: Double) = replaceTone(Tone.Playing(index)) {
        tonePlayer.play(frequencyHz)
        local.update { it.copy(tone = Tone.Settling) }
        delay(TONE_SETTLE_MILLIS)
    }

    /** Corta el tono, si suena, y deja pasar los restos que quedan en la ventana del micrófono. */
    private fun stopTone() {
        if (local.value.tone == Tone.Idle) return
        replaceTone(Tone.Settling) { delay(TONE_SETTLE_MILLIS) }
    }

    /** Cancela el tono anterior y arranca [block]. Al terminar, solo el último tono vuelve a Idle. */
    private fun replaceTone(initial: Tone, block: suspend () -> Unit) {
        toneJob?.cancel()
        local.update { it.copy(tone = initial) }
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                block()
            } finally {
                if (toneJob === currentCoroutineContext().job) {
                    toneJob = null
                    local.update { it.copy(tone = Tone.Idle) }
                }
            }
        }
        toneJob = job
        job.start()
    }

    fun onPickerDismissed() = local.update { it.copy(picker = null) }

    /** Confirmación del editor de cuerda: nota, octava y ajuste manual en céntimos. */
    fun onStringEdited(pitch: Pitch, centsOffset: Double) {
        val index = local.value.picker ?: return
        local.update { it.copy(picker = null) }
        launchEdit(TunerMessage.InvalidString) { editProProfile.changeString(index, pitch, centsOffset) }
    }

    // --- Modo Pro --------------------------------------------------------------------------

    fun onToggleEditing() {
        if (mode != TunerMode.PRO) return
        local.update { it.copy(editing = !it.editing, picker = null) }
    }

    fun onPresetSelected(preset: TuningProfile) {
        if (mode != TunerMode.PRO) return
        local.update { it.copy(locked = null) }
        stopTone()
        viewModelScope.launch { editProProfile.load(preset) }
    }

    fun onAddString() {
        local.update { it.copy(locked = null) }
        stopTone()
        launchEdit(TunerMessage.MaxStrings) { editProProfile.addString() }
    }

    fun onRemoveString() {
        local.update { it.copy(locked = null) }
        stopTone()
        launchEdit(TunerMessage.MinStrings) { editProProfile.removeString() }
    }

    fun onReferenceChanged(referenceHz: Double) =
        launchEdit(TunerMessage.InvalidReference) { editProProfile.setReference(referenceHz) }

    fun onTuningSystemSelected(system: TuningSystem) =
        launchEdit(TunerMessage.InvalidString) { editProProfile.setTuningSystem(system) }

    fun onTonicSelected(tonic: NoteName) =
        launchEdit(TunerMessage.InvalidString) { editProProfile.setTonic(tonic) }

    fun onMessageShown() = local.update { it.copy(message = null) }

    // --- Guardar el perfil (RF04) ----------------------------------------------------------

    /** Abre el diálogo con el nombre del perfil cargado, salvo que sea un preset incluido. */
    fun onSaveClicked() {
        if (mode != TunerMode.PRO) return
        val current = uiState.value.profile.name
        val suggested = current.takeUnless { name -> profileRepository.builtInPresets.any { it.name == name } }.orEmpty()
        local.update { it.copy(saveDialog = SaveDialogState(name = suggested)) }
    }

    fun onSaveNameChanged(name: String) =
        local.update { s -> s.copy(saveDialog = s.saveDialog?.copy(name = name, error = null, replacing = null)) }

    fun onSaveDismissed() = local.update { it.copy(saveDialog = null) }

    /** Valida y guarda; si el nombre ya existe, el diálogo pide confirmar el reemplazo. */
    fun onSaveConfirmed() {
        val dialog = local.value.saveDialog ?: return
        viewModelScope.launch {
            when (val result = saveProfile(dialog.name, replaceExisting = dialog.replacing != null)) {
                is SaveProfileUseCase.Result.Saved -> local.update {
                    it.copy(saveDialog = null, message = TunerMessage.Saved(result.profile.name, result.replaced))
                }
                is SaveProfileUseCase.Result.NeedsReplaceConfirmation ->
                    updateDialog { it.copy(replacing = result.existing.name) }
                SaveProfileUseCase.Result.ReservedName -> updateDialog { it.copy(error = SaveNameError.RESERVED) }
                is SaveProfileUseCase.Result.InvalidName -> updateDialog {
                    it.copy(
                        error = when (result.error) {
                            ProfileName.Error.EMPTY -> SaveNameError.EMPTY
                            ProfileName.Error.TOO_LONG -> SaveNameError.TOO_LONG
                        },
                    )
                }
            }
        }
    }

    private fun updateDialog(change: (SaveDialogState) -> SaveDialogState) =
        local.update { s -> s.copy(saveDialog = s.saveDialog?.let(change)) }

    private fun launchEdit(onFailure: TunerMessage, action: suspend () -> Result<TuningProfile>) {
        if (mode != TunerMode.PRO) return
        viewModelScope.launch {
            action().onFailure { local.update { it.copy(message = onFailure) } }
        }
    }

    private companion object {
        /** Margen para no cerrar y reabrir el micrófono en una rotación de pantalla. */
        const val STOP_TIMEOUT_MILLIS = 1_000L

        /**
         * Tiempo sin lecturas después del tono: cuando deja de sonar, la ventana de análisis
         * (93 ms) y la mediana del filtro todavía lo contienen.
         */
        const val TONE_SETTLE_MILLIS = 250L
    }
}
