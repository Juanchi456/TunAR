package com.example.tunar.domain

import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.TunerReading
import com.example.tunar.domain.model.TuningStatus
import com.example.tunar.domain.signal.TunedStringsTracker
import org.junit.Assert.assertEquals
import org.junit.Test

class TunedStringsTrackerTest {

    private val e2 = 82.4069
    private val a2 = 110.0
    private val targets = listOf(e2, a2)
    private val ms = 1_000_000L

    private fun reading(index: Int, status: TuningStatus, target: Double = targets[index]) = TunerReading.Detected(
        frequencyHz = target,
        detectedPitch = Pitch(NoteName.E, 2),
        targetStringIndex = index,
        targetPitch = Pitch(NoteName.E, 2),
        targetFrequencyHz = target,
        centsFromTarget = 0.0,
        status = status,
    )

    /** Lecturas cada 23 ms desde [fromMs] hasta [toMs] inclusive. */
    private fun TunedStringsTracker.feed(fromMs: Long, toMs: Long, reading: TunerReading) {
        var t = fromMs
        while (t <= toMs) {
            onReading(reading, t * ms)
            t += 23
        }
        onReading(reading, toMs * ms)
    }

    @Test
    fun `se marca recien despues de medio segundo afinada`() {
        val tracker = TunedStringsTracker()
        tracker.feed(0, 480, reading(0, TuningStatus.IN_TUNE))
        assertEquals(emptySet<Int>(), tracker.tunedIndices(targets))
        tracker.onReading(reading(0, TuningStatus.IN_TUNE), 500 * ms)
        assertEquals(setOf(0), tracker.tunedIndices(targets))
    }

    @Test
    fun `una lectura desafinada o el silencio cortan la racha`() {
        val tracker = TunedStringsTracker()
        tracker.feed(0, 400, reading(0, TuningStatus.IN_TUNE))
        tracker.onReading(reading(0, TuningStatus.SHARP), 420 * ms)
        tracker.feed(440, 900, reading(0, TuningStatus.IN_TUNE))
        assertEquals(emptySet<Int>(), tracker.tunedIndices(targets))

        tracker.onReading(TunerReading.Silence, 920 * ms)
        tracker.feed(940, 1_400, reading(0, TuningStatus.IN_TUNE))
        assertEquals(emptySet<Int>(), tracker.tunedIndices(targets))
        tracker.onReading(reading(0, TuningStatus.IN_TUNE), 1_440 * ms)
        assertEquals(setOf(0), tracker.tunedIndices(targets))
    }

    @Test
    fun `la marca queda aunque la cuerda se desafine y se suman las demas`() {
        val tracker = TunedStringsTracker()
        tracker.feed(0, 500, reading(0, TuningStatus.IN_TUNE))
        tracker.feed(520, 2_000, reading(0, TuningStatus.FLAT))
        tracker.feed(2_020, 2_600, reading(1, TuningStatus.IN_TUNE))
        assertEquals(setOf(0, 1), tracker.tunedIndices(targets))
    }

    @Test
    fun `la misma ventana analizada de nuevo no suma tiempo`() {
        val tracker = TunedStringsTracker()
        tracker.onReading(reading(0, TuningStatus.IN_TUNE), 0)
        repeat(50) { tracker.onReading(reading(0, TuningStatus.IN_TUNE), 100 * ms) }
        assertEquals(emptySet<Int>(), tracker.tunedIndices(targets))
    }

    @Test
    fun `una cuerda cuyo objetivo cambio no se muestra afinada`() {
        val tracker = TunedStringsTracker()
        tracker.feed(0, 500, reading(0, TuningStatus.IN_TUNE))
        val dropD = listOf(73.4162, a2)
        assertEquals(emptySet<Int>(), tracker.tunedIndices(dropD))
        assertEquals(emptySet<Int>(), tracker.tunedIndices(listOf(a2)))
        // Al volver al objetivo con el que se afinó, la marca vuelve a valer.
        assertEquals(setOf(0), tracker.tunedIndices(targets))
    }

    @Test
    fun `interrumpir corta la racha y reiniciar borra las marcas`() {
        val tracker = TunedStringsTracker()
        tracker.feed(0, 400, reading(1, TuningStatus.IN_TUNE))
        tracker.interrupt()
        tracker.feed(420, 800, reading(1, TuningStatus.IN_TUNE))
        assertEquals(emptySet<Int>(), tracker.tunedIndices(targets))
        tracker.feed(820, 1_000, reading(1, TuningStatus.IN_TUNE))
        assertEquals(setOf(1), tracker.tunedIndices(targets))

        tracker.reset()
        assertEquals(emptySet<Int>(), tracker.tunedIndices(targets))
        // Después de reiniciar se aceptan otra vez instantes anteriores (otro micrófono, otro reloj).
        tracker.feed(0, 500, reading(0, TuningStatus.IN_TUNE))
        assertEquals(setOf(0), tracker.tunedIndices(targets))
    }
}
