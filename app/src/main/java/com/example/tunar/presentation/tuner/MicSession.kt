package com.example.tunar.presentation.tuner

import com.example.tunar.domain.model.AudioCaptureException
import com.example.tunar.domain.model.DetectionConfig
import com.example.tunar.domain.model.PitchEstimate
import com.example.tunar.domain.model.TunerReading
import com.example.tunar.domain.usecase.ObservePitchUseCase
import com.example.tunar.presentation.common.MicPermission
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update

/** Lo que llega del micrófono, antes de interpretarlo. */
sealed interface MicState {
    data object NeedsPermission : MicState
    data object Blocked : MicState
    data object Starting : MicState
    data class Estimate(val estimate: PitchEstimate) : MicState
    data class Failed(val error: Throwable) : MicState
}

/**
 * Permiso de micrófono, reintentos y flujo de estimaciones, compartidos por el afinador
 * cromático y el Modo Pro. El micrófono se abre solo con el permiso concedido y mientras
 * alguien recolecta [state].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MicSession(
    observePitch: ObservePitchUseCase,
    config: Flow<DetectionConfig>,
) {
    private val permission = MutableStateFlow(MicPermission.UNKNOWN)
    private val retry = MutableStateFlow(0)

    val state: Flow<MicState> =
        combine(permission, retry, config) { p, _, c -> p to c }
            .flatMapLatest { (p, c) ->
                when (p) {
                    MicPermission.GRANTED -> observePitch(c)
                        .map<PitchEstimate, MicState> { MicState.Estimate(it) }
                        .onStart { emit(MicState.Starting) }
                        .catch { emit(MicState.Failed(it)) }
                    MicPermission.PERMANENTLY_DENIED -> flowOf(MicState.Blocked)
                    else -> flowOf(MicState.NeedsPermission)
                }
            }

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
}

/** Qué muestra el panel: los avisos del micrófono o la lectura ya interpretada. */
fun MicState.toDisplay(reading: TunerReading?): TunerDisplay = when (this) {
    MicState.NeedsPermission -> TunerDisplay.NeedsPermission
    MicState.Blocked -> TunerDisplay.PermissionBlocked
    MicState.Starting -> TunerDisplay.Starting
    is MicState.Failed -> when (error) {
        is AudioCaptureException.PermissionMissing -> TunerDisplay.NeedsPermission
        is AudioCaptureException.Busy -> TunerDisplay.Error(MicError.BUSY)
        is AudioCaptureException.Unavailable -> TunerDisplay.Error(MicError.UNAVAILABLE)
        is AudioCaptureException.ReadFailed -> TunerDisplay.Error(MicError.READ_FAILED)
        else -> TunerDisplay.Error(MicError.UNKNOWN)
    }
    is MicState.Estimate -> when (reading) {
        null, TunerReading.Silence -> TunerDisplay.Listening
        TunerReading.WeakSignal -> TunerDisplay.WeakSignal
        is TunerReading.OutOfRange -> TunerDisplay.OutOfRange(reading.frequencyHz)
        is TunerReading.Detected -> TunerDisplay.Reading(reading)
        is TunerReading.NearestNote -> TunerDisplay.Note(reading)
    }
}
