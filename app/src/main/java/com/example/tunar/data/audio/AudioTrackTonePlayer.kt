package com.example.tunar.data.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import com.example.tunar.domain.repository.ReferenceTonePlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/**
 * Reproduce el tono de [PluckedStringSynth] con `AudioTrack` en modo estático: el sonido entero
 * (2,5 s, unos 220 KB) se calcula y se copia antes de empezar, así que no hay cortes.
 *
 * Usa la tasa nativa de salida del equipo para que el sistema no tenga que remuestrear, y el
 * volumen de multimedia (`USAGE_MEDIA`).
 */
class AudioTrackTonePlayer(
    private val synth: PluckedStringSynth = PluckedStringSynth(),
) : ReferenceTonePlayer {

    override suspend fun play(frequencyHz: Double) {
        withContext(Dispatchers.Default) { playOn(frequencyHz) }
    }

    private suspend fun playOn(frequencyHz: Double) {
        val sampleRate = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC)
            .takeIf { it > 0 } ?: FALLBACK_SAMPLE_RATE
        val pcm = synth.render(frequencyHz, sampleRate).toPcm16()

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size * Short.SIZE_BYTES)
                .build()
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo crear el AudioTrack", e)
            return
        }

        try {
            // En modo estático el AudioTrack queda en STATE_NO_STATIC_DATA hasta que se escribe
            // el sonido: el estado se comprueba después de escribir.
            val written = track.write(pcm, 0, pcm.size)
            if (written != pcm.size || track.state != AudioTrack.STATE_INITIALIZED) {
                Log.w(TAG, "No se pudo cargar el tono (escrito $written, estado ${track.state})")
                return
            }
            track.play()
            // Espera a que el cabezal llegue al final; el límite evita quedar colgado si el equipo
            // no informa la posición.
            val expectedMillis = pcm.size * 1000L / sampleRate
            withTimeoutOrNull(expectedMillis + END_MARGIN_MILLIS) {
                while (track.playbackHeadPosition < pcm.size) delay(POLL_MILLIS)
            }
        } finally {
            // También corre al cancelar: corta el sonido en el momento.
            if (track.state == AudioTrack.STATE_INITIALIZED && track.playState != AudioTrack.PLAYSTATE_STOPPED) {
                track.stop()
            }
            track.release()
        }
    }

    private fun FloatArray.toPcm16(): ShortArray =
        ShortArray(size) { i -> (this[i] * Short.MAX_VALUE).roundToInt().coerceIn(-32_768, 32_767).toShort() }

    private companion object {
        const val TAG = "TunAR-Audio"
        const val FALLBACK_SAMPLE_RATE = 44_100
        const val POLL_MILLIS = 20L
        const val END_MARGIN_MILLIS = 500L
    }
}
