package com.example.tunar.domain

import com.example.tunar.domain.model.BuiltInPresets
import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.StringConfig
import com.example.tunar.domain.model.TunerReading
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.model.TuningStatus
import com.example.tunar.domain.model.TuningSystem
import com.example.tunar.domain.model.TuningSystem.EQUAL_TEMPERAMENT
import com.example.tunar.domain.model.TuningSystem.JUST_INTONATION
import com.example.tunar.domain.model.TuningSystem.PYTHAGOREAN
import com.example.tunar.domain.music.TuningMath
import com.example.tunar.domain.usecase.AnalyzePitchUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TuningSystemTest {

    private val delta = 0.01

    @Test
    fun `temperamento igual no corre ninguna nota`() {
        for (i in 0..11) assertEquals(0.0, EQUAL_TEMPERAMENT.deviationCents(i), 0.0)
        assertFalse(EQUAL_TEMPERAMENT.usesTonic)
    }

    @Test
    fun `desvios de la entonacion justa`() {
        assertEquals(0.0, JUST_INTONATION.deviationCents(0), 1e-9)
        assertEquals(15.64, JUST_INTONATION.deviationCents(3), delta)   // tercera menor 6/5
        assertEquals(-13.69, JUST_INTONATION.deviationCents(4), delta)  // tercera mayor 5/4
        assertEquals(-1.96, JUST_INTONATION.deviationCents(5), delta)   // cuarta 4/3
        assertEquals(-9.78, JUST_INTONATION.deviationCents(6), delta)   // tritono 45/32
        assertEquals(1.96, JUST_INTONATION.deviationCents(7), delta)    // quinta 3/2
        assertEquals(-15.64, JUST_INTONATION.deviationCents(9), delta)  // sexta mayor 5/3
        assertEquals(-3.91, JUST_INTONATION.deviationCents(10), delta)  // séptima menor 16/9
        assertEquals(-11.73, JUST_INTONATION.deviationCents(11), delta) // séptima mayor 15/8
    }

    @Test
    fun `desvios de la afinacion pitagorica`() {
        assertEquals(-9.78, PYTHAGOREAN.deviationCents(1), delta)  // 256/243
        assertEquals(3.91, PYTHAGOREAN.deviationCents(2), delta)   // 9/8
        assertEquals(-5.87, PYTHAGOREAN.deviationCents(3), delta)  // 32/27
        assertEquals(7.82, PYTHAGOREAN.deviationCents(4), delta)   // 81/64
        assertEquals(11.73, PYTHAGOREAN.deviationCents(6), delta)  // 729/512
        assertEquals(1.96, PYTHAGOREAN.deviationCents(7), delta)   // 3/2
        assertEquals(9.78, PYTHAGOREAN.deviationCents(11), delta)  // 243/128
    }

    @Test
    fun `las tablas son crecientes y estan dentro de medio semitono`() {
        for (system in TuningSystem.entries) {
            val sizes = (0..11).map { it * 100.0 + system.deviationCents(it) }
            assertEquals(sizes.sorted(), sizes)
            assertTrue((0..11).all { kotlin.math.abs(system.deviationCents(it)) < 50.0 })
        }
    }

    @Test
    fun `el intervalo se mide desde la tonica y da la vuelta a la octava`() {
        // F# sobre D es una tercera mayor; D sobre F# es una sexta menor (8 semitonos).
        assertEquals(-13.69, JUST_INTONATION.deviationCents(NoteName.F_SHARP, NoteName.D), delta)
        assertEquals(13.69, JUST_INTONATION.deviationCents(NoteName.D, NoteName.F_SHARP), delta)
        assertEquals(JUST_INTONATION.deviationCents(-1), JUST_INTONATION.deviationCents(11), 1e-9)
    }

    @Test
    fun `open D en entonacion justa`() {
        val openD = BuiltInPresets.OPEN_D.withTuningSystem(JUST_INTONATION)
        assertEquals(NoteName.D, openD.tonic)
        // D2 A2 D3 F#3 A3 D4: las D quedan igual, las A suben 2 ¢ y el F# baja 13,7 ¢.
        val offsets = openD.strings.indices.map { openD.systemOffsetCents(it) }
        assertEquals(listOf(0.0, 1.96, 0.0, -13.69, 1.96, 0.0), offsets.map { Math.round(it * 100) / 100.0 })

        // La tónica se afina igual que en temperamento igual.
        assertEquals(TuningMath.frequencyOf(Pitch(NoteName.D, 2), 440.0), openD.targetFrequencyHz(0), 1e-9)
        // La quinta queda en razón 3/2 exacta con la tónica de su octava.
        assertEquals(1.5, openD.targetFrequencyHz(1) / openD.targetFrequencyHz(0), 1e-9)
        // La tercera mayor, en 5/4 respecto de D3.
        assertEquals(1.25, openD.targetFrequencyHz(3) / openD.targetFrequencyHz(2), 1e-9)
    }

    @Test
    fun `el ajuste manual se suma al del sistema`() {
        val p = BuiltInPresets.OPEN_D.withTuningSystem(JUST_INTONATION).withStringCents(3, 2.0)
        assertEquals(-11.69, p.totalOffsetCents(3), delta)
        val expected = TuningMath.frequencyOf(Pitch(NoteName.F_SHARP, 3), 440.0, centsOffset = p.totalOffsetCents(3))
        assertEquals(expected, p.targetFrequencyHz(3), 1e-9)
    }

    @Test
    fun `cambiar la tonica cambia los desvios`() {
        val standardJust = BuiltInPresets.STANDARD.withTuningSystem(JUST_INTONATION)
        assertEquals(NoteName.E, standardJust.tonic)
        assertEquals(-1.96, standardJust.systemOffsetCents(1), delta) // A sobre E: cuarta
        val onA = standardJust.withTonic(NoteName.A)
        assertEquals(0.0, onA.systemOffsetCents(1), delta)
        assertEquals(1.96, onA.systemOffsetCents(0), delta) // E sobre A: quinta
    }

    @Test
    fun `el afinador compara contra el objetivo corrido`() {
        val analyze = AnalyzePitchUseCase()
        val openD = BuiltInPresets.OPEN_D.withTuningSystem(JUST_INTONATION)
        val fSharpTempered = TuningMath.frequencyOf(Pitch(NoteName.F_SHARP, 3), 440.0)

        // Un F#3 temperado suena 13,7 ¢ agudo para la tercera justa.
        val r = analyze.analyze(fSharpTempered, openD, null) as TunerReading.Detected
        assertEquals(3, r.targetStringIndex)
        assertEquals(13.69, r.centsFromTarget, delta)
        assertEquals(-13.69, r.targetOffsetCents, delta)
        assertEquals(TuningStatus.SHARP, r.status)

        // En el objetivo justo está afinado.
        val inTune = analyze.analyze(openD.targetFrequencyHz(3), openD, null) as TunerReading.Detected
        assertEquals(0.0, inTune.centsFromTarget, 1e-6)
        assertEquals(TuningStatus.IN_TUNE, inTune.status)
    }

    @Test
    fun `con un objetivo muy corrido se muestra la nota de la cuerda`() {
        val analyze = AnalyzePitchUseCase()
        // Estándar en justa sobre E: G3 es una tercera menor (+15,6 ¢); con +50 ¢ manuales
        // el objetivo queda +65,6 ¢ sobre G3, más cerca de G#3 que de G3.
        val p = BuiltInPresets.STANDARD.withTuningSystem(JUST_INTONATION).withStringCents(3, 50.0)
        assertEquals(65.64, p.totalOffsetCents(3), delta)
        val r = analyze.analyze(p.targetFrequencyHz(3), p, null) as TunerReading.Detected
        assertEquals(Pitch(NoteName.G, 3), r.detectedPitch) // y no G#3
        assertEquals(TuningStatus.IN_TUNE, r.status)
    }

    @Test
    fun `reglas del ajuste manual`() {
        val p = BuiltInPresets.STANDARD
        assertEquals(12.3, p.withStringCents(0, 12.34).strings[0].centsOffset, 0.0)
        assertEquals(-7.3, p.withStringCents(0, -7.26).strings[0].centsOffset, 0.0)
        assertEquals(50.0, p.withStringCents(0, 50.0).strings[0].centsOffset, 0.0)
        assertTrue(runCatching { p.withStringCents(0, 50.1) }.isFailure)
        assertTrue(runCatching { p.withStringCents(0, -60.0) }.isFailure)
    }

    @Test
    fun `comparacion de perfiles con sistema y tonica`() {
        val standard = BuiltInPresets.STANDARD
        // En temperamento igual la tónica no importa: editar la sexta a D2 sigue siendo Drop D.
        assertTrue(standard.withStringPitch(0, Pitch(NoteName.D, 2)).hasSameTuningAs(BuiltInPresets.DROP_D))
        // Con otro sistema, sí.
        val just = standard.withTuningSystem(JUST_INTONATION)
        assertFalse(just.hasSameTuningAs(standard))
        assertFalse(just.hasSameTuningAs(just.withTonic(NoteName.A)))
        assertTrue(just.hasSameTuningAs(just.copy(id = "otro", name = "Otro")))
        // Un ajuste manual también lo diferencia.
        assertFalse(standard.withStringCents(2, 1.0).hasSameTuningAs(standard))
    }

    @Test
    fun `tonica por defecto es la cuerda mas grave`() {
        val bass = TuningProfile(
            "b", "Bajo 5",
            listOf(Pitch(NoteName.B, 0), Pitch(NoteName.E, 1), Pitch(NoteName.A, 1), Pitch(NoteName.D, 2), Pitch(NoteName.G, 2))
                .map { StringConfig(it) },
        )
        assertEquals(NoteName.B, bass.tonic)
        // Agregar o quitar cuerdas no mueve la tónica elegida.
        assertEquals(NoteName.E, BuiltInPresets.STANDARD.withAddedString().tonic)
    }
}
