package com.example.tunar.domain.music

import com.example.tunar.domain.model.Pitch
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Cálculos musicales puros: frecuencia de una nota, nota más cercana y desvío en céntimos.
 *
 * La frecuencia de referencia (A4) es un parámetro, de modo que el algoritmo de detección no
 * sabe nada de ella. Los sistemas de afinación ([com.example.tunar.domain.model.TuningSystem])
 * se expresan como un desvío en céntimos respecto del temperamento igual, que llega acá como
 * [frequencyOf]`(centsOffset = …)`.
 */
object TuningMath {

    const val CENTS_PER_OCTAVE = 1200.0
    const val CENTS_PER_SEMITONE = 100.0

    /** Frecuencia de [pitch] en temperamento igual, corrida [centsOffset] céntimos. */
    fun frequencyOf(
        pitch: Pitch,
        referenceA4Hz: Double,
        centsOffset: Double = 0.0,
    ): Double {
        val base = referenceA4Hz * 2.0.pow((pitch.midiNumber - Pitch.A4_MIDI) / 12.0)
        return applyCents(base, centsOffset)
    }

    /** Desvío de [frequencyHz] respecto de [targetHz]: positivo = más agudo, negativo = más grave. */
    fun centsBetween(frequencyHz: Double, targetHz: Double): Double =
        CENTS_PER_OCTAVE * log2(frequencyHz / targetHz)

    fun applyCents(frequencyHz: Double, cents: Double): Double =
        frequencyHz * 2.0.pow(cents / CENTS_PER_OCTAVE)

    /** Nota temperada más cercana a [frequencyHz]. */
    fun nearestPitch(frequencyHz: Double, referenceA4Hz: Double): Pitch {
        val semitonesFromA4 = 12.0 * log2(frequencyHz / referenceA4Hz)
        return Pitch.fromMidi(Pitch.A4_MIDI + semitonesFromA4.roundToInt())
    }
}
