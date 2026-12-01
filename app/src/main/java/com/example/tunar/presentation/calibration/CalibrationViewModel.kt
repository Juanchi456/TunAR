package com.example.tunar.presentation.calibration

import android.os.Build
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tunar.domain.calibration.CalibrationStats
import com.example.tunar.domain.calibration.CalibrationSummary
import com.example.tunar.domain.calibration.FrameKind
import com.example.tunar.domain.calibration.ReadingKind
import com.example.tunar.domain.model.DetectionConfig
import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.PitchEstimate
import com.example.tunar.domain.model.PitchFrame
import com.example.tunar.domain.model.SampleRateMeasurement
import com.example.tunar.domain.model.SettingsStorageException
import com.example.tunar.domain.music.TuningMath
import com.example.tunar.domain.repository.AudioRepository
import com.example.tunar.domain.repository.DetectionConfigRepository
import com.example.tunar.domain.usecase.ObservePitchUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LiveSignal { IDLE, SILENCE, UNCLEAR, PITCHED }

data class CalibrationUiState(
    val config: DetectionConfig,
    val permissionGranted: Boolean = false,
    val running: Boolean = false,
    val expectedPitch: Pitch = Pitch(NoteName.A, 2),
    val liveSignal: LiveSignal = LiveSignal.IDLE,
    val liveFrequencyHz: Double? = null,
    val liveCentsFromExpected: Double? = null,
    val liveKind: ReadingKind? = null,
    val liveLevelDb: Double? = null,
    val summary: CalibrationSummary = CalibrationSummary.EMPTY,
    val measuringSampleRate: Boolean = false,
    val sampleRateMeasurement: SampleRateMeasurement? = null,
    val error: String? = null,
) {
    /** Latencia estimada: media ventana hasta que domina la nota nueva + 2 hops de confirmación + proceso. */
    val estimatedLatencyP95Millis: Double?
        get() = summary.pipelineP95Millis?.let { config.windowMillis / 2 + 2 * config.hopMillis + it }
}

/**
 * Banco de calibración en el dispositivo (paso 3 del plan de la Fase 1).
 *
 * Permite variar algoritmo, buffer, hop y umbrales mientras suena una fuente conocida
 * ([CalibrationUiState.expectedPitch]), y mide precisión, estabilidad, errores de octava,
 * tiempos de proceso y la tasa de muestreo real. La configuración elegida queda vigente
 * para el afinador a través de [DetectionConfigRepository].
 */
@HiltViewModel
class CalibrationViewModel @Inject constructor(
    private val observePitch: ObservePitchUseCase,
    private val audioRepository: AudioRepository,
    private val configRepository: DetectionConfigRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CalibrationUiState(config = DetectionConfig()))
    val state: StateFlow<CalibrationUiState> = _state.asStateFlow()

    init {
        // La configuración guardada llega de DataStore; mientras tanto se muestran los valores por defecto.
        viewModelScope.launch {
            _state.update { it.copy(config = configRepository.config.first()) }
        }
    }

    private var captureJob: Job? = null
    private var stats = newStats()
    private var framesSinceSummary = 0

    fun onPermissionChecked(granted: Boolean) {
        _state.update { it.copy(permissionGranted = granted) }
        if (!granted) stop()
    }

    fun start() {
        if (!_state.value.permissionGranted || captureJob?.isActive == true) return
        _state.update { it.copy(running = true, error = null) }
        captureJob = viewModelScope.launch {
            observePitch.frames(_state.value.config)
                .catch { e -> _state.update { it.copy(error = e.message ?: e.toString(), running = false) } }
                .collect(::onFrame)
        }
    }

    fun stop() {
        captureJob?.cancel()
        captureJob = null
        _state.update { it.copy(running = false, liveSignal = LiveSignal.IDLE, summary = stats.summary()) }
    }

    fun resetStats() {
        stats = newStats()
        framesSinceSummary = 0
        _state.update { it.copy(summary = CalibrationSummary.EMPTY) }
    }

    fun onExpectedPitchChanged(semitones: Int) {
        val next = _state.value.expectedPitch.transpose(semitones)
        if (!Pitch.isSupported(next)) return
        _state.update { it.copy(expectedPitch = next) }
        resetStats()
    }

    /** Vuelve a los parámetros por defecto, conservando la corrección de tasa medida en este teléfono. */
    fun onRestoreDefaults() =
        onConfigChanged(DetectionConfig(sampleRateCorrection = _state.value.config.sampleRateCorrection))

    fun onConfigChanged(config: DetectionConfig) {
        val wasRunning = captureJob?.isActive == true
        stop()
        viewModelScope.launch {
            try {
                configRepository.update(config)
            } catch (e: SettingsStorageException) {
                _state.update { it.copy(error = "No se pudo guardar la configuración.") }
            }
        }
        _state.update { it.copy(config = config) }
        resetStats()
        if (wasRunning) start()
    }

    fun measureSampleRate() {
        stop()
        _state.update { it.copy(measuringSampleRate = true, error = null) }
        viewModelScope.launch {
            val result = runCatching {
                audioRepository.measureSampleRate(_state.value.config.sampleRate, MEASURE_MILLIS)
            }
            _state.update {
                it.copy(
                    measuringSampleRate = false,
                    sampleRateMeasurement = result.getOrNull() ?: it.sampleRateMeasurement,
                    error = result.exceptionOrNull()?.let { e -> e.message ?: e.toString() },
                )
            }
        }
    }

    fun applySampleRateCorrection() {
        val m = _state.value.sampleRateMeasurement ?: return
        if (m.nominalRate != _state.value.config.sampleRate) return
        onConfigChanged(_state.value.config.copy(sampleRateCorrection = m.correctionFactor))
    }

    fun clearSampleRateCorrection() =
        onConfigChanged(_state.value.config.copy(sampleRateCorrection = 1.0))

    /** Texto para pegar en el informe de pruebas. */
    fun buildReport(): String {
        val s = _state.value
        val c = s.config
        val sum = stats.summary() // incluye las lecturas posteriores al último refresco de pantalla
        fun f(v: Double?, d: Int = 2) = v?.let { String.format(Locale.ROOT, "%.${d}f", it) } ?: "—"
        return buildString {
            appendLine("TunAR · Calibración · ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(Date())}")
            appendLine("Dispositivo: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})")
            appendLine("Algoritmo: ${c.algorithm.label} · umbral ${f(c.algorithmThreshold)} · prob. mín. ${f(c.minProbability)}")
            appendLine("Tasa: ${c.sampleRate} Hz · buffer ${c.bufferSize} (${f(c.windowMillis, 0)} ms) · hop ${c.hopSize} (${f(c.hopMillis, 1)} ms)")
            appendLine("Silencio < ${f(c.silenceThresholdDb, 0)} dBFS · corrección de tasa ×${f(c.sampleRateCorrection, 6)}")
            s.sampleRateMeasurement?.let {
                appendLine("Tasa medida: ${f(it.measuredRate, 1)} Hz (${it.method}, ${it.durationMillis} ms) → error ${f(it.errorCents)} ¢")
            }
            appendLine("Nota esperada: ${s.expectedPitch} (${f(TuningMath.frequencyOf(s.expectedPitch, 440.0))} Hz)")
            appendLine("Duración: ${f(sum.durationSeconds, 1)} s · ventanas: ${sum.frames} · con altura ${f(sum.pitchedFramesPct, 1)} % · sin altura ${f(sum.unpitchedFramesPct, 1)} % · silencio ${f(sum.silentFramesPct, 1)} %")
            appendLine("Nivel con señal: ${f(sum.signalLevelDb, 1)} dBFS · nivel en silencio: ${f(sum.silenceLevelDb, 1)} dBFS · avisos de señal poco clara: ${sum.unclearShownCount}")
            appendLine("Lecturas: ${sum.readings} (nota correcta ${sum.correctReadings})")
            appendLine("Error medio: ${f(sum.meanErrorCents)} ¢ · desvío ${f(sum.stdDevCents)} ¢ · desvío último segundo ${f(sum.recentStdDevCents)} ¢")
            appendLine("Dentro de ±2 ¢: ${f(sum.within2CentsPct, 1)} % · ±5 ¢: ${f(sum.within5CentsPct, 1)} % · ±8 ¢: ${f(sum.within8CentsPct, 1)} %")
            appendLine("Errores de octava: ${f(sum.octaveErrorPct, 1)} % · otra nota: ${f(sum.otherNotePct, 1)} %")
            appendLine("Proceso p95: ${f(sum.processingP95Millis)} ms · pipeline p95: ${f(sum.pipelineP95Millis)} ms · latencia estimada p95: ${f(s.estimatedLatencyP95Millis, 0)} ms")
        }
    }

    private fun onFrame(frame: PitchFrame) {
        val kind = when {
            frame.isSilent -> FrameKind.SILENT
            frame.isPitched -> FrameKind.PITCHED
            else -> FrameKind.UNPITCHED
        }
        stats.addFrame(kind, frame.sample.levelDb, frame.sample.capturedAtNanos)
        frame.estimate?.let(::onEstimate)
        if (++framesSinceSummary >= SUMMARY_EVERY_FRAMES) {
            framesSinceSummary = 0
            _state.update { it.copy(summary = stats.summary()) }
        }
    }

    private fun onEstimate(estimate: PitchEstimate) {
        val sample = estimate.sample
        when (estimate) {
            is PitchEstimate.Silence -> _state.update {
                it.copy(liveSignal = LiveSignal.SILENCE, liveFrequencyHz = null, liveCentsFromExpected = null,
                    liveKind = null, liveLevelDb = sample.levelDb)
            }
            is PitchEstimate.Unclear -> {
                if (_state.value.liveSignal != LiveSignal.UNCLEAR) stats.addUnclearShown()
                _state.update {
                    it.copy(liveSignal = LiveSignal.UNCLEAR, liveFrequencyHz = null, liveCentsFromExpected = null,
                        liveKind = null, liveLevelDb = sample.levelDb)
                }
            }
            is PitchEstimate.Pitched -> {
                val pipelineMs = (SystemClock.elapsedRealtimeNanos() - sample.capturedAtNanos) / 1e6
                val kind = stats.add(estimate.frequencyHz, sample.processingNanos / 1e6, pipelineMs)
                val expectedHz = TuningMath.frequencyOf(_state.value.expectedPitch, 440.0)
                _state.update {
                    it.copy(
                        liveSignal = LiveSignal.PITCHED,
                        liveFrequencyHz = estimate.frequencyHz,
                        liveCentsFromExpected = TuningMath.centsBetween(estimate.frequencyHz, expectedHz),
                        liveKind = kind,
                        liveLevelDb = sample.levelDb,
                    )
                }
            }
        }
    }

    private fun newStats() = CalibrationStats(_state.value.expectedPitch, 440.0)

    override fun onCleared() {
        captureJob?.cancel()
    }

    private companion object {
        const val MEASURE_MILLIS = 10_000L
        /** Refresco de las métricas en pantalla: ~4 veces por segundo con hop de 1024. */
        const val SUMMARY_EVERY_FRAMES = 10
    }
}
