package com.example.tunar.presentation.diagnostics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tunar.domain.repository.CrashReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface CrashReportUiState {
    data object None : CrashReportUiState

    /** Hay un informe de un cierre anterior para compartir. */
    data class Pending(val report: String) : CrashReportUiState
}

/**
 * Al abrir la app, ofrece compartir el informe del último cierre inesperado (solo en debug).
 * Compartir no lo borra, por si se cancela el menú; se borra al descartarlo.
 */
@HiltViewModel
class CrashReportViewModel @Inject constructor(
    private val repository: CrashReportRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<CrashReportUiState>(CrashReportUiState.None)
    val uiState: StateFlow<CrashReportUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.pendingReport()?.let { _uiState.value = CrashReportUiState.Pending(it) }
        }
    }

    fun onDismissed() {
        _uiState.value = CrashReportUiState.None
        viewModelScope.launch { repository.clear() }
    }
}
