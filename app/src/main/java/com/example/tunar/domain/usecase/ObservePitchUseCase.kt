package com.example.tunar.domain.usecase

import com.example.tunar.domain.model.DetectionConfig
import com.example.tunar.domain.model.PitchEstimate
import com.example.tunar.domain.model.PitchFrame
import com.example.tunar.domain.repository.AudioRepository
import com.example.tunar.domain.signal.PitchSignalFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull

/**
 * Flujo de estimaciones estables a partir del micrófono.
 *
 * Aplica los umbrales de la calibración (silencio y probabilidad mínima) y el
 * [PitchSignalFilter]. Cada recolección abre su propio micrófono y su propio filtro.
 */
class ObservePitchUseCase(
    private val audioRepository: AudioRepository,
    private val filterFactory: () -> PitchSignalFilter = { PitchSignalFilter() },
) {
    /** Solo lo que el afinador muestra: las estimaciones ya filtradas. */
    operator fun invoke(config: DetectionConfig): Flow<PitchEstimate> =
        frames(config).mapNotNull { it.estimate }

    /**
     * Cada ventana analizada, clasificada, junto con la estimación que produjo (si produjo una).
     * Lo usa la calibración para contar también las ventanas que el filtro oculta.
     */
    fun frames(config: DetectionConfig): Flow<PitchFrame> = flow {
        val filter = filterFactory()
        audioRepository.pitchSamples(config).collect { sample ->
            val isSilent = sample.levelDb < config.silenceThresholdDb
            val isPitched = !isSilent && sample.frequencyHz != null && sample.probability >= config.minProbability
            emit(PitchFrame(sample, isSilent, isPitched, filter.process(sample, isSilent, isPitched)))
        }
    }
}
