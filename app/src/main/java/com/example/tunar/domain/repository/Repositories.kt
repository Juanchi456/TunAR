package com.example.tunar.domain.repository

import com.example.tunar.domain.model.DetectionConfig
import com.example.tunar.domain.model.PitchSample
import com.example.tunar.domain.model.SampleRateMeasurement
import com.example.tunar.domain.model.TuningProfile
import kotlinx.coroutines.flow.Flow

/**
 * Fuente de audio analizado. El audio se procesa en memoria y nunca se guarda ni se transmite.
 * El micrófono está abierto solo mientras haya alguien recolectando el flujo.
 */
interface AudioRepository {
    /** Flujo continuo de análisis. Falla con [com.example.tunar.domain.model.AudioCaptureException]. */
    fun pitchSamples(config: DetectionConfig): Flow<PitchSample>

    /** Mide la tasa de muestreo real del micrófono durante [durationMillis]. */
    suspend fun measureSampleRate(nominalRate: Int, durationMillis: Long): SampleRateMeasurement
}

/**
 * Tono de referencia: suena como una cuerda pulsada en la frecuencia pedida, como guía de oído.
 */
interface ReferenceTonePlayer {
    /**
     * Reproduce el tono y suspende hasta que termina de sonar. Cancelar la corrutina lo corta.
     * Si el dispositivo no puede reproducir audio, vuelve sin sonar.
     */
    suspend fun play(frequencyHz: Double)
}

/**
 * Perfiles de afinación (RF04).
 *
 * Hay tres tipos: los presets incluidos (fijos, de solo lectura), los perfiles que guarda
 * el usuario y el **perfil de trabajo** del Modo Pro, que es el que usa el afinador y se
 * edita en el momento. Los dos últimos se conservan al cerrar la app.
 */
interface TuningProfileRepository {
    /** Presets incluidos en la app. */
    val builtInPresets: List<TuningProfile>

    /** Perfiles guardados por el usuario, ordenados por nombre. */
    fun observeSavedProfiles(): Flow<List<TuningProfile>>

    /** Perfil guardado con ese nombre, sin distinguir mayúsculas. */
    suspend fun findSavedByName(name: String): TuningProfile?

    /** Crea o reemplaza (según el id) un perfil guardado. */
    suspend fun saveProfile(profile: TuningProfile)

    suspend fun deleteProfile(id: String)

    /** Perfil de trabajo del Modo Pro (RF03: se restaura al volver al Modo Pro y al reabrir la app). */
    fun observeActiveProProfile(): Flow<TuningProfile>

    suspend fun getActiveProProfile(): TuningProfile

    suspend fun setActiveProProfile(profile: TuningProfile)
}

/**
 * Configuración de detección vigente (resultado de la calibración). Se conserva al cerrar la
 * app; si nunca se calibró, son los valores por defecto de [DetectionConfig].
 */
interface DetectionConfigRepository {
    val config: Flow<DetectionConfig>

    /** Falla con [com.example.tunar.domain.model.SettingsStorageException] si no se puede guardar. */
    suspend fun update(config: DetectionConfig)
}

/**
 * Referencia (La4) del afinador cromático, independiente de los perfiles del Modo Pro. Se
 * conserva al cerrar la app; si nunca se cambió, es [com.example.tunar.domain.model.TuningProfile.DEFAULT_REFERENCE_HZ].
 */
interface ChromaticReferenceRepository {
    val referenceA4Hz: Flow<Double>

    /** Falla con [com.example.tunar.domain.model.SettingsStorageException] si no se puede guardar. */
    suspend fun setReferenceA4Hz(referenceHz: Double)
}

/**
 * Informes de cierres inesperados de la app. Solo se generan en las versiones de prueba (debug),
 * para diagnosticar equipos a los que no hay acceso por USB.
 */
interface CrashReportRepository {
    /** Informe del último cierre inesperado que todavía no se descartó, o `null` si no hay. */
    suspend fun pendingReport(): String?

    /** Descarta el informe pendiente: no se vuelve a ofrecer. */
    suspend fun clear()
}
