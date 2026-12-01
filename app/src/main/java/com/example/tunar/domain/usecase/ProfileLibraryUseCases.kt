package com.example.tunar.domain.usecase

import com.example.tunar.domain.model.ProfileName
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.repository.TuningProfileRepository
import com.example.tunar.domain.share.ProfileShareCode
import kotlinx.coroutines.flow.first

/**
 * Casos de uso de la biblioteca de perfiles (RF04) y del código para compartir (RF05).
 *
 * Reglas: los nombres de los perfiles guardados son únicos sin distinguir mayúsculas y no
 * pueden repetir el de un preset incluido (esos no se pueden reemplazar).
 */

/** Guarda el perfil de trabajo con un nombre. Si ya hay uno con ese nombre, pide confirmación. */
class SaveProfileUseCase(
    private val repository: TuningProfileRepository,
    private val newId: () -> String,
) {
    sealed interface Result {
        data class Saved(val profile: TuningProfile, val replaced: Boolean) : Result
        data class InvalidName(val error: ProfileName.Error) : Result

        /** El nombre es de un preset incluido. */
        data object ReservedName : Result

        /** Ya hay un perfil guardado con ese nombre: hay que confirmar el reemplazo. */
        data class NeedsReplaceConfirmation(val existing: TuningProfile) : Result
    }

    suspend operator fun invoke(rawName: String, replaceExisting: Boolean = false): Result {
        val name = ProfileName.normalize(rawName)
        ProfileName.validate(name)?.let { return Result.InvalidName(it) }
        if (repository.builtInPresets.any { ProfileName.sameName(it.name, name) }) return Result.ReservedName

        val existing = repository.findSavedByName(name)
        if (existing != null && !replaceExisting) return Result.NeedsReplaceConfirmation(existing)

        val saved = repository.getActiveProProfile().copy(id = existing?.id ?: newId(), name = name)
        repository.saveProfile(saved)
        repository.setActiveProProfile(saved)
        return Result.Saved(saved, replaced = existing != null)
    }
}

/**
 * Cambia el nombre de un perfil guardado y conserva su id y su contenido. Valida igual que al
 * guardar, pero no ofrece reemplazar: si el nombre es de otro perfil, se rechaza (renombrar no
 * debe borrar nada). Cambiar solo mayúsculas del propio nombre está permitido.
 */
class RenameProfileUseCase(
    private val repository: TuningProfileRepository,
    private val editProProfile: EditProProfileUseCase,
) {
    sealed interface Result {
        data class Renamed(val profile: TuningProfile) : Result
        data class InvalidName(val error: ProfileName.Error) : Result

        /** El nombre es de un preset incluido. */
        data object ReservedName : Result

        /** Ya hay otro perfil guardado con ese nombre. */
        data class NameTaken(val existing: TuningProfile) : Result
    }

    suspend operator fun invoke(profile: TuningProfile, rawName: String): Result {
        val name = ProfileName.normalize(rawName)
        ProfileName.validate(name)?.let { return Result.InvalidName(it) }
        if (repository.builtInPresets.any { ProfileName.sameName(it.name, name) }) return Result.ReservedName

        val existing = repository.findSavedByName(name)
        if (existing != null && existing.id != profile.id) return Result.NameTaken(existing)
        if (name == profile.name) return Result.Renamed(profile)

        val renamed = profile.copy(name = name)
        repository.saveProfile(renamed)
        editProProfile.followRename(profile.name, name)
        return Result.Renamed(renamed)
    }
}

class DeleteProfileUseCase(private val repository: TuningProfileRepository) {
    suspend operator fun invoke(profile: TuningProfile) = repository.deleteProfile(profile.id)

    /** Deshace un borrado reciente: vuelve a guardar el perfil con el mismo id y nombre. */
    suspend fun undo(profile: TuningProfile) = repository.saveProfile(profile)
}

/** Texto del código para compartir un perfil. */
class ExportProfileUseCase {
    operator fun invoke(profile: TuningProfile): String = ProfileShareCode.encode(profile)
}

/**
 * Crea un perfil guardado a partir de un código. Siempre es un perfil nuevo: si el nombre
 * ya existe (o es el de un preset incluido) se le agrega un número.
 */
class ImportProfileUseCase(
    private val repository: TuningProfileRepository,
    private val newId: () -> String,
) {
    sealed interface Result {
        data class Imported(val profile: TuningProfile) : Result
        data class Invalid(val error: ProfileShareCode.DecodeError) : Result
    }

    suspend operator fun invoke(text: String): Result =
        when (val decoded = ProfileShareCode.decode(text)) {
            is ProfileShareCode.DecodeResult.Failure -> Result.Invalid(decoded.error)
            is ProfileShareCode.DecodeResult.Success -> {
                val taken = repository.builtInPresets.map { it.name } + savedNames()
                val profile = decoded.profile.copy(id = newId(), name = ProfileName.firstFree(decoded.profile.name, taken))
                repository.saveProfile(profile)
                Result.Imported(profile)
            }
        }

    private suspend fun savedNames(): List<String> =
        repository.observeSavedProfiles().first().map { it.name }
}
