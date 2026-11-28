package com.example.tunar.domain.usecase

import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.PitchEstimate
import com.example.tunar.domain.model.TunerReading
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.model.TuningStatus
import com.example.tunar.domain.music.TuningMath
import kotlin.math.abs

/**
 * Regla central del afinador: dada una frecuencia y un perfil, decide qué cuerda se está
 * afinando, cuánto se desvía y si está afinada.
 *
 * - Si el usuario fijó una cuerda ([lockedStringIndex]), se compara siempre contra esa.
 * - Si no, se elige la cuerda cuya nota objetivo está más cerca (en céntimos).
 */
class AnalyzePitchUseCase(
    private val inTuneToleranceCents: Double = IN_TUNE_TOLERANCE_CENTS,
) {
    operator fun invoke(
        estimate: PitchEstimate,
        profile: TuningProfile,
        lockedStringIndex: Int? = null,
    ): TunerReading = when (estimate) {
        is PitchEstimate.Silence -> TunerReading.Silence
        is PitchEstimate.Unclear -> TunerReading.WeakSignal
        is PitchEstimate.Pitched -> analyze(estimate.frequencyHz, profile, lockedStringIndex)
    }

    fun analyze(frequencyHz: Double, profile: TuningProfile, lockedStringIndex: Int?): TunerReading {
        if (!isInSupportedRange(frequencyHz, profile)) return TunerReading.OutOfRange(frequencyHz)

        val targets = profile.strings.indices.map { profile.targetFrequencyHz(it) }
        val index = lockedStringIndex?.takeIf { it in targets.indices }
            ?: targets.indices.minBy { abs(TuningMath.centsBetween(frequencyHz, targets[it])) }

        val cents = TuningMath.centsBetween(frequencyHz, targets[index])
        val status = when {
            abs(cents) <= inTuneToleranceCents -> TuningStatus.IN_TUNE
            cents < 0 -> TuningStatus.FLAT
            else -> TuningStatus.SHARP
        }
        val targetPitch = profile.strings[index].pitch
        return TunerReading.Detected(
            frequencyHz = frequencyHz,
            // Con un objetivo corrido (p. ej. +60 ¢) la nota temperada más cercana sería la vecina:
            // cerca del objetivo se muestra la nota de la cuerda.
            detectedPitch = if (abs(cents) < HALF_SEMITONE_CENTS) targetPitch
            else TuningMath.nearestPitch(frequencyHz, profile.referenceA4Hz),
            targetStringIndex = index,
            targetPitch = targetPitch,
            targetFrequencyHz = targets[index],
            targetOffsetCents = profile.totalOffsetCents(index),
            centsFromTarget = cents,
            status = status,
        )
    }

    /**
     * Rango soportado: de B0 a E5, con medio semitono de margen hacia afuera, ampliado si
     * algún objetivo del perfil quedó corrido más allá de esos extremos.
     */
    private fun isInSupportedRange(frequencyHz: Double, profile: TuningProfile): Boolean {
        val targets = profile.strings.indices.map { profile.targetFrequencyHz(it) }
        val lowest = minOf(TuningMath.frequencyOf(Pitch.LOWEST_SUPPORTED, profile.referenceA4Hz), targets.min())
        val highest = maxOf(TuningMath.frequencyOf(Pitch.HIGHEST_SUPPORTED, profile.referenceA4Hz), targets.max())
        val low = TuningMath.applyCents(lowest, -RANGE_MARGIN_CENTS)
        val high = TuningMath.applyCents(highest, RANGE_MARGIN_CENTS)
        return frequencyHz in low..high
    }

    companion object {
        /** Tolerancia para considerar una cuerda afinada (a ratificar con la calibración). */
        const val IN_TUNE_TOLERANCE_CENTS = 5.0
        private const val RANGE_MARGIN_CENTS = 50.0
        private const val HALF_SEMITONE_CENTS = 50.0
    }
}
