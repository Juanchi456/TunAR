package com.example.tunar.domain.model

enum class TuningStatus { IN_TUNE, FLAT, SHARP }

/** Lo que el afinador tiene para mostrar en un instante dado. */
sealed interface TunerReading {

    /** No hay sonido suficiente: se invita al usuario a tocar una cuerda. */
    data object Silence : TunerReading

    /** Hay sonido pero no una altura confiable: no se muestra ningún valor para no confundir. */
    data object WeakSignal : TunerReading

    /** Altura detectada fuera del rango soportado por la app. */
    data class OutOfRange(val frequencyHz: Double) : TunerReading

    /**
     * Altura detectada y comparada con la cuerda objetivo.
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
}
