package com.example.tunar.domain.signal

import com.example.tunar.domain.model.TunerReading
import com.example.tunar.domain.model.TuningStatus
import com.example.tunar.domain.music.TuningMath
import kotlin.math.abs

/**
 * Recuerda qué cuerdas ya quedaron afinadas mientras el usuario está en la pantalla del afinador.
 *
 * Una cuerda se marca cuando las lecturas la muestran afinada sin interrupción durante
 * [holdNanos] (0,5 s por defecto, unas 20 ventanas de 23 ms). Una sola lectura dentro de la
 * tolerancia no alcanza, porque la aguja pasa por el centro mientras se gira la clavija.
 *
 * La marca se conserva aunque la cuerda se desafine después: solo se borra con [reset], al salir
 * de la pantalla. Cada marca guarda la frecuencia objetivo con la que se afinó, para no mostrar
 * afinada una cuerda cuyo objetivo cambió (otro preset, otra nota, otra referencia).
 *
 * No es thread-safe: cada pantalla usa su propia instancia.
 */
class TunedStringsTracker(private val holdNanos: Long = DEFAULT_HOLD_NANOS) {

    private data class Mark(val stringIndex: Int, val targetFrequencyHz: Double)

    private var marks = emptySet<Mark>()
    private var streak: Mark? = null
    private var streakStartNanos = 0L
    private var lastCapturedAtNanos: Long? = null

    /**
     * Procesa la lectura de la ventana capturada en [capturedAtNanos] (reloj monotónico).
     *
     * La misma ventana puede volver a analizarse si cambia el perfil o la cuerda fijada: en ese
     * caso no se tiene en cuenta, para que no sume tiempo ni corte la racha.
     */
    fun onReading(reading: TunerReading, capturedAtNanos: Long) {
        val last = lastCapturedAtNanos
        if (last != null && capturedAtNanos <= last) return
        lastCapturedAtNanos = capturedAtNanos

        val inTune = (reading as? TunerReading.Detected)?.takeIf { it.status == TuningStatus.IN_TUNE }
        if (inTune == null) {
            streak = null
            return
        }
        val mark = Mark(inTune.targetStringIndex, inTune.targetFrequencyHz)
        if (mark != streak) {
            streak = mark
            streakStartNanos = capturedAtNanos
        } else if (capturedAtNanos - streakStartNanos >= holdNanos) {
            marks = marks + mark
        }
    }

    /** El audio se cortó (permiso, error, reinicio del micrófono): la racha vuelve a empezar. */
    fun interrupt() {
        streak = null
    }

    /** Se salió de la pantalla: se olvidan todas las marcas. */
    fun reset() {
        marks = emptySet()
        streak = null
        lastCapturedAtNanos = null
    }

    /** Índices de las cuerdas marcadas cuyo objetivo actual ([targetFrequenciesHz]) sigue siendo el mismo. */
    fun tunedIndices(targetFrequenciesHz: List<Double>): Set<Int> =
        marks.filter { mark ->
            val current = targetFrequenciesHz.getOrNull(mark.stringIndex) ?: return@filter false
            abs(TuningMath.centsBetween(current, mark.targetFrequencyHz)) < SAME_TARGET_CENTS
        }.mapTo(mutableSetOf()) { it.stringIndex }

    companion object {
        const val DEFAULT_HOLD_NANOS = 500_000_000L

        /** Margen para comparar objetivos calculados de nuevo (redondeo de punto flotante). */
        private const val SAME_TARGET_CENTS = 0.01
    }
}
