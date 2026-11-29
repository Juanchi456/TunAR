package com.example.tunar.data.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Sintetiza una cuerda pulsada con el algoritmo de Karplus-Strong. Kotlin puro: se prueba en la JVM.
 *
 * Una línea de retardo de un período se llena con un golpe de ruido y se realimenta a través de
 * un promedio de dos muestras, que amortigua más rápido los armónicos agudos, igual que una
 * cuerda real. No usa grabaciones: el sonido se calcula en el momento y no agranda la app.
 *
 * **Altura exacta.** El lazo tiene que durar exactamente `sampleRate / f` muestras. Con un retardo
 * entero el error llegaría a varios céntimos en los agudos (E5 son 66,9 muestras a 44,1 kHz), así
 * que la parte fraccionaria se agrega con un filtro pasatodo de primer orden. Su coeficiente se
 * calcula para que el retardo sea exacto en la fundamental (ver [allpassCoefficient]).
 *
 * **Graves.** El parlante de un teléfono casi no reproduce 31–60 Hz. El golpe de ruido deja
 * muchos armónicos y el oído reconstruye la fundamental a partir de ellos, así que el tono se
 * sigue oyendo en la altura correcta aunque la fundamental no salga del parlante.
 *
 * @param seed semilla del ruido: el mismo tono suena siempre igual y las pruebas se repiten.
 */
class PluckedStringSynth(private val seed: Int = 7) {

    /**
     * Devuelve el sonido como muestras entre −1 y 1 (pico en [PEAK]), con una caída gradual al
     * final para que no haga clic al cortarse.
     */
    fun render(
        frequencyHz: Double,
        sampleRate: Int,
        durationSeconds: Double = DURATION_SECONDS,
    ): FloatArray {
        require(frequencyHz > 0 && sampleRate > 0) { "frecuencia y tasa deben ser positivas" }
        val period = sampleRate / frequencyHz
        require(period > MIN_PERIOD_SAMPLES) { "frecuencia demasiado aguda para la tasa de muestreo" }

        // Lazo: N muestras + 0,5 del promedio + d del pasatodo = período exacto. d entre 0,1 y 1,1
        // mantiene el pasatodo lejos de los coeficientes extremos, donde distorsiona la fase.
        val delay = floor(period - 0.5 - MIN_FRACTION).toInt()
        val fraction = period - 0.5 - delay
        val omega = 2 * PI * frequencyHz / sampleRate
        val c = allpassCoefficient(omega, fraction)

        // Pérdida por vuelta para que la fundamental caiga 60 dB en DECAY_SECONDS. El promedio ya
        // atenúa cos(ω/2) por vuelta; el resto lo pone rho.
        val loopGain = 10.0.pow(-3.0 / (DECAY_SECONDS * frequencyHz))
        val rho = min(1.0, loopGain / cos(omega / 2))

        val total = (durationSeconds * sampleRate).toInt()
        val out = DoubleArray(total)
        val excitation = pluck(delay)

        var averagedPrev = 0.0 // entrada anterior del pasatodo
        var allpassPrev = 0.0 // salida anterior del pasatodo
        for (n in 0 until total) {
            val a = if (n - delay >= 0) out[n - delay] else 0.0
            val b = if (n - delay - 1 >= 0) out[n - delay - 1] else 0.0
            val averaged = 0.5 * (a + b)
            val allpass = c * averaged + averagedPrev - c * allpassPrev
            averagedPrev = averaged
            allpassPrev = allpass
            out[n] = rho * allpass + (if (n < excitation.size) excitation[n] else 0.0)
        }

        return normalizeWithFade(out, sampleRate)
    }

    /**
     * Golpe inicial: un período de ruido suavizado (pulsar con el dedo, no con una púa metálica),
     * sin componente continua y con el efecto de pulsar cerca del puente.
     */
    private fun pluck(length: Int): DoubleArray {
        val random = Random(seed)
        val noise = DoubleArray(length) { random.nextDouble(-1.0, 1.0) }
        var smoothed = 0.0
        for (i in noise.indices) {
            smoothed += PLUCK_SMOOTHING * (noise[i] - smoothed)
            noise[i] = smoothed
        }
        val mean = noise.average()
        for (i in noise.indices) noise[i] -= mean
        // Pulsar a una fracción β de la cuerda anula los armónicos múltiplos de 1/β (filtro peine).
        val offset = max(1, (PLUCK_POSITION * length).toInt())
        return DoubleArray(length) { i -> noise[i] - (if (i >= offset) noise[i - offset] else 0.0) }
    }

    private fun normalizeWithFade(samples: DoubleArray, sampleRate: Int): FloatArray {
        val peak = samples.maxOf { abs(it) }.takeIf { it > 0 } ?: 1.0
        val fadeLength = min(samples.size, (FADE_OUT_SECONDS * sampleRate).toInt())
        val fadeStart = samples.size - fadeLength
        return FloatArray(samples.size) { i ->
            val fade = if (i < fadeStart) 1.0 else 0.5 * (1 + cos(PI * (i - fadeStart) / fadeLength))
            (samples[i] / peak * PEAK * fade).toFloat()
        }
    }

    companion object {
        const val DURATION_SECONDS = 2.5
        private const val DECAY_SECONDS = 4.0
        private const val FADE_OUT_SECONDS = 0.4
        private const val PEAK = 0.8
        private const val PLUCK_SMOOTHING = 0.5
        private const val PLUCK_POSITION = 0.13
        private const val MIN_FRACTION = 0.1
        private const val MIN_PERIOD_SAMPLES = 4.0

        /**
         * Coeficiente del pasatodo `H(z) = (C + z⁻¹) / (1 + C·z⁻¹)` cuyo retardo de fase en la
         * frecuencia angular [omega] es exactamente [fraction] muestras.
         *
         * La fase es `−ω + 2·atan(C·sen ω / (1 + C·cos ω))`; igualar el retardo a d y despejar da
         * `C = sen(ω(1−d)/2) / sen(ω(1+d)/2)`. La aproximación habitual `(1−d)/(1+d)` solo es exacta
         * cuando ω tiende a 0 y en las notas agudas deja errores de décimas de céntimo.
         */
        fun allpassCoefficient(omega: Double, fraction: Double): Double =
            sin(omega * (1 - fraction) / 2) / sin(omega * (1 + fraction) / 2)
    }
}
