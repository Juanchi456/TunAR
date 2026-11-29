package com.example.tunar.data

import com.example.tunar.data.audio.PitchAnalyzer
import com.example.tunar.data.audio.PluckedStringSynth
import com.example.tunar.domain.model.DetectionConfig
import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.PitchAlgorithm
import com.example.tunar.domain.music.TuningMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.example.tunar.domain.model.BuiltInPresets
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * El tono de referencia tiene que estar afinado mejor que lo que el afinador exige (±5 ¢).
 * Se mide con la misma ruta de análisis de la app ([PitchAnalyzer], YIN).
 */
class PluckedStringSynthTest {

    private val synth = PluckedStringSynth()

    /** Mediana de las frecuencias detectadas entre 0,3 s y 2 s (después del ataque, antes del corte). */
    private fun measure(samples: FloatArray, sampleRate: Int): Double {
        val config = DetectionConfig(algorithm = PitchAlgorithm.YIN, sampleRate = sampleRate)
        val analyzer = PitchAnalyzer(config)
        val detected = mutableListOf<Double>()
        var start = 0
        while (start + config.hopSize <= samples.size) {
            val block = samples.copyOfRange(start, start + config.hopSize)
            val sample = analyzer.push(block, config.hopSize, 0L)
            val seconds = (start + config.hopSize).toDouble() / sampleRate
            if (sample?.frequencyHz != null && seconds in 0.3..2.0) detected += sample.frequencyHz!!
            start += config.hopSize
        }
        assertTrue("sin lecturas", detected.size > 20)
        return detected.sorted()[detected.size / 2]
    }

    private fun assertInTune(frequencyHz: Double, sampleRate: Int) {
        val measured = measure(synth.render(frequencyHz, sampleRate), sampleRate)
        val cents = TuningMath.centsBetween(measured, frequencyHz)
        assertTrue("%.3f Hz a %d Hz: %.3f ¢".format(frequencyHz, sampleRate, cents), abs(cents) < 0.5)
    }

    @Test
    fun `las notas de todo el rango suenan afinadas a 44,1 y 48 kHz`() {
        val notes = listOf(
            Pitch(NoteName.B, 0), Pitch(NoteName.E, 1), Pitch(NoteName.E, 2), Pitch(NoteName.A, 2),
            Pitch(NoteName.G, 3), Pitch(NoteName.B, 3), Pitch(NoteName.E, 4), Pitch(NoteName.E, 5),
        )
        for (rate in listOf(44_100, 48_000)) {
            for (note in notes) assertInTune(TuningMath.frequencyOf(note, 440.0), rate)
        }
    }

    @Test
    fun `objetivos fuera del temperamento igual tambien`() {
        // La4 = 432 Hz, una tercera justa (−13,7 ¢) y un ajuste fino de +3,3 ¢.
        assertInTune(TuningMath.frequencyOf(Pitch(NoteName.E, 2), 432.0), 44_100)
        assertInTune(TuningMath.applyCents(TuningMath.frequencyOf(Pitch(NoteName.F_SHARP, 3), 440.0), -13.69), 44_100)
        assertInTune(TuningMath.applyCents(TuningMath.frequencyOf(Pitch(NoteName.D, 4), 440.0), 3.3), 48_000)
    }

    @Test
    fun `el sonido no satura y termina en silencio`() {
        val samples = synth.render(110.0, 44_100)
        assertEquals((PluckedStringSynth.DURATION_SECONDS * 44_100).toInt(), samples.size)
        assertEquals(0.8, samples.maxOf { abs(it) }.toDouble(), 1e-6)
        assertEquals(0.0, samples.last().toDouble(), 1e-6)
    }

    /**
     * Deja los tonos como WAV en `app/build/reports/reference-tones/` para escucharlos en la
     * computadora sin instalar la app.
     */
    @Test
    fun `genera los tonos de muestra en WAV`() {
        val dir = File("build/reports/reference-tones").apply { mkdirs() }
        val notes = listOf(Pitch(NoteName.B, 0)) + BuiltInPresets.STANDARD.strings.map { it.pitch } + Pitch(NoteName.E, 5)
        for (note in notes) {
            val samples = synth.render(TuningMath.frequencyOf(note, 440.0), 44_100)
            writeWav(File(dir, "${note.label.replace("#", "s")}.wav"), samples, 44_100)
        }
        assertTrue(File(dir, "E2.wav").length() > 44)
    }

    private fun writeWav(file: File, samples: FloatArray, sampleRate: Int) {
        val data = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEach { data.putShort((it * Short.MAX_VALUE).toInt().toShort()) }
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + data.capacity()); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1); putShort(1)
            putInt(sampleRate); putInt(sampleRate * 2); putShort(2); putShort(16)
            put("data".toByteArray()); putInt(data.capacity())
        }
        file.writeBytes(header.array() + data.array())
    }

    @Test
    fun `el coeficiente del pasatodo da el retardo pedido en la fundamental`() {
        val omega = 2 * Math.PI * 659.26 / 44_100
        for (d in listOf(0.1, 0.5, 0.9, 1.09)) {
            val c = PluckedStringSynth.allpassCoefficient(omega, d)
            val phase = -omega + 2 * kotlin.math.atan(c * kotlin.math.sin(omega) / (1 + c * kotlin.math.cos(omega)))
            assertEquals(d, -phase / omega, 1e-9)
        }
    }
}
