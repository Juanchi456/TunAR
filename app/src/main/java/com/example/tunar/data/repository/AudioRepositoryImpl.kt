package com.example.tunar.data.repository

import com.example.tunar.data.audio.MicrophoneDataSource
import com.example.tunar.domain.model.DetectionConfig
import com.example.tunar.domain.model.PitchSample
import com.example.tunar.domain.model.SampleRateMeasurement
import com.example.tunar.domain.repository.AudioRepository
import kotlinx.coroutines.flow.Flow

/** Audio analizado: delega en el micrófono, que es su única fuente. */
class AudioRepositoryImpl(private val microphone: MicrophoneDataSource) : AudioRepository {

    override fun pitchSamples(config: DetectionConfig): Flow<PitchSample> =
        microphone.pitchSamples(config)

    override suspend fun measureSampleRate(nominalRate: Int, durationMillis: Long): SampleRateMeasurement =
        microphone.measureSampleRate(nominalRate, durationMillis)
}
