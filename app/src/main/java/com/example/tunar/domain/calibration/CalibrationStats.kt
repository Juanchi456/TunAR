package com.example.tunar.domain.calibration

import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.music.TuningMath
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sqrt

/** Clasificación de una lectura respecto de la nota que se sabe que está sonando. */
enum class ReadingKind { CORRECT_NOTE, OCTAVE_ERROR, OTHER_NOTE }

/** Clasificación de una ventana cruda, antes del filtro de estabilización. */
enum class FrameKind { SILENT, UNPITCHED, PITCHED }

data class CalibrationSummary(
    val readings: Int,
    val correctReadings: Int,
    val meanErrorCents: Double?,
    val stdDevCents: Double?,
    val recentStdDevCents: Double?,
    val within2CentsPct: Double?,
    val within5CentsPct: Double?,
    val within8CentsPct: Double?,
    val octaveErrorPct: Double?,
    val otherNotePct: Double?,
    val processingP95Millis: Double?,
    val pipelineP95Millis: Double?,
    // Ventanas crudas: incluyen las que el filtro oculta en pantalla.
    val durationSeconds: Double? = null,
    val frames: Int = 0,
    val pitchedFramesPct: Double? = null,
    val unpitchedFramesPct: Double? = null,
    val silentFramesPct: Double? = null,
    /** Nivel medio de las ventanas con sonido (por encima del umbral de silencio). */
    val signalLevelDb: Double? = null,
    /** Nivel medio de las ventanas en silencio: ruido de fondo captado, en dBFS. */
    val silenceLevelDb: Double? = null,
    /** Veces que la pantalla pasó a «Señal poco clara». */
    val unclearShownCount: Int = 0,
) {
    companion object {
        val EMPTY = CalibrationSummary(0, 0, null, null, null, null, null, null, null, null, null, null)
    }
}

/**
 * Acumula las lecturas de una sesión del banco de calibración y calcula las métricas
 * definidas en los criterios de calidad (precisión, estabilidad, errores de octava, latencia).
 *
 * Se usa con una fuente de referencia conocida (generador de tonos o cuerda afinada con otro
 * afinador): [expectedPitch] es la nota que se sabe que está sonando.
 *
 * Registra dos niveles: las lecturas estables (lo que muestra el afinador, con [add]) y las
 * ventanas crudas (todo lo que analiza el detector, con [addFrame]). Las segundas permiten ver
 * huecos del algoritmo que el filtro de estabilización oculta.
 */
class CalibrationStats(
    private val expectedPitch: Pitch,
    private val referenceA4Hz: Double,
    private val recentWindow: Int = 43, // ≈ 1 s de lecturas con hop de 1024 a 44,1 kHz
) {
    private val errors = mutableListOf<Double>()
    private val processing = mutableListOf<Double>()
    private val pipeline = mutableListOf<Double>()
    private var octaveErrors = 0
    private var otherNotes = 0

    private var silentFrames = 0
    private var unpitchedFrames = 0
    private var pitchedFrames = 0
    private var firstFrameNanos: Long? = null
    private var lastFrameNanos: Long? = null
    private var signalLevelSum = 0.0
    private var silenceLevelSum = 0.0
    private var unclearShown = 0

    private val expectedHz = TuningMath.frequencyOf(expectedPitch, referenceA4Hz)

    fun classify(frequencyHz: Double): ReadingKind {
        val detected = TuningMath.nearestPitch(frequencyHz, referenceA4Hz)
        val diff = detected.midiNumber - expectedPitch.midiNumber
        return when {
            diff == 0 -> ReadingKind.CORRECT_NOTE
            diff % 12 == 0 -> ReadingKind.OCTAVE_ERROR
            else -> ReadingKind.OTHER_NOTE
        }
    }

    /** Lectura estable (la que llega a la pantalla). */
    fun add(frequencyHz: Double, processingMillis: Double, pipelineMillis: Double): ReadingKind {
        val kind = classify(frequencyHz)
        when (kind) {
            ReadingKind.CORRECT_NOTE -> errors += TuningMath.centsBetween(frequencyHz, expectedHz)
            ReadingKind.OCTAVE_ERROR -> octaveErrors++
            ReadingKind.OTHER_NOTE -> otherNotes++
        }
        processing += processingMillis
        pipeline += pipelineMillis
        return kind
    }

    /** Ventana cruda analizada por el detector, con su nivel y el instante de captura. */
    fun addFrame(kind: FrameKind, levelDb: Double, capturedAtNanos: Long) {
        if (firstFrameNanos == null) firstFrameNanos = capturedAtNanos
        lastFrameNanos = capturedAtNanos
        when (kind) {
            FrameKind.SILENT -> {
                silentFrames++
                silenceLevelSum += levelDb
            }
            FrameKind.UNPITCHED -> {
                unpitchedFrames++
                signalLevelSum += levelDb
            }
            FrameKind.PITCHED -> {
                pitchedFrames++
                signalLevelSum += levelDb
            }
        }
    }

    /** La pantalla pasó a «Señal poco clara». */
    fun addUnclearShown() {
        unclearShown++
    }

    fun summary(): CalibrationSummary {
        val total = errors.size + octaveErrors + otherNotes
        val frames = silentFrames + unpitchedFrames + pitchedFrames
        if (total == 0 && frames == 0) return CalibrationSummary.EMPTY
        fun pctWithin(limit: Double) =
            if (errors.isEmpty()) null else 100.0 * errors.count { abs(it) <= limit } / errors.size
        fun pctOfTotal(count: Int) = if (total == 0) null else 100.0 * count / total
        fun pctOfFrames(count: Int) = if (frames == 0) null else 100.0 * count / frames
        val signalFrames = unpitchedFrames + pitchedFrames
        val first = firstFrameNanos
        val last = lastFrameNanos
        return CalibrationSummary(
            readings = total,
            correctReadings = errors.size,
            meanErrorCents = errors.takeIf { it.isNotEmpty() }?.average(),
            stdDevCents = stdDev(errors),
            recentStdDevCents = stdDev(errors.takeLast(recentWindow)),
            within2CentsPct = pctWithin(2.0),
            within5CentsPct = pctWithin(5.0),
            within8CentsPct = pctWithin(8.0),
            octaveErrorPct = pctOfTotal(octaveErrors),
            otherNotePct = pctOfTotal(otherNotes),
            processingP95Millis = percentile(processing, 95.0),
            pipelineP95Millis = percentile(pipeline, 95.0),
            durationSeconds = if (first != null && last != null) (last - first) / 1e9 else null,
            frames = frames,
            pitchedFramesPct = pctOfFrames(pitchedFrames),
            unpitchedFramesPct = pctOfFrames(unpitchedFrames),
            silentFramesPct = pctOfFrames(silentFrames),
            signalLevelDb = if (signalFrames == 0) null else signalLevelSum / signalFrames,
            silenceLevelDb = if (silentFrames == 0) null else silenceLevelSum / silentFrames,
            unclearShownCount = unclearShown,
        )
    }

    companion object {
        fun stdDev(values: List<Double>): Double? {
            if (values.size < 2) return null
            val mean = values.average()
            return sqrt(values.sumOf { (it - mean) * (it - mean) } / (values.size - 1))
        }

        /** Percentil por el método del rango más cercano. */
        fun percentile(values: List<Double>, p: Double): Double? {
            if (values.isEmpty()) return null
            val sorted = values.sorted()
            val rank = ceil(p / 100.0 * sorted.size).toInt().coerceIn(1, sorted.size)
            return sorted[rank - 1]
        }
    }
}
