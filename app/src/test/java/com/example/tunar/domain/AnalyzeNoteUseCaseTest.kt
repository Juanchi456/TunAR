package com.example.tunar.domain

import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.TunerReading
import com.example.tunar.domain.model.TuningStatus
import com.example.tunar.domain.music.TuningMath
import com.example.tunar.domain.usecase.AnalyzeNoteUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyzeNoteUseCaseTest {

    private val analyze = AnalyzeNoteUseCase()

    private fun note(hz: Double, reference: Double = 440.0) =
        analyze.analyze(hz, reference) as TunerReading.NearestNote

    @Test
    fun `una nota afinada da la nota y cero cents`() {
        val reading = note(440.0)
        assertEquals(Pitch(NoteName.A, 4), reading.pitch)
        assertEquals(440.0, reading.pitchFrequencyHz, 1e-9)
        assertEquals(0.0, reading.centsFromPitch, 1e-9)
        assertEquals(TuningStatus.IN_TUNE, reading.status)
    }

    @Test
    fun `se aproxima a la nota mas cercana y marca grave o agudo`() {
        val e2 = TuningMath.frequencyOf(Pitch(NoteName.E, 2), 440.0)

        val sharp = note(TuningMath.applyCents(e2, 30.0))
        assertEquals(Pitch(NoteName.E, 2), sharp.pitch)
        assertEquals(30.0, sharp.centsFromPitch, 1e-6)
        assertEquals(TuningStatus.SHARP, sharp.status)

        // A +60 ¢ de E2 la más cercana ya es F2, a −40 ¢.
        val nextNote = note(TuningMath.applyCents(e2, 60.0))
        assertEquals(Pitch(NoteName.F, 2), nextNote.pitch)
        assertEquals(-40.0, nextNote.centsFromPitch, 1e-6)
        assertEquals(TuningStatus.FLAT, nextNote.status)

        assertEquals(TuningStatus.IN_TUNE, note(TuningMath.applyCents(e2, -5.0)).status)
    }

    @Test
    fun `la referencia cambia la nota objetivo`() {
        val reading = note(432.0, reference = 432.0)
        assertEquals(Pitch(NoteName.A, 4), reading.pitch)
        assertEquals(0.0, reading.centsFromPitch, 1e-9)

        // Un La a 440 Hz está 31,8 ¢ agudo con referencia 432.
        assertEquals(31.77, note(440.0, reference = 432.0).centsFromPitch, 0.01)
    }

    @Test
    fun `fuera de B0 a E5 con medio semitono de margen`() {
        val b0 = TuningMath.frequencyOf(Pitch.LOWEST_SUPPORTED, 440.0)
        val e5 = TuningMath.frequencyOf(Pitch.HIGHEST_SUPPORTED, 440.0)
        assertEquals(Pitch.LOWEST_SUPPORTED, note(TuningMath.applyCents(b0, -40.0)).pitch)
        assertEquals(Pitch.HIGHEST_SUPPORTED, note(TuningMath.applyCents(e5, 40.0)).pitch)
        assertTrue(analyze.analyze(TuningMath.applyCents(b0, -60.0), 440.0) is TunerReading.OutOfRange)
        assertTrue(analyze.analyze(TuningMath.applyCents(e5, 60.0), 440.0) is TunerReading.OutOfRange)
    }
}
