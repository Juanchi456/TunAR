package com.example.tunar.domain.model

import kotlin.math.abs

enum class TuningStatus {
    IN_TUNE, FLAT, SHARP;

    companion object {
        /** Afinado dentro de ±[toleranceCents]; si no, grave o agudo según el signo del desvío. */
        fun of(cents: Double, toleranceCents: Double): TuningStatus = when {
            abs(cents) <= toleranceCents -> IN_TUNE
            cents < 0 -> FLAT
            else -> SHARP
        }
    }
}

/** Lo que el afinador tiene para mostrar en un instante dado. */
sealed interface TunerReading {

    /** No hay sonido suficiente: se invita al usuario a tocar una cuerda. */
    data object Silence : TunerReading

    /** Hay sonido pero no una altura confiable: no se muestra ningún valor para no confundir. */
    data object WeakSignal : TunerReading

    /** Altura detectada fuera del rango soportado por la app. */
    data class OutOfRange(val frequencyHz: Double) : TunerReading

    /**
     * Altura detectada y comparada con la cuerda objetivo (Modo Pro).
     *
     * @param detectedPitch nota que suena: la de la cuerda si está a menos de medio semitono
     * de su objetivo; si no, la nota temperada más cercana.
     * @param targetOffsetCents desvío del objetivo respecto del temperamento igual
     * (sistema de afinación + ajuste manual). 0 en una afinación temperada sin ajustes.
     * @param centsFromTarget desvío respecto del objetivo de la cuerda: es lo que se afina.
     */
    data class Detected(
        val frequencyHz: Double,
        val detectedPitch: Pitch,
        val targetStringIndex: Int,
        val targetPitch: Pitch,
        val targetFrequencyHz: Double,
        val targetOffsetCents: Double = 0.0,
        val centsFromTarget: Double,
        val status: TuningStatus,
    ) : TunerReading

    /**
     * Altura detectada y comparada con la nota temperada más cercana (afinador cromático).
     *
     * @param pitchFrequencyHz frecuencia de [pitch] con la referencia usada.
     * @param centsFromPitch desvío respecto de [pitch].
     */
    data class NearestNote(
        val frequencyHz: Double,
        val pitch: Pitch,
        val pitchFrequencyHz: Double,
        val centsFromPitch: Double,
        val status: TuningStatus,
    ) : TunerReading
}
