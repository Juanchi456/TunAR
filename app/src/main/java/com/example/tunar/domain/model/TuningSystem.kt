package com.example.tunar.domain.model

import kotlin.math.log2

/**
 * Razón de frecuencias de un intervalo, por ejemplo 5/4 para la tercera mayor justa.
 */
data class Ratio(val numerator: Int, val denominator: Int) {
    /** Tamaño del intervalo en céntimos. */
    val cents: Double get() = 1200.0 * log2(numerator.toDouble() / denominator)

    override fun toString(): String = "$numerator/$denominator"
}

/**
 * Sistema de afinación con el que se calculan las frecuencias objetivo.
 *
 * Cada sistema se define con las razones de los 12 intervalos medidos desde una **tónica**
 * (índice = semitonos por encima de la tónica). La tónica se afina igual que en el
 * temperamento igual (a partir de la referencia del La4) y el resto de las notas se corren
 * los céntimos que separan cada razón del semitono temperado.
 *
 * Como TunAR afina cuerdas al aire, el sistema se reduce a un desvío en céntimos por cuerda
 * según su intervalo con la tónica. Agregar otro sistema de 12 notas (por ejemplo un
 * temperamento mesotónico) es agregar otra tabla.
 *
 * @param ratios razones por intervalo, o `null` para el temperamento igual (desvío 0).
 */
enum class TuningSystem(private val ratios: List<Ratio>?) {

    EQUAL_TEMPERAMENT(null),

    /**
     * Entonación justa de 5 límite. Razones elegidas donde hay más de una opción:
     * - séptima menor 16/9 (dos cuartas justas superpuestas, como E→A→D en la guitarra)
     *   y no 9/5;
     * - tritono 45/32 (cuarta aumentada) y no 64/45.
     */
    JUST_INTONATION(
        listOf(
            Ratio(1, 1), Ratio(16, 15), Ratio(9, 8), Ratio(6, 5), Ratio(5, 4), Ratio(4, 3),
            Ratio(45, 32), Ratio(3, 2), Ratio(8, 5), Ratio(5, 3), Ratio(16, 9), Ratio(15, 8),
        ),
    ),

    /**
     * Afinación pitagórica: cadena de quintas justas (3/2) desde la tónica, de 5 quintas hacia
     * abajo a 6 hacia arriba. Por eso el tritono es la cuarta aumentada (729/512) y la segunda
     * menor es 256/243.
     */
    PYTHAGOREAN(
        listOf(
            Ratio(1, 1), Ratio(256, 243), Ratio(9, 8), Ratio(32, 27), Ratio(81, 64), Ratio(4, 3),
            Ratio(729, 512), Ratio(3, 2), Ratio(128, 81), Ratio(27, 16), Ratio(16, 9), Ratio(243, 128),
        ),
    );

    val usesTonic: Boolean get() = ratios != null

    /** Razón del intervalo de [semitones] por encima de la tónica (0 a 11), si el sistema la define. */
    fun ratioFor(semitones: Int): Ratio? = ratios?.get(Math.floorMod(semitones, 12))

    /** Desvío en céntimos respecto del temperamento igual para un intervalo de [semitones] sobre la tónica. */
    fun deviationCents(semitones: Int): Double {
        val interval = Math.floorMod(semitones, 12)
        val ratio = ratios?.get(interval) ?: return 0.0
        return ratio.cents - interval * 100.0
    }

    /** Desvío de una nota respecto del temperamento igual cuando la tónica es [tonic]. */
    fun deviationCents(note: NoteName, tonic: NoteName): Double =
        deviationCents(note.ordinal - tonic.ordinal)
}
