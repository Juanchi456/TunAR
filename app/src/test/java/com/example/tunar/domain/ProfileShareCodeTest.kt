package com.example.tunar.domain

import com.example.tunar.domain.model.BuiltInPresets
import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.StringConfig
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.model.TuningSystem
import com.example.tunar.domain.share.ProfileShareCode
import com.example.tunar.domain.share.ProfileShareCode.DecodeError
import com.example.tunar.domain.share.ProfileShareCode.DecodeResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

class ProfileShareCodeTest {

    private fun roundTrip(profile: TuningProfile): TuningProfile {
        val result = ProfileShareCode.decode(ProfileShareCode.encode(profile))
        return (result as DecodeResult.Success).profile
    }

    private fun assertSameProfile(expected: TuningProfile, actual: TuningProfile) {
        assertEquals(expected.name, actual.name)
        assertTrue("$expected\n$actual", expected.hasSameTuningAs(actual))
        assertEquals(expected.tonic, actual.tonic)
    }

    private fun error(text: String) = (ProfileShareCode.decode(text) as DecodeResult.Failure).error

    /** Criterio de calidad del plan: exportar e importar devuelve un perfil idéntico. */
    @Test
    fun `exportar e importar devuelve el mismo perfil`() {
        BuiltInPresets.ALL.forEach { assertSameProfile(it, roundTrip(it)) }

        val bass = TuningProfile(
            id = "x",
            name = "Bajo 5 · 432 ñandú",
            strings = listOf(
                StringConfig(Pitch(NoteName.B, 0), -50.0),
                StringConfig(Pitch(NoteName.E, 1), 50.0),
                StringConfig(Pitch(NoteName.A, 1), 0.1),
                StringConfig(Pitch(NoteName.D, 2), -0.1),
                StringConfig(Pitch(NoteName.G, 2), 12.3),
            ),
            referenceA4Hz = 432.0,
            tuningSystem = TuningSystem.PYTHAGOREAN,
            tonic = NoteName.G,
        )
        assertSameProfile(bass, roundTrip(bass))

        val eight = BuiltInPresets.STANDARD.withAddedString().withAddedString()
            .withTuningSystem(TuningSystem.JUST_INTONATION).withReference(400.0).copy(name = "8 cuerdas")
        assertSameProfile(eight, roundTrip(eight))
        assertSameProfile(eight.withReference(480.0), roundTrip(eight.withReference(480.0)))
        assertSameProfile(eight.withReference(441.7), roundTrip(eight.withReference(441.7)))
    }

    @Test
    fun `formato y largo del codigo`() {
        val code = ProfileShareCode.encode(BuiltInPresets.DROP_D.copy(name = "Mi Drop D"))
        assertTrue(code, code.matches(Regex("TUNAR1-[A-Za-z0-9_-]+")))
        assertTrue("Largo ${code.length}", code.length < 60)
        // El importado no trae id: lo asigna quien lo guarda.
        assertEquals("", roundTrip(BuiltInPresets.DROP_D).id)
    }

    @Test
    fun `encuentra el codigo dentro de un mensaje`() {
        val code = ProfileShareCode.encode(BuiltInPresets.OPEN_D)
        val message = "Afinación «Open D» para TunAR: $code\nProbala en el ensayo."
        assertSameProfile(BuiltInPresets.OPEN_D, (ProfileShareCode.decode(message) as DecodeResult.Success).profile)
        // El prefijo no distingue mayúsculas y se ignoran los espacios alrededor.
        val typed = "  tunar1-" + code.removePrefix("TUNAR1-") + "  "
        assertSameProfile(BuiltInPresets.OPEN_D, (ProfileShareCode.decode(typed) as DecodeResult.Success).profile)
    }

    @Test
    fun `errores al importar`() {
        val code = ProfileShareCode.encode(BuiltInPresets.STANDARD)
        assertEquals(DecodeError.NotACode, error(""))
        assertEquals(DecodeError.NotACode, error("hola"))
        assertEquals(DecodeError.UnsupportedVersion(2), error(code.replace("TUNAR1-", "TUNAR2-")))
        // Truncado o con un carácter cambiado: no coincide el control.
        assertEquals(DecodeError.Corrupted, error(code.dropLast(3)))
        val last = code.last()
        assertEquals(DecodeError.Corrupted, error(code.dropLast(1) + if (last == 'A') 'B' else 'A'))
    }

    @OptIn(ExperimentalEncodingApi::class)
    @Test
    fun `codigo bien formado con valores imposibles`() {
        // Referencia 300 Hz, 6 cuerdas, nombre vacío: el control coincide pero el contenido no vale.
        fun codeFor(body: ByteArray): String {
            val crc = java.util.zip.CRC32().apply { update(body) }.value.toInt() and 0xFFFF
            val bytes = body + byteArrayOf((crc shr 8).toByte(), crc.toByte())
            return "TUNAR1-" + Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(bytes)
        }
        val strings = listOf(40, 45, 50, 55, 59, 64).flatMap { listOf(it.toByte(), 0, 0) }.toByteArray()
        val valid = byteArrayOf(0x11, 0x30, 0, 4, 6) + strings + byteArrayOf(1, 'x'.code.toByte())
        assertTrue(ProfileShareCode.decode(codeFor(valid)) is DecodeResult.Success)

        val badReference = byteArrayOf(0x0B, 0xB8.toByte(), 0, 4, 6) + strings + byteArrayOf(1, 'x'.code.toByte())
        assertEquals(DecodeError.InvalidContent, error(codeFor(badReference)))
        val badSystem = byteArrayOf(0x11, 0x30, 9, 4, 6) + strings + byteArrayOf(1, 'x'.code.toByte())
        assertEquals(DecodeError.InvalidContent, error(codeFor(badSystem)))
        val emptyName = byteArrayOf(0x11, 0x30, 0, 4, 6) + strings + byteArrayOf(0)
        assertEquals(DecodeError.InvalidContent, error(codeFor(emptyName)))
        val truncated = byteArrayOf(0x11, 0x30, 0, 4, 6) + strings.copyOf(6)
        assertEquals(DecodeError.InvalidContent, error(codeFor(truncated)))
    }
}
