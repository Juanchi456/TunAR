package com.example.tunar.domain

import com.example.tunar.domain.model.DetectionConfig
import com.example.tunar.domain.model.PitchEstimate
import com.example.tunar.domain.model.PitchSample
import com.example.tunar.domain.model.SampleRateMeasurement
import com.example.tunar.domain.repository.AudioRepository
import com.example.tunar.domain.usecase.ObservePitchUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ObservePitchUseCaseTest {

    private class FakeAudio(private val samples: List<PitchSample>) : AudioRepository {
        override fun pitchSamples(config: DetectionConfig): Flow<PitchSample> = samples.asFlow()
        override suspend fun measureSampleRate(nominalRate: Int, durationMillis: Long) =
            SampleRateMeasurement(nominalRate, nominalRate.toDouble(), durationMillis, "fake")
    }

    private fun sample(hz: Double?, db: Double = -20.0, prob: Double = 0.95) =
        PitchSample(hz, prob, db, 0L, 0L)

    @Test
    fun `un hueco aislado se ve en las ventanas aunque el filtro lo oculte`() = runTest {
        val samples = listOf(sample(110.0), sample(110.0), sample(null), sample(110.0), sample(110.0))
        val useCase = ObservePitchUseCase(FakeAudio(samples))
        val config = DetectionConfig()

        val frames = useCase.frames(config).toList()
        assertEquals(5, frames.size)
        assertFalse(frames[2].isPitched)
        assertFalse(frames[2].isSilent)
        assertNull(frames[2].estimate) // el filtro no muestra «señal poco clara» por un solo hueco

        val estimates = useCase(config).toList()
        assertTrue(estimates.all { it is PitchEstimate.Pitched })
    }

    @Test
    fun `umbrales de silencio y probabilidad`() = runTest {
        val samples = listOf(sample(110.0, db = -70.0), sample(110.0, prob = 0.5), sample(110.0))
        val frames = ObservePitchUseCase(FakeAudio(samples)).frames(DetectionConfig()).toList()
        assertTrue(frames[0].isSilent)
        assertFalse(frames[0].isPitched)
        assertFalse(frames[1].isSilent)
        assertFalse(frames[1].isPitched)
        assertTrue(frames[2].isPitched)
    }
}
