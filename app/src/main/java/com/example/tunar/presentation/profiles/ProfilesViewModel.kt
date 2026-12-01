package com.example.tunar.presentation.profiles

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tunar.domain.model.ProfileName
import com.example.tunar.domain.model.ProfileStorageException
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.repository.TuningProfileRepository
import com.example.tunar.domain.share.ProfileShareCode
import com.example.tunar.domain.usecase.DeleteProfileUseCase
import com.example.tunar.domain.usecase.EditProProfileUseCase
import com.example.tunar.domain.usecase.ExportProfileUseCase
import com.example.tunar.domain.usecase.ImportProfileUseCase
import com.example.tunar.domain.usecase.RenameProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Lista de perfiles guardados: cargando, disponible (vacía o con elementos) o no disponible
 * porque el teléfono no dejó abrir la base.
 */
sealed interface ProfileList {
    data object Loading : ProfileList
    data class Loaded(val profiles: List<TuningProfile>) : ProfileList
    data object Unavailable : ProfileList
}

/** Errores del diálogo de importar: los cuatro del código y uno al guardar el perfil. */
enum class ImportError { NOT_A_CODE, NEWER_VERSION, CORRUPTED, INVALID_CONTENT, STORAGE }

data class ImportDialogState(val text: String = "", val error: ImportError? = null)

enum class RenameError { EMPTY, TOO_LONG, RESERVED, TAKEN, STORAGE }

/**
 * Diálogo para renombrar el perfil guardado [profileId]. [takenBy] es el nombre del otro perfil
 * que ya usa el nombre elegido (con [RenameError.TAKEN]).
 */
data class RenameDialogState(
    val profileId: String,
    val name: String,
    val error: RenameError? = null,
    val takenBy: String? = null,
)

/**
 * Avisos (snackbar): se borró un perfil (Deshacer), se importó uno (Usar) o no se pudo guardar
 * un cambio.
 */
sealed interface ProfilesMessage {
    data class Deleted(val profile: TuningProfile) : ProfilesMessage
    data class Imported(val profile: TuningProfile) : ProfilesMessage
    data object StorageError : ProfilesMessage
}

/** Señales de un solo uso para la pantalla (no son estado: no se repiten al recrearla). */
sealed interface ProfilesEvent {
    /** El perfil elegido ya es el perfil de trabajo: la pantalla vuelve al Modo Pro. */
    data object ProfileLoaded : ProfilesEvent
}

data class ProfilesUiState(
    val list: ProfileList = ProfileList.Loading,
    /** Perfil que espera confirmación para borrarse. */
    val deleteCandidate: TuningProfile? = null,
    val importDialog: ImportDialogState? = null,
    val renameDialog: RenameDialogState? = null,
    val message: ProfilesMessage? = null,
)

/**
 * Pantalla «Mis perfiles» (RF04 y RF05): cargar, renombrar, compartir, importar y borrar perfiles.
 * La lista se observa desde Room: cualquier cambio se refleja sin recargar.
 *
 * Lo que el usuario escribió en los diálogos de importar y renombrar se guarda en el
 * [SavedStateHandle]: si Android cierra el proceso mientras la app está en segundo plano (por
 * ejemplo, al ir a otra app a copiar un código), al volver el diálogo sigue abierto con el texto.
 *
 * Si no se puede acceder a los perfiles ([ProfileStorageException]), la pantalla muestra el error
 * con «Reintentar»; si falla una escritura, lo avisa y la lista queda como estaba.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProfilesViewModel @Inject constructor(
    repository: TuningProfileRepository,
    private val editProProfile: EditProProfileUseCase,
    private val deleteProfile: DeleteProfileUseCase,
    private val exportProfile: ExportProfileUseCase,
    private val importProfile: ImportProfileUseCase,
    private val renameProfile: RenameProfileUseCase,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private data class LocalState(
        val deleteCandidate: TuningProfile? = null,
        val importDialog: ImportDialogState? = null,
        val renameDialog: RenameDialogState? = null,
        val message: ProfilesMessage? = null,
    )

    private val local = MutableStateFlow(
        LocalState(
            importDialog = savedState.get<String>(KEY_IMPORT_TEXT)?.let { ImportDialogState(text = it) },
            renameDialog = savedState.get<String>(KEY_RENAME_ID)?.let { id ->
                RenameDialogState(profileId = id, name = savedState.get<String>(KEY_RENAME_NAME).orEmpty())
            },
        ),
    )

    init {
        // Los errores y avisos no se guardan: se vuelven a calcular al confirmar.
        viewModelScope.launch {
            local.collect { s ->
                savedState[KEY_IMPORT_TEXT] = s.importDialog?.text
                savedState[KEY_RENAME_ID] = s.renameDialog?.profileId
                savedState[KEY_RENAME_NAME] = s.renameDialog?.name
            }
        }
    }

    /** Cada «Reintentar» después de un error del almacenamiento vuelve a leer la lista. */
    private val storageRetry = MutableStateFlow(0)

    private val list = storageRetry.flatMapLatest {
        repository.observeSavedProfiles()
            .map<List<TuningProfile>, ProfileList> { ProfileList.Loaded(it) }
            .onStart { emit(ProfileList.Loading) }
            .catch { if (it is ProfileStorageException) emit(ProfileList.Unavailable) else throw it }
    }

    private val _events = MutableSharedFlow<ProfilesEvent>()
    val events: SharedFlow<ProfilesEvent> = _events.asSharedFlow()

    val uiState: StateFlow<ProfilesUiState> =
        combine(list, local) { list, local ->
            ProfilesUiState(list, local.deleteCandidate, local.importDialog, local.renameDialog, local.message)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfilesUiState())

    /**
     * Carga el perfil en el Modo Pro. La pantalla vuelve al afinador recién cuando quedó guardado
     * ([ProfilesEvent.ProfileLoaded]): si cerrara antes, la escritura se cancelaría con el ViewModel.
     */
    fun onLoad(profile: TuningProfile) = launchStorage {
        editProProfile.load(profile)
        _events.emit(ProfilesEvent.ProfileLoaded)
    }

    fun onStorageRetry() = storageRetry.update { it + 1 }

    /** Texto del código para compartir. */
    fun shareCode(profile: TuningProfile): String = exportProfile(profile)

    // --- Renombrar -----------------------------------------------------------------------

    fun onRenameRequested(profile: TuningProfile) =
        local.update { it.copy(renameDialog = RenameDialogState(profileId = profile.id, name = profile.name)) }

    fun onRenameTextChanged(name: String) =
        local.update { s -> s.copy(renameDialog = s.renameDialog?.copy(name = name, error = null, takenBy = null)) }

    fun onRenameDismissed() = local.update { it.copy(renameDialog = null) }

    fun onRenameConfirmed() {
        val dialog = local.value.renameDialog ?: return
        val profile = (uiState.value.list as? ProfileList.Loaded)?.profiles?.find { it.id == dialog.profileId }
        if (profile == null) {
            // El perfil ya no existe (por ejemplo, se borró): no hay nada que renombrar.
            onRenameDismissed()
            return
        }
        viewModelScope.launch {
            val result = try {
                renameProfile(profile, dialog.name)
            } catch (e: ProfileStorageException) {
                updateRenameDialog { it.copy(error = RenameError.STORAGE) }
                return@launch
            }
            when (result) {
                is RenameProfileUseCase.Result.Renamed -> onRenameDismissed()
                RenameProfileUseCase.Result.ReservedName -> updateRenameDialog { it.copy(error = RenameError.RESERVED) }
                is RenameProfileUseCase.Result.NameTaken ->
                    updateRenameDialog { it.copy(error = RenameError.TAKEN, takenBy = result.existing.name) }
                is RenameProfileUseCase.Result.InvalidName -> updateRenameDialog {
                    it.copy(
                        error = when (result.error) {
                            ProfileName.Error.EMPTY -> RenameError.EMPTY
                            ProfileName.Error.TOO_LONG -> RenameError.TOO_LONG
                        },
                    )
                }
            }
        }
    }

    private fun updateRenameDialog(change: (RenameDialogState) -> RenameDialogState) =
        local.update { s -> s.copy(renameDialog = s.renameDialog?.let(change)) }

    // --- Borrar --------------------------------------------------------------------------

    fun onDeleteRequested(profile: TuningProfile) = local.update { it.copy(deleteCandidate = profile) }

    fun onDeleteDismissed() = local.update { it.copy(deleteCandidate = null) }

    fun onDeleteConfirmed() {
        val profile = local.value.deleteCandidate ?: return
        local.update { it.copy(deleteCandidate = null) }
        launchStorage {
            deleteProfile(profile)
            local.update { it.copy(message = ProfilesMessage.Deleted(profile)) }
        }
    }

    // --- Importar ------------------------------------------------------------------------

    fun onImportClicked() = local.update { it.copy(importDialog = ImportDialogState()) }

    fun onImportTextChanged(text: String) =
        local.update { s -> s.copy(importDialog = s.importDialog?.copy(text = text, error = null)) }

    fun onImportDismissed() = local.update { it.copy(importDialog = null) }

    fun onImportConfirmed() {
        val text = local.value.importDialog?.text ?: return
        viewModelScope.launch {
            val result = try {
                importProfile(text)
            } catch (e: ProfileStorageException) {
                // El diálogo queda abierto con el código, para poder reintentar.
                local.update { s -> s.copy(importDialog = s.importDialog?.copy(error = ImportError.STORAGE)) }
                return@launch
            }
            when (result) {
                is ImportProfileUseCase.Result.Imported -> local.update {
                    it.copy(importDialog = null, message = ProfilesMessage.Imported(result.profile))
                }
                is ImportProfileUseCase.Result.Invalid -> local.update { s ->
                    s.copy(importDialog = s.importDialog?.copy(error = result.error.toUi()))
                }
            }
        }
    }

    // --- Avisos --------------------------------------------------------------------------

    /** Acción del aviso: deshacer el borrado. (Para «Usar» la pantalla llama a [onLoad].) */
    fun onUndoDelete(profile: TuningProfile) = launchStorage { deleteProfile.undo(profile) }

    fun onMessageShown() = local.update { it.copy(message = null) }

    /** Lanza una operación que escribe perfiles; si el almacenamiento falla, lo avisa. */
    private fun launchStorage(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (e: ProfileStorageException) {
                local.update { it.copy(message = ProfilesMessage.StorageError) }
            }
        }
    }

    private companion object {
        const val KEY_IMPORT_TEXT = "import_text"
        const val KEY_RENAME_ID = "rename_profile_id"
        const val KEY_RENAME_NAME = "rename_name"
    }

    private fun ProfileShareCode.DecodeError.toUi(): ImportError = when (this) {
        ProfileShareCode.DecodeError.NotACode -> ImportError.NOT_A_CODE
        is ProfileShareCode.DecodeError.UnsupportedVersion -> ImportError.NEWER_VERSION
        ProfileShareCode.DecodeError.Corrupted -> ImportError.CORRUPTED
        ProfileShareCode.DecodeError.InvalidContent -> ImportError.INVALID_CONTENT
    }
}
