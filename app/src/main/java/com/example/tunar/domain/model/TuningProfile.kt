package com.example.tunar.domain.model

import com.example.tunar.domain.music.TuningMath
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Configuración de una cuerda.
 *
 * @param centsOffset ajuste manual respecto de la nota, de −50 a +50 céntimos con resolución
 * de 0,1. Se suma al desvío que aplica el sistema de afinación del perfil.
 */
data class StringConfig(
    val pitch: Pitch,
    val centsOffset: Double = 0.0,
)

/**
 * Perfil (o preset) de afinación: qué nota se busca en cada cuerda, con qué referencia
 * y con qué sistema de afinación.
 *
 * Las cuerdas se ordenan de la más grave a la más aguda. El modelo es inmutable:
 * cada operación de edición devuelve un perfil nuevo y valida las reglas de negocio.
 *
 * @param tonic nota desde la que se miden los intervalos del sistema de afinación. En el
 * temperamento igual no cambia nada. Por defecto, la nota de la cuerda más grave.
 */
data class TuningProfile(
    val id: String,
    val name: String,
    val strings: List<StringConfig>,
    val referenceA4Hz: Double = DEFAULT_REFERENCE_HZ,
    val tuningSystem: TuningSystem = TuningSystem.EQUAL_TEMPERAMENT,
    val tonic: NoteName = strings.firstOrNull()?.pitch?.note ?: NoteName.E,
) {
    init {
        require(strings.size in MIN_STRINGS..MAX_STRINGS) {
            "Un perfil debe tener entre $MIN_STRINGS y $MAX_STRINGS cuerdas (tiene ${strings.size})"
        }
        require(referenceA4Hz in MIN_REFERENCE_HZ..MAX_REFERENCE_HZ) {
            "La referencia debe estar entre $MIN_REFERENCE_HZ y $MAX_REFERENCE_HZ Hz"
        }
        require(strings.all { Pitch.isSupported(it.pitch) }) {
            "Todas las cuerdas deben estar entre ${Pitch.LOWEST_SUPPORTED} y ${Pitch.HIGHEST_SUPPORTED}"
        }
        require(strings.all { abs(it.centsOffset) <= MAX_CENTS_OFFSET }) {
            "El ajuste manual debe estar entre −$MAX_CENTS_OFFSET y +$MAX_CENTS_OFFSET céntimos"
        }
    }

    val canAddString: Boolean get() = strings.size < MAX_STRINGS
    val canRemoveString: Boolean get() = strings.size > MIN_STRINGS

    /** Desvío que aplica el sistema de afinación a la cuerda [index], en céntimos. */
    fun systemOffsetCents(index: Int): Double =
        tuningSystem.deviationCents(strings[index].pitch.note, tonic)

    /** Desvío total de la cuerda [index] respecto del temperamento igual: sistema + ajuste manual. */
    fun totalOffsetCents(index: Int): Double = systemOffsetCents(index) + strings[index].centsOffset

    /** Frecuencia que se busca en la cuerda [index]. */
    fun targetFrequencyHz(index: Int): Double =
        TuningMath.frequencyOf(strings[index].pitch, referenceA4Hz, totalOffsetCents(index))

    fun withStringPitch(index: Int, pitch: Pitch): TuningProfile =
        copy(strings = strings.toMutableList().also { it[index] = it[index].copy(pitch = pitch) })

    /** Cambia el ajuste manual de la cuerda [index], redondeado a 0,1 céntimos. */
    fun withStringCents(index: Int, cents: Double): TuningProfile =
        copy(strings = strings.toMutableList().also { it[index] = it[index].copy(centsOffset = roundCents(cents)) })

    /**
     * Agrega una cuerda grave una cuarta justa por debajo de la más grave
     * (como pasar de guitarra de 6 a 7 cuerdas: E2 → B1). Si eso sale del
     * rango soportado, la agrega una cuarta por encima de la más aguda.
     */
    fun withAddedString(): TuningProfile {
        check(canAddString) { "Ya hay $MAX_STRINGS cuerdas" }
        val lower = strings.first().pitch.transpose(-5)
        return if (Pitch.isSupported(lower)) {
            copy(strings = listOf(StringConfig(lower)) + strings)
        } else {
            val upper = strings.last().pitch.transpose(5)
                .coerceAtMost(Pitch.HIGHEST_SUPPORTED)
            copy(strings = strings + StringConfig(upper))
        }
    }

    /** Quita la cuerda más grave (operación inversa de [withAddedString]). */
    fun withRemovedString(): TuningProfile {
        check(canRemoveString) { "El mínimo es $MIN_STRINGS cuerdas" }
        return copy(strings = strings.drop(1))
    }

    /** Cambia la referencia, redondeada a 0,1 Hz (la resolución que guarda el código para compartir). */
    fun withReference(referenceHz: Double): TuningProfile = copy(referenceA4Hz = roundReference(referenceHz))

    fun withTuningSystem(system: TuningSystem): TuningProfile = copy(tuningSystem = system)

    fun withTonic(note: NoteName): TuningProfile = copy(tonic = note)

    /**
     * Compara solo el contenido musical, ignorando id y nombre. La tónica solo cuenta si el
     * sistema la usa: en temperamento igual no cambia ninguna frecuencia.
     */
    fun hasSameTuningAs(other: TuningProfile): Boolean =
        strings == other.strings &&
            referenceA4Hz == other.referenceA4Hz &&
            tuningSystem == other.tuningSystem &&
            (!tuningSystem.usesTonic || tonic == other.tonic)

    companion object {
        const val MIN_STRINGS = 4
        const val MAX_STRINGS = 8
        const val DEFAULT_REFERENCE_HZ = 440.0
        const val MIN_REFERENCE_HZ = 400.0
        const val MAX_REFERENCE_HZ = 480.0

        /** Más allá de medio semitono el ajuste ya sería otra nota. */
        const val MAX_CENTS_OFFSET = 50.0

        /** Resolución del ajuste manual: 0,1 céntimos (así exportar e importar da el mismo valor). */
        fun roundCents(cents: Double): Double = (cents * 10).roundToLong() / 10.0

        /** Resolución de la referencia: 0,1 Hz. */
        fun roundReference(referenceHz: Double): Double = (referenceHz * 10).roundToLong() / 10.0

        fun isValidReference(referenceHz: Double): Boolean = referenceHz in MIN_REFERENCE_HZ..MAX_REFERENCE_HZ
    }
}
