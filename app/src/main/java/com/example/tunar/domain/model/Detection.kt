package com.example.tunar.domain.model

/**
 * Algoritmos de detección de frecuencia fundamental disponibles.
 *
 * El dominio solo los nombra; la implementación concreta (TarsosDSP) vive en la capa de datos.
 * [defaultThreshold] es el umbral del algoritmo: para YIN/FastYin, el máximo de aperiodicidad
 * aceptado (menor = más estricto); para MPM, el "cutoff" de claridad (mayor = más estricto).
 */
enum class PitchAlgorithm(val label: String, val defaultThreshold: Double) {
    YIN("YIN", 0.15),
    FAST_YIN("FastYin", 0.15),
    MPM("MPM", 0.97),
}

/**
 * Parámetros de captura y detección. Son el resultado de la calibración y los consume el afinador.
 *
 * Con YIN, el período máximo medible es la mitad del buffer: para B0 (30,87 Hz) a 44,1 kHz
 * el período es de ~1429 muestras, así que el buffer debe ser de al menos 4096 (~93 ms).
 *
 * @param algorithm FastYin por defecto: en el teléfono dio la misma precisión que YIN (~0 ¢,
 *        100 % de lecturas dentro de ±2 ¢ con generador) con la mitad del tiempo de proceso
 *        (p95 de 8–10 ms contra 16–18 ms, sobre un hop de 23,2 ms). Ver `Pruebas/Mediciones en dispositivo.md`.
 * @param hopSize muestras nuevas entre dos detecciones consecutivas (ventana deslizante).
 * @param silenceThresholdDb nivel por debajo del cual una ventana cuenta como silencio («señal
 *        débil») y no se muestra. −42 dBFS desde el 01/12: con −50 el B0 con tono puro llegó a
 *        −48,5 dBFS y la app mostró valores erróneos; el F#1 a −31,6 dBFS se leyó bien. Valor
 *        provisional, a confirmar con el bajo de 5 cuerdas.
 * @param sampleRateCorrection factor medido (tasa real / tasa nominal). Corrige el error
 *        constante en céntimos que produce un reloj de audio que no coincide con el nominal.
 */
data class DetectionConfig(
    val algorithm: PitchAlgorithm = PitchAlgorithm.FAST_YIN,
    val sampleRate: Int = 44_100,
    val bufferSize: Int = 4096,
    val hopSize: Int = 1024,
    val algorithmThreshold: Double = algorithm.defaultThreshold,
    val minProbability: Double = 0.80,
    val silenceThresholdDb: Double = DEFAULT_SILENCE_THRESHOLD_DB,
    val sampleRateCorrection: Double = 1.0,
) {
    init {
        require(hopSize in 1..bufferSize) { "hopSize debe estar entre 1 y bufferSize" }
    }

    val windowMillis: Double get() = bufferSize * 1000.0 / sampleRate
    val hopMillis: Double get() = hopSize * 1000.0 / sampleRate

    /** Parámetros iguales a los por defecto (sin contar la corrección de tasa, que es propia del teléfono). */
    val hasDefaultParameters: Boolean
        get() = this == DetectionConfig(sampleRateCorrection = sampleRateCorrection)

    /** Frecuencia más baja que el algoritmo puede medir con este buffer (período ≤ buffer/2). */
    val lowestMeasurableHz: Double get() = sampleRate / (bufferSize / 2.0)

    companion object {
        const val DEFAULT_SILENCE_THRESHOLD_DB = -42.0
    }
}

/**
 * Resultado crudo de analizar una ventana de audio.
 *
 * @param frequencyHz frecuencia detectada (ya corregida por la calibración), o null si la
 *        ventana no tiene una altura definida.
 * @param levelDb nivel RMS de las muestras más recientes, en dBFS (0 = máximo).
 * @param capturedAtNanos instante (reloj monotónico) en que terminó la lectura del micrófono.
 * @param processingNanos tiempo que llevó la detección sobre la ventana.
 */
data class PitchSample(
    val frequencyHz: Double?,
    val probability: Double,
    val levelDb: Double,
    val capturedAtNanos: Long,
    val processingNanos: Long,
)

/** Estimación ya filtrada (estable) que consume el afinador. */
sealed interface PitchEstimate {
    val sample: PitchSample

    /** Nivel por debajo del umbral de silencio. */
    data class Silence(override val sample: PitchSample) : PitchEstimate

    /** Hay sonido pero no una altura confiable (ruido, varias cuerdas, señal débil). */
    data class Unclear(override val sample: PitchSample) : PitchEstimate

    /** Frecuencia estable. */
    data class Pitched(val frequencyHz: Double, override val sample: PitchSample) : PitchEstimate
}

/**
 * Una ventana analizada, clasificada con los umbrales de la configuración.
 *
 * @param estimate lo que la ventana produjo después del filtro, o null si el filtro la retuvo
 *        (esperando confirmación o por histéresis).
 */
data class PitchFrame(
    val sample: PitchSample,
    val isSilent: Boolean,
    val isPitched: Boolean,
    val estimate: PitchEstimate?,
)

/** Medición de la tasa de muestreo efectiva del micrófono. */
data class SampleRateMeasurement(
    val nominalRate: Int,
    val measuredRate: Double,
    val durationMillis: Long,
    val method: String,
) {
    val correctionFactor: Double get() = measuredRate / nominalRate

    /** Error constante (en céntimos) que se cometería sin corregir. */
    val errorCents: Double
        get() = 1200.0 * kotlin.math.log2(correctionFactor)
}

/**
 * Fallas del micrófono. El tipo dice qué le pasó al usuario; el mensaje es solo un detalle
 * técnico para el registro y la calibración. Los textos que ve el usuario los elige la UI.
 */
sealed class AudioCaptureException(message: String) : Exception(message) {
    class PermissionMissing : AudioCaptureException("Falta el permiso de micrófono")

    /** Otra app tiene el micrófono tomado. */
    class Busy : AudioCaptureException("Otra app está usando el micrófono")
    class Unavailable(detail: String) : AudioCaptureException("Micrófono no disponible: $detail")
    class ReadFailed(code: Int) : AudioCaptureException("Error leyendo el micrófono (código $code)")
}
