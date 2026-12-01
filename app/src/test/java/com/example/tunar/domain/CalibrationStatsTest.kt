package com.example.tunar.domain

import com.example.tunar.domain.calibration.CalibrationStats
import com.example.tunar.domain.calibration.CalibrationSummary
import com.example.tunar.domain.calibration.FrameKind
import com.example.tunar.domain.calibration.ReadingKind
import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.music.TuningMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalibrationStatsTest {

    private val a2 = Pitch(NoteName.A, 2)
    private val a2Hz = TuningMath.frequencyOf(a2, 440.0)

    @Test
    fun `clasifica octava y otra nota`() {
        val stats = CalibrationStats(a2, 440.0)
        assertEquals(ReadingKind.CORRECT_NOTE, stats.classify(a2Hz))
        assertEquals(ReadingKind.OCTAVE_ERROR, stats.classify(a2Hz * 2))
        assertEquals(ReadingKind.OCTAVE_ERROR, stats.classify(a2Hz / 2))
        assertEquals(ReadingKind.OTHER_NOTE, stats.classify(a2Hz * 1.5))
    }

    @Test
    fun `metricas de precision`() {
        val stats = CalibrationStats(a2, 440.0)
        listOf(1.0, -1.0, 3.0, -3.0, 6.0, -10.0).forEach {
            stats.add(TuningMath.applyCents(a2Hz, it), processingMillis = 2.0, pipelineMillis = 5.0)
        }
        stats.add(a2Hz * 2, 2.0, 5.0)
        val s = stats.summary()
        assertEquals(7, s.readings)
        assertEquals(6, s.correctReadings)
        assertEquals(-4.0 / 6, s.meanErrorCents!!, 1e-6)
        assertEquals(100.0 * 2 / 6, s.within2CentsPct!!, 1e-6)
        assertEquals(100.0 * 4 / 6, s.within5CentsPct!!, 1e-6)
        assertEquals(100.0 * 5 / 6, s.within8CentsPct!!, 1e-6)
        assertEquals(100.0 / 7, s.octaveErrorPct!!, 1e-6)
        assertEquals(5.0, s.pipelineP95Millis!!, 1e-9)
    }

    @Test
    fun `ventanas crudas, nivel y duracion`() {
        val stats = CalibrationStats(a2, 440.0)
        // 1 s de ventanas: 6 con altura, 2 sin altura, 2 en silencio.
        repeat(6) { stats.addFrame(FrameKind.PITCHED, -20.0, it * 100_000_000L) }
        repeat(2) { stats.addFrame(FrameKind.UNPITCHED, -40.0, (6 + it) * 100_000_000L) }
        repeat(2) { stats.addFrame(FrameKind.SILENT, -60.0, (8 + it) * 100_000_000L) }
        stats.addUnclearShown()

        val s = stats.summary()
        assertEquals(0, s.readings) // ninguna lectura estable todavía, pero hay resumen
        assertNull(s.octaveErrorPct)
        assertEquals(10, s.frames)
        assertEquals(0.9, s.durationSeconds!!, 1e-9)
        assertEquals(60.0, s.pitchedFramesPct!!, 1e-9)
        assertEquals(20.0, s.unpitchedFramesPct!!, 1e-9)
        assertEquals(20.0, s.silentFramesPct!!, 1e-9)
        assertEquals(-25.0, s.signalLevelDb!!, 1e-9) // (6·-20 + 2·-40) / 8
        assertEquals(-60.0, s.silenceLevelDb!!, 1e-9)
        assertEquals(1, s.unclearShownCount)
    }

    @Test
    fun `sin datos el resumen esta vacio`() {
        assertEquals(CalibrationSummary.EMPTY, CalibrationStats(a2, 440.0).summary())
    }

    @Test
    fun `percentil y desvio`() {
        val values = (1..100).map { it.toDouble() }
        assertEquals(95.0, CalibrationStats.percentile(values, 95.0)!!, 1e-9)
        assertEquals(1.0, CalibrationStats.percentile(values, 0.0)!!, 1e-9)
        assertNull(CalibrationStats.percentile(emptyList(), 95.0))
        assertEquals(1.0, CalibrationStats.stdDev(listOf(1.0, 2.0, 3.0))!!, 1e-9)
        assertNull(CalibrationStats.stdDev(listOf(1.0)))
    }
}
