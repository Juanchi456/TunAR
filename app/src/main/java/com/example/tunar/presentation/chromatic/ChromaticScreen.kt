package com.example.tunar.presentation.chromatic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tunar.R
import com.example.tunar.presentation.common.KeepScreenOn
import com.example.tunar.presentation.common.rememberMicPermission
import com.example.tunar.presentation.tuner.components.ReferenceStepper
import com.example.tunar.presentation.tuner.components.TunerPanel

/** Afinador cromático conectado a su ViewModel. */
@Composable
fun ChromaticRoute(viewModel: ChromaticViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permission = rememberMicPermission(
        onChecked = viewModel::onPermissionChecked,
        onRequestResult = viewModel::onPermissionResult,
    )
    KeepScreenOn()
    ChromaticScreen(
        state = state,
        onRequestPermission = permission.request,
        onOpenSettings = permission.openSettings,
        onRetry = viewModel::onRetry,
        onReferenceChanged = viewModel::onReferenceChanged,
        onMessageShown = viewModel::onMessageShown,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChromaticScreen(
    state: ChromaticUiState,
    onRequestPermission: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onRetry: () -> Unit = {},
    onReferenceChanged: (Double) -> Unit = {},
    onMessageShown: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    val messageText = when (state.message) {
        ChromaticMessage.StorageError -> stringResource(R.string.msg_storage_error)
        null -> null
    }
    LaunchedEffect(state.message) {
        if (messageText != null) {
            snackbar.showSnackbar(messageText, withDismissAction = true)
            onMessageShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        // La barra inferior de navegación ya consume los insets de abajo.
        contentWindowInsets = WindowInsets(0),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.title_chromatic)) }) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.reference_title), style = MaterialTheme.typography.labelLarge)
                ReferenceStepper(
                    referenceHz = state.referenceA4Hz,
                    onReferenceChanged = onReferenceChanged,
                    canDecrease = state.canDecreaseReference,
                    canIncrease = state.canIncreaseReference,
                )
            }
            TunerPanel(
                display = state.display,
                onRequestPermission = onRequestPermission,
                onOpenSettings = onOpenSettings,
                onRetry = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 400.dp)
                    .padding(vertical = 8.dp),
            )
        }
    }
}
