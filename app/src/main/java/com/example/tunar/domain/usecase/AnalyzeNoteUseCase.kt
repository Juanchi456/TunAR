package com.example.tunar.domain.usecase

import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.PitchEstimate
import com.example.tunar.domain.model.TunerReading
import com.example.tunar.domain.model.TuningStatus
import com.example.tunar.domain.music.TuningMath

/**
 * Regla del afinador cromático: dada una frecuencia, la nota temperada más cercana (con la
 * referencia elegida para el La4) y cuánto se desvía de ella. No depende de cuerdas ni perfiles.
 */
class AnalyzeNoteUseCase(
    private val inTuneToleranceCents: Double = AnalyzePitchUseCase.IN_TUNE_TOLERANCE_CENTS,
) {
    operator fun invoke(estimate: PitchEstimate, referenceA4Hz: Double): TunerReading = when (estimate) {
        is PitchEstimate.Silence -> TunerReading.Silence
        is PitchEstimate.Unclear -> TunerReading.WeakSignal
        is PitchEstimate.Pitched -> analyze(estimate.frequencyHz, referenceA4Hz)
    }

    fun analyze(frequencyHz: Double, referenceA4Hz: Double): TunerReading {
        // Mismo rango que el Modo Pro: de B0 a E5, con medio semitono de margen hacia afuera.
        val margin = AnalyzePitchUseCase.RANGE_MARGIN_CENTS
        val low = TuningMath.applyCents(TuningMath.frequencyOf(Pitch.LOWEST_SUPPORTED, referenceA4Hz), -margin)
        val high = TuningMath.applyCents(TuningMath.frequencyOf(Pitch.HIGHEST_SUPPORTED, referenceA4Hz), margin)
        if (frequencyHz !in low..high) return TunerReading.OutOfRange(frequencyHz)

        val pitch = TuningMath.nearestPitch(frequencyHz, referenceA4Hz)
        val pitchHz = TuningMath.frequencyOf(pitch, referenceA4Hz)
        val cents = TuningMath.centsBetween(frequencyHz, pitchHz)
        return TunerReading.NearestNote(
            frequencyHz = frequencyHz,
            pitch = pitch,
            pitchFrequencyHz = pitchHz,
            centsFromPitch = cents,
            status = TuningStatus.of(cents, inTuneToleranceCents),
        )
    }
}
