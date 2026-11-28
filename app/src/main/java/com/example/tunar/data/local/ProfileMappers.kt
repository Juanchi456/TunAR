package com.example.tunar.data.local

import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.StringConfig
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.model.TuningSystem

/**
 * Conversión entre las entidades de Room y el modelo del dominio. Las entidades no salen de
 * la capa de datos.
 */
internal fun ProfileWithStrings.toDomain(): TuningProfile = TuningProfile(
    id = profile.id,
    name = profile.name,
    strings = strings.sortedBy { it.position }.map { StringConfig(Pitch.fromMidi(it.midi), it.centsOffset) },
    referenceA4Hz = profile.referenceHz,
    tuningSystem = tuningSystemFromCode(profile.tuningSystem),
    tonic = NoteName.entries[profile.tonic],
)

/** Fechas en 0: [ProfileDao.save] las completa. */
internal fun TuningProfile.toEntity(id: String = this.id): ProfileEntity = ProfileEntity(
    id = id,
    name = name,
    referenceHz = referenceA4Hz,
    tuningSystem = tuningSystemCode(tuningSystem),
    tonic = tonic.ordinal,
    createdAt = 0,
    updatedAt = 0,
)

internal fun TuningProfile.toStringEntities(id: String = this.id): List<ProfileStringEntity> =
    strings.mapIndexed { i, s -> ProfileStringEntity(id, i, s.pitch.midiNumber, s.centsOffset) }

/** Códigos estables en la base: renombrar el enum no rompe los datos guardados. */
private fun tuningSystemCode(system: TuningSystem): String = when (system) {
    TuningSystem.EQUAL_TEMPERAMENT -> "EQUAL"
    TuningSystem.JUST_INTONATION -> "JUST"
    TuningSystem.PYTHAGOREAN -> "PYTHAGOREAN"
}

private fun tuningSystemFromCode(code: String): TuningSystem = when (code) {
    "JUST" -> TuningSystem.JUST_INTONATION
    "PYTHAGOREAN" -> TuningSystem.PYTHAGOREAN
    else -> TuningSystem.EQUAL_TEMPERAMENT
}
