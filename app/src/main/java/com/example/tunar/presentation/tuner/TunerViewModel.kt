package com.example.tunar.presentation.tuner

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.ProfileStorageException
import com.example.tunar.domain.model.ProfileName
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.model.TuningSystem
import com.example.tunar.domain.repository.DetectionConfigRepository
import com.example.tunar.domain.repository.ReferenceTonePlayer
import com.example.tunar.domain.repository.TuningProfileRepository
import com.example.tunar.domain.signal.TunedStringsTracker
import com.example.tunar.domain.usecase.AnalyzePitchUseCase
import com.example.tunar.domain.usecase.EditProProfileUseCase
import com.example.tunar.domain.usecase.ObservePitchUseCase
import com.example.tunar.domain.usecase.SaveProfileUseCase
import com.example.tunar.presentation.common.MicPermission
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel de la pantalla del Modo Pro.
 *
 * Flujo de datos: micrófono → [ObservePitchUseCase] → [AnalyzePitchUseCase] (con el perfil de
 * trabajo) → [TunerUiState] → Compose. El micrófono solo está abierto mientras la UI recolecta
 * el estado (`WhileSubscribed`): al salir de la pantalla o pasar a segundo plano se libera.
 *
 * Las cuerdas que quedan afinadas se marcan ([TunedStringsTracker]) hasta que el usuario sale
 * de la pantalla ([onScreenLeft]).
 *
 * Tocar una cuerda la fija y hace sonar su tono de referencia ([ReferenceTonePlayer]); tocarla
 * otra vez repite el tono. [onAutoSelected] vuelve a la detección automática. Mientras suena el
 * tono, y un momento después, las lecturas se ignoran: el micrófono escucha el propio tono.
 *
 * Si no se puede acceder a los perfiles ([ProfileStorageException]), la pantalla muestra el error
 * con «Reintentar» y el micrófono queda cerrado; un cambio que no se pudo guardar se avisa.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TunerViewModel @Inject constructor(
    observePitch: ObservePitchUseCase,
    private val analyzePitch: AnalyzePitchUseCase,
    private val editProProfile: EditProProfileUseCase,
    private val saveProfile: SaveProfileUseCase,
    private val profileRepository: TuningProfileRepository,
    detectionConfigRepository: DetectionConfigRepository,
    private val tonePlayer: ReferenceTonePlayer,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    /** Tono de referencia. */
    private sealed interface Tone {
        data object Idle : Tone

        /** Suena el tono de la cuerda [stringIndex]. */
        data class Playing(val stringIndex: Int) : Tone

        /** El tono terminó o se cortó, pero la ventana del micrófono todavía puede contenerlo. */
        data object Settling : Tone
    }

    /** Perfiles que muestra la pantalla, o el aviso de que no se pudieron leer. */
    private sealed interface Profiles {
        data class Loaded(val active: TuningProfile, val saved: List<TuningProfile>) : Profiles
        data object Unavailable : Profiles
    }

    private data class LocalState(
        val locked: Int? = null,
        val tone: Tone = Tone.Idle,
        val editing: Boolean = false,
        val picker: Int? = null,
        val message: TunerMessage? = null,
        val saveDialog: SaveDialogState? = null,
    )

    private val mic = MicSession(observePitch, detectionConfigRepository.config)
    /**
     * Si Android cierra el proceso con la app en segundo plano, al volver se recuperan del
     * [SavedStateHandle] la cuerda fijada, el modo edición, la cuerda en edición y el nombre que
     * se estaba escribiendo al guardar. El perfil no hace falta: está en Room. El tono, los
     * avisos y los errores de los diálogos no se guardan.
     */
    private val local = MutableStateFlow(
        LocalState(
            locked = savedState[KEY_LOCKED],
            editing = savedState[KEY_EDITING] ?: false,
            picker = savedState[KEY_PICKER],
            saveDialog = savedState.get<String>(KEY_SAVE_NAME)?.let { SaveDialogState(name = it) },
        ),
    )

    init {
        viewModelScope.launch {
            local.collect { s ->
                savedState[KEY_LOCKED] = s.locked
                savedState[KEY_EDITING] = s.editing
                savedState[KEY_PICKER] = s.picker
                savedState[KEY_SAVE_NAME] = s.saveDialog?.name
            }
        }
    }

    /** Cada «Reintentar» después de un error del almacenamiento vuelve a leer los perfiles. */
    private val storageRetry = MutableStateFlow(0)

    private val profiles: Flow<Profiles> = storageRetry
        .flatMapLatest {
            combine(
                // RF03: el perfil de trabajo se conserva al cambiar de pantalla y al reabrir la app.
                profileRepository.observeActiveProProfile(),
                profileRepository.observeSavedProfiles(),
            ) { active, saved -> Profiles.Loaded(active, saved) as Profiles }
                .catch { if (it is ProfileStorageException) emit(Profiles.Unavailable) else throw it }
        }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)

    /**
     * El micrófono se abre solo con los perfiles disponibles. Depende de si lo están, no de cuál
     * es el perfil: editar no reinicia la captura.
     */
    private val audio: Flow<MicState> = profiles
        .map { it is Profiles.Loaded }
        .distinctUntilChanged()
        .flatMapLatest { available -> if (available) mic.state else flowOf(MicState.Starting) }

    /** Cuenta las salidas de la pantalla: cada cambio borra las cuerdas marcadas como afinadas. */
    private val screenVisit = MutableStateFlow(0)
    private val tunedStrings = TunedStringsTracker()
    private var trackedVisit = 0
    private var toneJob: Job? = null

    val uiState: StateFlow<TunerUiState> =
        combine(audio, profiles, local, screenVisit) { audio, profiles, local, visit ->
            if (profiles !is Profiles.Loaded) {
                tunedStrings.interrupt()
                return@combine TunerUiState(TunerContent.StorageUnavailable, local.message)
            }
            val profile = profiles.active
            val saved = profiles.saved
            val locked = local.locked?.takeIf { it in profile.strings.indices }
            val presets = profileRepository.builtInPresets
            val reading = (audio as? MicState.Estimate)?.let { analyzePitch(it.estimate, profile, locked) }
            // El rastreador se actualiza solo acá, en el orden en que llegan los cambios.
            if (visit != trackedVisit) {
                tunedStrings.reset()
                trackedVisit = visit
            }
            if (audio is MicState.Estimate && reading != null && local.tone == Tone.Idle) {
                tunedStrings.onReading(reading, audio.estimate.sample.capturedAtNanos)
            } else {
                tunedStrings.interrupt()
            }
            val content = TunerContent.Ready(
                profile = profile,
                presets = presets,
                savedProfiles = saved,
                // Si varios coinciden, se prefiere el que tiene el nombre del perfil cargado.
                matchingPreset = (saved + presets).sortedByDescending { it.name == profile.name }
                    .firstOrNull { it.hasSameTuningAs(profile) },
                display = toneDisplay(audio, local.tone, profile) ?: audio.toDisplay(reading),
                lockedStringIndex = locked,
                tunedStringIndices = tunedStrings.tunedIndices(profile.strings.indices.map { profile.targetFrequencyHz(it) }),
                isEditing = local.editing,
                pickerStringIndex = local.picker,
                saveDialog = local.saveDialog,
            )
            TunerUiState(content, local.message)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TunerUiState(),
        )

    /**
     * Con el micrófono andando, el tono de referencia reemplaza a las lecturas. Los avisos de
     * permiso, carga y error tienen prioridad y se siguen mostrando.
     */
    private fun toneDisplay(audio: MicState, tone: Tone, profile: TuningProfile): TunerDisplay? {
        if (audio !is MicState.Estimate) return null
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

    // --- Permiso -------------------------------------------------------------------------

    fun onPermissionChecked(granted: Boolean) = mic.onPermissionChecked(granted)

    fun onPermissionResult(result: MicPermission) = mic.onPermissionResult(result)

    fun onRetry() = mic.onRetry()

    /** Vuelve a intentar leer los perfiles después de un error del almacenamiento. */
    fun onStorageRetry() = storageRetry.update { it + 1 }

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
     * Fuera de edición, fija la cuerda y hace sonar su tono de referencia (si ya estaba fijada,
     * lo repite desde el principio). En edición abre el selector de nota.
     */
    fun onStringTapped(index: Int) {
        if (local.value.editing) {
            local.update { it.copy(picker = index) }
            return
        }
        local.update { it.copy(locked = index) }
        val profile = readyContent()?.profile ?: return
        if (index in profile.strings.indices) playTone(index, profile.targetFrequencyHz(index))
    }

    /** Vuelve a la detección automática de la cuerda y corta el tono, si suena. */
    fun onAutoSelected() {
        local.update { it.copy(locked = null) }
        stopTone()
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

    // --- Edición ---------------------------------------------------------------------------

    fun onToggleEditing() {
        local.update { it.copy(editing = !it.editing, picker = null) }
    }

    fun onPresetSelected(preset: TuningProfile) {
        local.update { it.copy(locked = null) }
        stopTone()
        launchStorage { editProProfile.load(preset) }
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
        val current = readyContent()?.profile?.name ?: return
        val suggested = current.takeUnless { name -> profileRepository.builtInPresets.any { it.name == name } }.orEmpty()
        local.update { it.copy(saveDialog = SaveDialogState(name = suggested)) }
    }

    fun onSaveNameChanged(name: String) =
        local.update { s -> s.copy(saveDialog = s.saveDialog?.copy(name = name, error = null, replacing = null)) }

    fun onSaveDismissed() = local.update { it.copy(saveDialog = null) }

    /** Valida y guarda; si el nombre ya existe, el diálogo pide confirmar el reemplazo. */
    fun onSaveConfirmed() {
        val dialog = local.value.saveDialog ?: return
        launchStorage {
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

    /** Contenido actual, o null mientras se cargan los perfiles o si no se pudieron leer. */
    private fun readyContent(): TunerContent.Ready? = uiState.value.content as? TunerContent.Ready

    private fun updateDialog(change: (SaveDialogState) -> SaveDialogState) =
        local.update { s -> s.copy(saveDialog = s.saveDialog?.let(change)) }

    private fun launchEdit(onFailure: TunerMessage, action: suspend () -> Result<TuningProfile>) =
        launchStorage { action().onFailure { local.update { it.copy(message = onFailure) } } }

    /** Lanza una operación que escribe perfiles; si el almacenamiento falla, lo avisa. */
    private fun launchStorage(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (e: ProfileStorageException) {
                local.update { it.copy(message = TunerMessage.StorageError) }
            }
        }
    }

    private companion object {
        const val KEY_LOCKED = "locked_string"
        const val KEY_EDITING = "editing"
        const val KEY_PICKER = "picker_string"
        const val KEY_SAVE_NAME = "save_name"

        /** Margen para no cerrar y reabrir el micrófono en una rotación de pantalla. */
        const val STOP_TIMEOUT_MILLIS = 1_000L

        /**
         * Tiempo sin lecturas después del tono: cuando deja de sonar, la ventana de análisis
         * (93 ms) y la mediana del filtro todavía lo contienen.
         */
        const val TONE_SETTLE_MILLIS = 250L
    }
}
