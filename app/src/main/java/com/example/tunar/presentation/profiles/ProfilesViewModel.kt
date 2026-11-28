package com.example.tunar.presentation.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.repository.TuningProfileRepository
import com.example.tunar.domain.share.ProfileShareCode
import com.example.tunar.domain.usecase.DeleteProfileUseCase
import com.example.tunar.domain.usecase.EditProProfileUseCase
import com.example.tunar.domain.usecase.ExportProfileUseCase
import com.example.tunar.domain.usecase.ImportProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Lista de perfiles guardados: cargando o disponible (vacía o con elementos). */
sealed interface ProfileList {
    data object Loading : ProfileList
    data class Loaded(val profiles: List<TuningProfile>) : ProfileList
}

enum class ImportError { NOT_A_CODE, NEWER_VERSION, CORRUPTED, INVALID_CONTENT }

data class ImportDialogState(val text: String = "", val error: ImportError? = null)

/** Avisos con acción (snackbar): se borró un perfil (Deshacer) o se importó uno (Usar). */
sealed interface ProfilesMessage {
    data class Deleted(val profile: TuningProfile) : ProfilesMessage
    data class Imported(val profile: TuningProfile) : ProfilesMessage
}

data class ProfilesUiState(
    val list: ProfileList = ProfileList.Loading,
    /** Perfil que espera confirmación para borrarse. */
    val deleteCandidate: TuningProfile? = null,
    val importDialog: ImportDialogState? = null,
    val message: ProfilesMessage? = null,
)

/**
 * Pantalla «Mis perfiles» (RF04 y RF05): cargar, compartir, importar y borrar perfiles.
 * La lista se observa desde Room: cualquier cambio se refleja sin recargar.
 */
@HiltViewModel
class ProfilesViewModel @Inject constructor(
    repository: TuningProfileRepository,
    private val editProProfile: EditProProfileUseCase,
    private val deleteProfile: DeleteProfileUseCase,
    private val exportProfile: ExportProfileUseCase,
    private val importProfile: ImportProfileUseCase,
) : ViewModel() {

    private data class LocalState(
        val deleteCandidate: TuningProfile? = null,
        val importDialog: ImportDialogState? = null,
        val message: ProfilesMessage? = null,
    )

    private val local = MutableStateFlow(LocalState())

    val uiState: StateFlow<ProfilesUiState> =
        combine(
            repository.observeSavedProfiles()
                .map<List<TuningProfile>, ProfileList> { ProfileList.Loaded(it) }
                .onStart { emit(ProfileList.Loading) },
            local,
        ) { list, local ->
            ProfilesUiState(list, local.deleteCandidate, local.importDialog, local.message)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfilesUiState())

    /** Carga el perfil en el Modo Pro (la pantalla vuelve al afinador). */
    fun onLoad(profile: TuningProfile) {
        viewModelScope.launch { editProProfile.load(profile) }
    }

    /** Texto del código para compartir. */
    fun shareCode(profile: TuningProfile): String = exportProfile(profile)

    // --- Borrar --------------------------------------------------------------------------

    fun onDeleteRequested(profile: TuningProfile) = local.update { it.copy(deleteCandidate = profile) }

    fun onDeleteDismissed() = local.update { it.copy(deleteCandidate = null) }

    fun onDeleteConfirmed() {
        val profile = local.value.deleteCandidate ?: return
        local.update { it.copy(deleteCandidate = null) }
        viewModelScope.launch {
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
            when (val result = importProfile(text)) {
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
    fun onUndoDelete(profile: TuningProfile) {
        viewModelScope.launch { deleteProfile.undo(profile) }
    }

    fun onMessageShown() = local.update { it.copy(message = null) }

    private fun ProfileShareCode.DecodeError.toUi(): ImportError = when (this) {
        ProfileShareCode.DecodeError.NotACode -> ImportError.NOT_A_CODE
        is ProfileShareCode.DecodeError.UnsupportedVersion -> ImportError.NEWER_VERSION
        ProfileShareCode.DecodeError.Corrupted -> ImportError.CORRUPTED
        ProfileShareCode.DecodeError.InvalidContent -> ImportError.INVALID_CONTENT
    }
}
