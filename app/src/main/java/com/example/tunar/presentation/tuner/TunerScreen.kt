package com.example.tunar.presentation.tuner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HdrAuto
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.HdrAuto
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.activity.compose.LocalActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tunar.R
import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.ProfileName
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.model.TuningSystem
import com.example.tunar.presentation.common.KeepScreenOn
import com.example.tunar.presentation.common.rememberMicPermission
import com.example.tunar.presentation.tuner.components.EditPanel
import com.example.tunar.presentation.tuner.components.PresetSelector
import com.example.tunar.presentation.tuner.components.StringEditorSheet
import com.example.tunar.presentation.tuner.components.StateMessage
import com.example.tunar.presentation.tuner.components.StringSelector
import com.example.tunar.presentation.tuner.components.TunerPanel

/** Pantalla del Modo Pro conectada a su ViewModel. */
@Composable
fun TunerRoute(
    viewModel: TunerViewModel,
    onOpenCalibration: () -> Unit,
    onOpenProfiles: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permission = rememberMicPermission(
        onChecked = viewModel::onPermissionChecked,
        onRequestResult = viewModel::onPermissionResult,
    )
    KeepScreenOn()
    // Salir de la pantalla (navegar, cambiar de modo, pasar a segundo plano) borra las cuerdas
    // marcadas como afinadas. Una rotación también detiene la Activity, pero no es una salida.
    val activity = LocalActivity.current
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (activity?.isChangingConfigurations != true) viewModel.onScreenLeft()
    }
    TunerScreen(
        uiState = state,
        actions = TunerActions(
            onRequestPermission = permission.request,
            onOpenSettings = permission.openSettings,
            onRetry = viewModel::onRetry,
            onStorageRetry = viewModel::onStorageRetry,
            onStringTapped = viewModel::onStringTapped,
            onAutoSelected = viewModel::onAutoSelected,
            onToggleEditing = viewModel::onToggleEditing,
            onPresetSelected = viewModel::onPresetSelected,
            onReferenceChanged = viewModel::onReferenceChanged,
            onAddString = viewModel::onAddString,
            onRemoveString = viewModel::onRemoveString,
            onStringEdited = viewModel::onStringEdited,
            onTuningSystemSelected = viewModel::onTuningSystemSelected,
            onTonicSelected = viewModel::onTonicSelected,
            onPickerDismissed = viewModel::onPickerDismissed,
            onMessageShown = viewModel::onMessageShown,
            onOpenCalibration = onOpenCalibration,
            onOpenProfiles = onOpenProfiles,
            onSaveClicked = viewModel::onSaveClicked,
            onSaveNameChanged = viewModel::onSaveNameChanged,
            onSaveConfirmed = viewModel::onSaveConfirmed,
            onSaveDismissed = viewModel::onSaveDismissed,
        ),
    )
}

class TunerActions(
    val onRequestPermission: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onStorageRetry: () -> Unit = {},
    val onStringTapped: (Int) -> Unit = {},
    val onAutoSelected: () -> Unit = {},
    val onToggleEditing: () -> Unit = {},
    val onPresetSelected: (TuningProfile) -> Unit = {},
    val onReferenceChanged: (Double) -> Unit = {},
    val onAddString: () -> Unit = {},
    val onRemoveString: () -> Unit = {},
    val onStringEdited: (Pitch, Double) -> Unit = { _, _ -> },
    val onTuningSystemSelected: (TuningSystem) -> Unit = {},
    val onTonicSelected: (NoteName) -> Unit = {},
    val onPickerDismissed: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
    val onOpenCalibration: () -> Unit = {},
    val onOpenProfiles: () -> Unit = {},
    val onSaveClicked: () -> Unit = {},
    val onSaveNameChanged: (String) -> Unit = {},
    val onSaveConfirmed: () -> Unit = {},
    val onSaveDismissed: () -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TunerScreen(uiState: TunerUiState, actions: TunerActions) {
    val snackbar = remember { SnackbarHostState() }
    val messageText = uiState.message?.let { messageFor(it) }
    LaunchedEffect(uiState.message) {
        if (messageText != null) {
            snackbar.showSnackbar(messageText)
            actions.onMessageShown()
        }
    }

    Scaffold(
        // La barra inferior de navegación ya consume los insets de abajo.
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_pro)) },
                actions = {
                    val ready = uiState.content as? TunerContent.Ready
                    if (ready != null) {
                        // Marcado mientras la cuerda se detecta sola; con una cuerda fijada, tocarlo la libera.
                        val auto = ready.lockedStringIndex == null
                        IconToggleButton(checked = auto, onCheckedChange = { if (it) actions.onAutoSelected() }) {
                            Icon(
                                if (auto) Icons.Filled.HdrAuto else Icons.Outlined.HdrAuto,
                                stringResource(R.string.auto_detect),
                            )
                        }
                    }
                    IconButton(onClick = actions.onOpenCalibration) {
                        Icon(Icons.Outlined.Science, stringResource(R.string.open_calibration))
                    }
                },
            )
        },
    ) { padding ->
        when (val content = uiState.content) {
            TunerContent.Loading -> Box(
                Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            TunerContent.StorageUnavailable ->
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    StateMessage(
                        icon = Icons.Filled.ErrorOutline,
                        title = stringResource(R.string.storage_error_title),
                        body = stringResource(R.string.storage_error_body),
                        action = stringResource(R.string.retry) to actions.onStorageRetry,
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            is TunerContent.Ready -> ProContent(
                state = content,
                actions = actions,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

/** El afinador con el perfil de trabajo, sus controles y sus diálogos. */
@Composable
private fun ProContent(state: TunerContent.Ready, actions: TunerActions, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PresetSelector(
            presets = state.presets,
            savedProfiles = state.savedProfiles,
            matchingPreset = state.matchingPreset,
            onPresetSelected = actions.onPresetSelected,
            onManageProfiles = actions.onOpenProfiles,
            modifier = Modifier.fillMaxWidth(),
        )

        TunerPanel(
            display = state.display,
            stringCount = state.profile.strings.size,
            onRequestPermission = actions.onRequestPermission,
            onOpenSettings = actions.onOpenSettings,
            onRetry = actions.onRetry,
            modifier = Modifier
                .heightIn(min = if (state.isEditing) 300.dp else 400.dp)
                .padding(vertical = 8.dp),
        )

        StringSelector(
            strings = state.profile.strings,
            offsetsCents = state.profile.strings.indices.map { state.profile.totalOffsetCents(it) },
            activeIndex = state.activeStringIndex,
            lockedIndex = state.lockedStringIndex,
            tunedIndices = state.tunedStringIndices,
            isEditing = state.isEditing,
            onStringTapped = actions.onStringTapped,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(
                when {
                    state.isEditing -> R.string.hint_editing
                    state.lockedStringIndex != null -> R.string.hint_locked
                    else -> R.string.hint_auto
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        ) {
            FilledTonalButton(onClick = actions.onToggleEditing, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(if (state.isEditing) Icons.Filled.Check else Icons.Filled.Edit, contentDescription = null)
                Spacer(Modifier.padding(4.dp))
                Text(stringResource(if (state.isEditing) R.string.edit_done else R.string.edit_start))
            }
            OutlinedButton(onClick = actions.onSaveClicked, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Filled.Save, contentDescription = null)
                Spacer(Modifier.padding(4.dp))
                Text(stringResource(R.string.save_profile))
            }
        }
        if (state.isEditing) {
            Spacer(Modifier.height(12.dp))
            EditPanel(
                profile = state.profile,
                onReferenceChanged = actions.onReferenceChanged,
                onTuningSystemSelected = actions.onTuningSystemSelected,
                onTonicSelected = actions.onTonicSelected,
                onAddString = actions.onAddString,
                onRemoveString = actions.onRemoveString,
            )
        }
        Spacer(Modifier.height(16.dp))
    }

    state.saveDialog?.let { dialog ->
        SaveProfileDialog(
            state = dialog,
            onNameChanged = actions.onSaveNameChanged,
            onConfirm = actions.onSaveConfirmed,
            onDismiss = actions.onSaveDismissed,
        )
    }

    state.pickerStringIndex?.let { index ->
        StringEditorSheet(
            stringNumber = state.profile.strings.size - index,
            current = state.profile.strings[index].pitch,
            currentCents = state.profile.strings[index].centsOffset,
            system = state.profile.tuningSystem,
            tonic = state.profile.tonic,
            onConfirm = actions.onStringEdited,
            onDismiss = actions.onPickerDismissed,
        )
    }
}

@Composable
private fun messageFor(message: TunerMessage): String = when (message) {
    TunerMessage.MaxStrings -> stringResource(R.string.msg_max_strings)
    TunerMessage.MinStrings -> stringResource(R.string.msg_min_strings)
    TunerMessage.InvalidReference -> stringResource(R.string.msg_invalid_reference)
    TunerMessage.InvalidString -> stringResource(R.string.msg_invalid_string)
    TunerMessage.StorageError -> stringResource(R.string.msg_storage_error)
    is TunerMessage.Saved ->
        stringResource(if (message.replaced) R.string.msg_profile_replaced else R.string.msg_profile_saved, message.name)
}

/** Guardar el perfil con un nombre. Si el nombre ya existe, el botón pasa a «Reemplazar». */
@Composable
private fun SaveProfileDialog(
    state: SaveDialogState,
    onNameChanged: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.save_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChanged,
                    label = { Text(stringResource(R.string.save_name_label)) },
                    singleLine = true,
                    isError = state.error != null,
                    supportingText = {
                        Text(
                            when (state.error) {
                                SaveNameError.EMPTY -> stringResource(R.string.save_error_empty)
                                SaveNameError.TOO_LONG -> stringResource(R.string.save_error_too_long, ProfileName.MAX_LENGTH)
                                SaveNameError.RESERVED -> stringResource(R.string.save_error_reserved)
                                null -> "${state.name.length}/${ProfileName.MAX_LENGTH}"
                            },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                state.replacing?.let {
                    Text(
                        stringResource(R.string.save_replace_warning, it),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(if (state.replacing != null) R.string.save_replace else R.string.save_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
