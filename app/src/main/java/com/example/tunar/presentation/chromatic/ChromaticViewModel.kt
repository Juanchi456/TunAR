package com.example.tunar.presentation.chromatic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.repository.ChromaticReferenceRepository
import com.example.tunar.domain.repository.DetectionConfigRepository
import com.example.tunar.domain.usecase.AnalyzeNoteUseCase
import com.example.tunar.domain.usecase.ObservePitchUseCase
import com.example.tunar.presentation.common.MicPermission
import com.example.tunar.presentation.tuner.MicSession
import com.example.tunar.presentation.tuner.MicState
import com.example.tunar.presentation.tuner.TunerDisplay
import com.example.tunar.presentation.tuner.toDisplay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Estado del afinador cromático. */
data class ChromaticUiState(
    val referenceA4Hz: Double = TuningProfile.DEFAULT_REFERENCE_HZ,
    val display: TunerDisplay = TunerDisplay.NeedsPermission,
) {
    val canDecreaseReference: Boolean get() = TuningProfile.isValidReference(referenceA4Hz - REFERENCE_STEP_HZ)
    val canIncreaseReference: Boolean get() = TuningProfile.isValidReference(referenceA4Hz + REFERENCE_STEP_HZ)

    companion object {
        const val REFERENCE_STEP_HZ = 1.0
    }
}

/**
 * ViewModel del afinador cromático: muestra la nota temperada más cercana a lo que suena,
 * sin cuerdas ni perfiles.
 *
 * Flujo de datos: micrófono → [ObservePitchUseCase] → [AnalyzeNoteUseCase] (con la referencia
 * guardada) → [ChromaticUiState] → Compose. El micrófono solo está abierto mientras la UI
 * recolecta el estado.
 */
@HiltViewModel
class ChromaticViewModel @Inject constructor(
    observePitch: ObservePitchUseCase,
    private val analyzeNote: AnalyzeNoteUseCase,
    private val referenceRepository: ChromaticReferenceRepository,
    detectionConfigRepository: DetectionConfigRepository,
) : ViewModel() {

    private val mic = MicSession(observePitch, detectionConfigRepository.config)

    val uiState: StateFlow<ChromaticUiState> =
        combine(mic.state, referenceRepository.referenceA4Hz) { audio, reference ->
            val reading = (audio as? MicState.Estimate)?.let { analyzeNote(it.estimate, reference) }
            ChromaticUiState(referenceA4Hz = reference, display = audio.toDisplay(reading))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ChromaticUiState(),
        )

    fun onPermissionChecked(granted: Boolean) = mic.onPermissionChecked(granted)

    fun onPermissionResult(result: MicPermission) = mic.onPermissionResult(result)

    fun onRetry() = mic.onRetry()

    /** Cambia la referencia del La4; fuera de 400–480 Hz no hace nada. */
    fun onReferenceChanged(referenceHz: Double) {
        val rounded = TuningProfile.roundReference(referenceHz)
        if (!TuningProfile.isValidReference(rounded)) return
        viewModelScope.launch { referenceRepository.setReferenceA4Hz(rounded) }
    }

    private companion object {
        /** Margen para no cerrar y reabrir el micrófono en una rotación de pantalla. */
        const val STOP_TIMEOUT_MILLIS = 1_000L
    }
}
