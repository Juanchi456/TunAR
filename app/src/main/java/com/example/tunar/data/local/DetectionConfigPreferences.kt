package com.example.tunar.data.local

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.tunar.domain.model.DetectionConfig
import com.example.tunar.domain.model.PitchAlgorithm

/**
 * Cómo se guarda la [DetectionConfig] en DataStore (pares clave-valor).
 *
 * Reglas:
 * - Si no hay nada guardado (nunca se calibró) se usan los valores por defecto del dominio.
 *   Así, cambiar un valor por defecto en el código llega a quien no lo modificó.
 * - Si un valor guardado falta o no es válido (por ejemplo, de una versión anterior) se usa el
 *   valor por defecto de ese campo; si la combinación no es válida, la configuración por defecto.
 * - [SCHEMA_VERSION] permite migrar lo guardado. Versión 2 (01/12): el umbral de silencio por
 *   defecto pasó de −50 a −42 dBFS. Una configuración de la versión 1 con −50 lo tenía por ser
 *   el valor por defecto de entonces (la calibración guarda la configuración completa al cambiar
 *   cualquier cosa), así que pasa al nuevo valor; si tenía otro, se respeta.
 */
internal object DetectionConfigPreferences {

    const val SCHEMA_VERSION = 2

    /** Umbral de silencio por defecto de la versión 1. */
    private const val V1_DEFAULT_SILENCE_THRESHOLD_DB = -50.0

    private val VERSION = intPreferencesKey("schema_version")
    private val ALGORITHM = stringPreferencesKey("algorithm")
    private val SAMPLE_RATE = intPreferencesKey("sample_rate")
    private val BUFFER_SIZE = intPreferencesKey("buffer_size")
    private val HOP_SIZE = intPreferencesKey("hop_size")
    private val ALGORITHM_THRESHOLD = doublePreferencesKey("algorithm_threshold")
    private val MIN_PROBABILITY = doublePreferencesKey("min_probability")
    private val SILENCE_THRESHOLD_DB = doublePreferencesKey("silence_threshold_db")
    private val SAMPLE_RATE_CORRECTION = doublePreferencesKey("sample_rate_correction")

    fun read(prefs: Preferences): DetectionConfig {
        val version = prefs[VERSION] ?: return DetectionConfig()
        val defaults = DetectionConfig()
        val silence = prefs[SILENCE_THRESHOLD_DB]
            ?.takeUnless { version < 2 && it == V1_DEFAULT_SILENCE_THRESHOLD_DB }
        val algorithm = algorithmFromCode(prefs[ALGORITHM]) ?: defaults.algorithm
        return runCatching {
            DetectionConfig(
                algorithm = algorithm,
                sampleRate = prefs[SAMPLE_RATE] ?: defaults.sampleRate,
                bufferSize = prefs[BUFFER_SIZE] ?: defaults.bufferSize,
                hopSize = prefs[HOP_SIZE] ?: defaults.hopSize,
                algorithmThreshold = prefs[ALGORITHM_THRESHOLD] ?: algorithm.defaultThreshold,
                minProbability = prefs[MIN_PROBABILITY] ?: defaults.minProbability,
                silenceThresholdDb = silence ?: defaults.silenceThresholdDb,
                sampleRateCorrection = prefs[SAMPLE_RATE_CORRECTION]?.takeIf { it in 0.9..1.1 } ?: 1.0,
            )
        }.getOrDefault(defaults)
    }

    fun write(prefs: MutablePreferences, config: DetectionConfig) {
        prefs[VERSION] = SCHEMA_VERSION
        prefs[ALGORITHM] = algorithmCode(config.algorithm)
        prefs[SAMPLE_RATE] = config.sampleRate
        prefs[BUFFER_SIZE] = config.bufferSize
        prefs[HOP_SIZE] = config.hopSize
        prefs[ALGORITHM_THRESHOLD] = config.algorithmThreshold
        prefs[MIN_PROBABILITY] = config.minProbability
        prefs[SILENCE_THRESHOLD_DB] = config.silenceThresholdDb
        prefs[SAMPLE_RATE_CORRECTION] = config.sampleRateCorrection
    }

    /** Códigos estables: renombrar el enum no cambia lo guardado. */
    private fun algorithmCode(algorithm: PitchAlgorithm): String = when (algorithm) {
        PitchAlgorithm.YIN -> "YIN"
        PitchAlgorithm.FAST_YIN -> "FAST_YIN"
        PitchAlgorithm.MPM -> "MPM"
    }

    private fun algorithmFromCode(code: String?): PitchAlgorithm? = when (code) {
        "YIN" -> PitchAlgorithm.YIN
        "FAST_YIN" -> PitchAlgorithm.FAST_YIN
        "MPM" -> PitchAlgorithm.MPM
        else -> null
    }
}
