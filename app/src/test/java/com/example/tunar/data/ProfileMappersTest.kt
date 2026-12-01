package com.example.tunar.data

import com.example.tunar.data.local.ProfileWithStrings
import com.example.tunar.data.local.toDomainOrNull
import com.example.tunar.data.local.toEntity
import com.example.tunar.data.local.toStringEntities
import com.example.tunar.domain.model.BuiltInPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Conversión entre las filas de Room y el modelo del dominio. */
class ProfileMappersTest {

    private val preset = BuiltInPresets.OPEN_D.copy(id = "p1", name = "Slide")
    private val row = ProfileWithStrings(preset.toEntity(), preset.toStringEntities())

    @Test
    fun `una fila valida vuelve al mismo perfil`() {
        assertEquals(preset, row.toDomainOrNull())
    }

    @Test
    fun `una fila danada se descarta en lugar de cerrar la app`() {
        // Tónica fuera de 0..11.
        assertNull(row.copy(profile = row.profile.copy(tonic = 12)).toDomainOrNull())
        // Referencia fuera de 400–480 Hz.
        assertNull(row.copy(profile = row.profile.copy(referenceHz = 300.0)).toDomainOrNull())
        // Nota fuera del rango B0–E5 (MIDI 100 = E7).
        val badString = row.strings.mapIndexed { i, s -> if (i == 0) s.copy(midi = 100) else s }
        assertNull(row.copy(strings = badString).toDomainOrNull())
        // Menos de 4 cuerdas.
        assertNull(row.copy(strings = row.strings.take(3)).toDomainOrNull())
    }

    @Test
    fun `las cuerdas se ordenan por posicion`() {
        val shuffled = row.copy(strings = row.strings.reversed())
        assertEquals(preset.strings, shuffled.toDomainOrNull()?.strings)
    }
}
