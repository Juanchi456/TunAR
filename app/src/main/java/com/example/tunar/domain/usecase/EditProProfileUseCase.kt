package com.example.tunar.domain.usecase

import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.model.TuningSystem
import com.example.tunar.domain.repository.TuningProfileRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Edición del perfil de trabajo del Modo Pro (RF02). Cada operación valida las reglas del
 * [TuningProfile] (4 a 8 cuerdas, rango de notas, de referencia y de ajuste manual) y, si son
 * válidas, reemplaza el perfil de trabajo, con lo que el afinador usa la nueva configuración
 * al instante. El cambio queda guardado aunque el usuario no lo guarde con nombre.
 *
 * Las ediciones se aplican de a una ([Mutex]): leer, modificar y escribir el perfil en la
 * base no puede intercalarse si el usuario toca dos botones seguidos.
 */
class EditProProfileUseCase(private val repository: TuningProfileRepository) {

    private val mutex = Mutex()

    /** Carga un preset o un perfil guardado como perfil de trabajo. */
    suspend fun load(profile: TuningProfile) = mutex.withLock { repository.setActiveProProfile(profile) }

    /**
     * Si el perfil de trabajo se cargó del perfil guardado [oldName] (conserva su nombre), pasa a
     * llamarse [newName]: así, al guardarlo después, se propone el nombre nuevo.
     */
    suspend fun followRename(oldName: String, newName: String) = mutex.withLock {
        val current = repository.getActiveProProfile()
        if (current.name == oldName) repository.setActiveProProfile(current.copy(name = newName))
    }

    /** Cambia la nota y el ajuste manual de una cuerda en una sola edición. */
    suspend fun changeString(index: Int, pitch: Pitch, centsOffset: Double): Result<TuningProfile> =
        edit { it.withStringPitch(index, pitch).withStringCents(index, centsOffset) }

    suspend fun setTuningSystem(system: TuningSystem): Result<TuningProfile> =
        edit { it.withTuningSystem(system) }

    suspend fun setTonic(tonic: NoteName): Result<TuningProfile> = edit { it.withTonic(tonic) }

    suspend fun addString(): Result<TuningProfile> = edit { it.withAddedString() }

    suspend fun removeString(): Result<TuningProfile> = edit { it.withRemovedString() }

    suspend fun setReference(referenceHz: Double): Result<TuningProfile> =
        edit { it.withReference(referenceHz) }

    /**
     * Devuelve un fallo solo si el cambio no respeta las reglas del perfil. Los errores del
     * almacenamiento ([com.example.tunar.domain.model.ProfileStorageException]) se propagan.
     */
    private suspend fun edit(change: (TuningProfile) -> TuningProfile): Result<TuningProfile> =
        mutex.withLock {
            val current = repository.getActiveProProfile()
            runCatching { change(current) }
                .onSuccess { repository.setActiveProProfile(it) }
        }
}
