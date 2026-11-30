package com.example.tunar.data.repository

import com.example.tunar.data.audio.MicrophoneDataSource
import com.example.tunar.domain.model.BuiltInPresets
import com.example.tunar.domain.model.DetectionConfig
import com.example.tunar.domain.model.PitchSample
import com.example.tunar.domain.model.SampleRateMeasurement
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.repository.AudioRepository
import com.example.tunar.domain.repository.ChromaticReferenceRepository
import com.example.tunar.domain.repository.DetectionConfigRepository
import com.example.tunar.domain.repository.TuningProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class AudioRepositoryImpl(private val microphone: MicrophoneDataSource) : AudioRepository {

    override fun pitchSamples(config: DetectionConfig): Flow<PitchSample> =
        microphone.pitchSamples(config)

    override suspend fun measureSampleRate(nominalRate: Int, durationMillis: Long): SampleRateMeasurement =
        microphone.measureSampleRate(nominalRate, durationMillis)
}

/**
 * Perfiles en memoria: se pierden al cerrar la app. Se usa en las pruebas del ViewModel
 * (repositorio *fake*); la app usa [RoomTuningProfileRepository].
 */
class InMemoryTuningProfileRepository : TuningProfileRepository {

    override val builtInPresets: List<TuningProfile> = BuiltInPresets.ALL

    private val saved = MutableStateFlow<List<TuningProfile>>(emptyList())
    private val activePro = MutableStateFlow(BuiltInPresets.STANDARD)

    override fun observeSavedProfiles(): Flow<List<TuningProfile>> =
        saved.map { list -> list.sortedBy { it.name.lowercase() } }

    override suspend fun findSavedByName(name: String): TuningProfile? =
        saved.value.firstOrNull { it.name.equals(name, ignoreCase = true) }

    override suspend fun saveProfile(profile: TuningProfile) =
        saved.update { list -> list.filterNot { it.id == profile.id } + profile }

    override suspend fun deleteProfile(id: String) = saved.update { list -> list.filterNot { it.id == id } }

    override fun observeActiveProProfile(): Flow<TuningProfile> = activePro.asStateFlow()

    override suspend fun getActiveProProfile(): TuningProfile = activePro.value

    override suspend fun setActiveProProfile(profile: TuningProfile) {
        activePro.value = profile
    }
}

/** Configuración de detección en memoria (valores por defecto hasta completar la calibración). */
class InMemoryDetectionConfigRepository(
    initial: DetectionConfig = DetectionConfig(),
) : DetectionConfigRepository {

    private val state = MutableStateFlow(initial)
    override val config: StateFlow<DetectionConfig> = state.asStateFlow()

    override suspend fun update(config: DetectionConfig) {
        state.value = config
    }
}

/** Referencia del afinador cromático en memoria. Se usa en las pruebas del ViewModel. */
class InMemoryChromaticReferenceRepository(
    initial: Double = TuningProfile.DEFAULT_REFERENCE_HZ,
) : ChromaticReferenceRepository {

    private val state = MutableStateFlow(initial)
    override val referenceA4Hz: StateFlow<Double> = state.asStateFlow()

    override suspend fun setReferenceA4Hz(referenceHz: Double) {
        state.value = referenceHz
    }
}
