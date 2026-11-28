package com.example.tunar.domain.share

import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.ProfileName
import com.example.tunar.domain.model.StringConfig
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.model.TuningSystem
import java.util.zip.CRC32
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.roundToInt

/**
 * Código para compartir un perfil (RF05): un texto corto que se puede mandar por cualquier
 * app (mensajería, mail) y pegar en TunAR para crear un perfil nuevo. No usa la red.
 *
 * Formato de la versión 1: `TUNAR1-` seguido de los bytes en Base64 URL sin relleno.
 *
 * | Bytes | Contenido |
 * |---|---|
 * | 2 | referencia del La4 en décimas de Hz (4000 a 4800) |
 * | 1 | sistema de afinación (0 igual, 1 justa, 2 pitagórica) |
 * | 1 | tónica (0 = C … 11 = B) |
 * | 1 | cantidad de cuerdas (4 a 8) |
 * | 3 por cuerda | número MIDI (1 byte) y ajuste en décimas de céntimo (2 bytes con signo) |
 * | 1 + n | largo y bytes UTF-8 del nombre |
 * | 2 | control: CRC-32 de todo lo anterior, recortado a 16 bits |
 *
 * Viaja solo el contenido musical y el nombre: no el id, las fechas ni la configuración de
 * detección (que depende de cada teléfono). Importar crea siempre un perfil nuevo.
 */
@OptIn(ExperimentalEncodingApi::class)
object ProfileShareCode {

    const val CURRENT_VERSION = 1
    private const val PREFIX = "TUNAR"
    private val base64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

    /** Busca un código dentro de un texto (por ejemplo, un mensaje reenviado). */
    private val pattern = Regex("""TUNAR(\d+)-([A-Za-z0-9_-]+)""", RegexOption.IGNORE_CASE)

    sealed interface DecodeError {
        /** No hay nada con forma de código TunAR. */
        data object NotACode : DecodeError

        /** Código de una versión más nueva de la app. */
        data class UnsupportedVersion(val version: Int) : DecodeError

        /** El código está incompleto o se copió mal (no coincide el control). */
        data object Corrupted : DecodeError

        /** El código se leyó bien pero sus valores no forman un perfil válido. */
        data object InvalidContent : DecodeError
    }

    sealed interface DecodeResult {
        data class Success(val profile: TuningProfile) : DecodeResult
        data class Failure(val error: DecodeError) : DecodeResult
    }

    fun encode(profile: TuningProfile): String {
        val out = ArrayList<Byte>()
        fun u8(v: Int) = out.add(v.toByte())
        fun u16(v: Int) { u8(v shr 8 and 0xFF); u8(v and 0xFF) }

        u16((profile.referenceA4Hz * 10).roundToInt())
        u8(systemCode(profile.tuningSystem))
        u8(profile.tonic.ordinal)
        u8(profile.strings.size)
        profile.strings.forEach {
            u8(it.pitch.midiNumber)
            u16((it.centsOffset * 10).roundToInt() and 0xFFFF)
        }
        val name = profile.name.encodeToByteArray().take(255)
        u8(name.size)
        out.addAll(name)
        u16(checksum(out.toByteArray()))
        return "$PREFIX$CURRENT_VERSION-" + base64.encode(out.toByteArray())
    }

    /**
     * Lee un código. El perfil que devuelve tiene id vacío: quien lo guarde le asigna uno.
     */
    fun decode(text: String): DecodeResult {
        val match = pattern.find(text)
            ?: return DecodeResult.Failure(DecodeError.NotACode)
        val version = match.groupValues[1].toIntOrNull() ?: Int.MAX_VALUE
        if (version != CURRENT_VERSION) {
            return DecodeResult.Failure(
                if (version > CURRENT_VERSION) DecodeError.UnsupportedVersion(version) else DecodeError.NotACode,
            )
        }
        val bytes = runCatching { base64.decode(match.groupValues[2]) }.getOrNull()
            ?: return DecodeResult.Failure(DecodeError.Corrupted)
        if (bytes.size < 3) return DecodeResult.Failure(DecodeError.Corrupted)

        val body = bytes.copyOfRange(0, bytes.size - 2)
        val storedCheck = (bytes[bytes.size - 2].toInt() and 0xFF shl 8) or (bytes[bytes.size - 1].toInt() and 0xFF)
        if (storedCheck != checksum(body)) return DecodeResult.Failure(DecodeError.Corrupted)

        return runCatching { readBody(body) }
            .fold(
                onSuccess = { it?.let { p -> DecodeResult.Success(p) } ?: DecodeResult.Failure(DecodeError.InvalidContent) },
                // Un código con control correcto pero valores imposibles (o truncado a propósito).
                onFailure = { DecodeResult.Failure(DecodeError.InvalidContent) },
            )
    }

    private fun readBody(body: ByteArray): TuningProfile? {
        var i = 0
        fun u8(): Int = body[i++].toInt() and 0xFF
        fun u16(): Int = (u8() shl 8) or u8()

        val reference = u16() / 10.0
        val system = systemFromCode(u8()) ?: return null
        val tonic = NoteName.entries.getOrNull(u8()) ?: return null
        val count = u8()
        if (count !in TuningProfile.MIN_STRINGS..TuningProfile.MAX_STRINGS) return null
        val strings = List(count) {
            val midi = u8()
            val cents = u16().toShort() / 10.0
            StringConfig(Pitch.fromMidi(midi), cents)
        }
        val nameLength = u8()
        if (i + nameLength != body.size) return null
        val name = ProfileName.normalize(body.copyOfRange(i, i + nameLength).decodeToString())
        if (ProfileName.validate(name) != null) return null
        // El constructor valida rangos de cuerdas, referencia y ajustes.
        return TuningProfile(
            id = "",
            name = name,
            strings = strings,
            referenceA4Hz = reference,
            tuningSystem = system,
            tonic = tonic,
        )
    }

    /** Códigos fijos: no dependen del orden del enum, así un código viejo sigue valiendo. */
    private fun systemCode(system: TuningSystem): Int = when (system) {
        TuningSystem.EQUAL_TEMPERAMENT -> 0
        TuningSystem.JUST_INTONATION -> 1
        TuningSystem.PYTHAGOREAN -> 2
    }

    private fun systemFromCode(code: Int): TuningSystem? = when (code) {
        0 -> TuningSystem.EQUAL_TEMPERAMENT
        1 -> TuningSystem.JUST_INTONATION
        2 -> TuningSystem.PYTHAGOREAN
        else -> null
    }

    private fun checksum(bytes: ByteArray): Int =
        (CRC32().apply { update(bytes) }.value and 0xFFFF).toInt()
}
