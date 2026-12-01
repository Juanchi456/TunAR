package com.example.tunar.presentation.profiles

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.tunar.R
import com.example.tunar.domain.model.ProfileName
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.presentation.tuner.components.StateMessage
import com.example.tunar.presentation.tuner.components.profileSummary

/** Pantalla «Mis perfiles» conectada a su ViewModel. */
@Composable
fun ProfilesRoute(
    viewModel: ProfilesViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    ProfilesEvent.ProfileLoaded -> currentOnBack()
                }
            }
        }
    }
    val shareTitle = stringResource(R.string.share_chooser_title)
    val shareTemplate = stringResource(R.string.share_text)
    ProfilesScreen(
        state = state,
        onBack = onBack,
        onLoad = viewModel::onLoad,
        onShare = { profile ->
            val text = String.format(shareTemplate, profile.name, viewModel.shareCode(profile))
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            context.startActivity(Intent.createChooser(send, shareTitle))
        },
        onDeleteRequested = viewModel::onDeleteRequested,
        onRenameRequested = viewModel::onRenameRequested,
        onRenameTextChanged = viewModel::onRenameTextChanged,
        onRenameConfirmed = viewModel::onRenameConfirmed,
        onRenameDismissed = viewModel::onRenameDismissed,
        onDeleteConfirmed = viewModel::onDeleteConfirmed,
        onDeleteDismissed = viewModel::onDeleteDismissed,
        onImportClicked = viewModel::onImportClicked,
        onImportTextChanged = viewModel::onImportTextChanged,
        onImportConfirmed = viewModel::onImportConfirmed,
        onImportDismissed = viewModel::onImportDismissed,
        onUndoDelete = viewModel::onUndoDelete,
        onMessageShown = viewModel::onMessageShown,
        onStorageRetry = viewModel::onStorageRetry,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilesScreen(
    state: ProfilesUiState,
    onBack: () -> Unit = {},
    onLoad: (TuningProfile) -> Unit = {},
    onShare: (TuningProfile) -> Unit = {},
    onDeleteRequested: (TuningProfile) -> Unit = {},
    onRenameRequested: (TuningProfile) -> Unit = {},
    onRenameTextChanged: (String) -> Unit = {},
    onRenameConfirmed: () -> Unit = {},
    onRenameDismissed: () -> Unit = {},
    onDeleteConfirmed: () -> Unit = {},
    onDeleteDismissed: () -> Unit = {},
    onImportClicked: () -> Unit = {},
    onImportTextChanged: (String) -> Unit = {},
    onImportConfirmed: () -> Unit = {},
    onImportDismissed: () -> Unit = {},
    onUndoDelete: (TuningProfile) -> Unit = {},
    onMessageShown: () -> Unit = {},
    onStorageRetry: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    val message = state.message
    val messageText = when (message) {
        is ProfilesMessage.Deleted -> stringResource(R.string.profiles_deleted, message.profile.name)
        is ProfilesMessage.Imported -> stringResource(R.string.profiles_imported, message.profile.name)
        ProfilesMessage.StorageError -> stringResource(R.string.msg_storage_error)
        null -> null
    }
    val actionLabel = when (message) {
        is ProfilesMessage.Deleted -> stringResource(R.string.undo)
        is ProfilesMessage.Imported -> stringResource(R.string.profiles_use)
        ProfilesMessage.StorageError, null -> null
    }
    LaunchedEffect(message) {
        if (message != null && messageText != null) {
            val result = snackbar.showSnackbar(messageText, actionLabel = actionLabel, withDismissAction = true)
            if (result == SnackbarResult.ActionPerformed) {
                when (message) {
                    is ProfilesMessage.Deleted -> onUndoDelete(message.profile)
                    is ProfilesMessage.Imported -> onLoad(message.profile)
                    ProfilesMessage.StorageError -> Unit
                }
            }
            onMessageShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.profiles_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    // Sin acceso a la base, importar fallaría: solo se ofrece «Reintentar».
                    if (state.list != ProfileList.Unavailable) {
                        IconButton(onClick = onImportClicked) {
                            Icon(Icons.Filled.Download, stringResource(R.string.profiles_import))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            when (val list = state.list) {
                ProfileList.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                is ProfileList.Loaded ->
                    if (list.profiles.isEmpty()) EmptyProfiles(onImportClicked, Modifier.align(Alignment.Center))
                    else ProfileItems(list.profiles, onLoad, onRenameRequested, onShare, onDeleteRequested)
                ProfileList.Unavailable -> Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    StateMessage(
                        icon = Icons.Filled.ErrorOutline,
                        title = stringResource(R.string.profiles_storage_error_title),
                        body = stringResource(R.string.storage_error_body),
                        action = stringResource(R.string.retry) to onStorageRetry,
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }

    state.deleteCandidate?.let { profile ->
        AlertDialog(
            onDismissRequest = onDeleteDismissed,
            title = { Text(stringResource(R.string.profiles_delete_title, profile.name)) },
            confirmButton = { TextButton(onClick = onDeleteConfirmed) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = onDeleteDismissed) { Text(stringResource(R.string.cancel)) } },
        )
    }

    state.importDialog?.let { dialog ->
        ImportDialog(dialog, onImportTextChanged, onImportConfirmed, onImportDismissed)
    }

    state.renameDialog?.let { dialog ->
        RenameDialog(dialog, onRenameTextChanged, onRenameConfirmed, onRenameDismissed)
    }
}

@Composable
private fun ProfileItems(
    profiles: List<TuningProfile>,
    onLoad: (TuningProfile) -> Unit,
    onRename: (TuningProfile) -> Unit,
    onShare: (TuningProfile) -> Unit,
    onDelete: (TuningProfile) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Text(
                stringResource(R.string.profiles_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        items(profiles, key = { it.id }) { profile ->
            ListItem(
                headlineContent = { Text(profile.name, style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text(profileSummary(profile)) },
                trailingContent = {
                    Row {
                        IconButton(onClick = { onRename(profile) }) {
                            Icon(Icons.Filled.Edit, stringResource(R.string.profiles_rename, profile.name))
                        }
                        IconButton(onClick = { onShare(profile) }) {
                            Icon(Icons.Filled.Share, stringResource(R.string.profiles_share, profile.name))
                        }
                        IconButton(onClick = { onDelete(profile) }) {
                            Icon(Icons.Filled.Delete, stringResource(R.string.profiles_delete, profile.name))
                        }
                    }
                },
                modifier = Modifier
                    .clickable(onClickLabel = stringResource(R.string.profiles_load)) { onLoad(profile) }
                    .heightIn(min = 64.dp),
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun EmptyProfiles(onImportClicked: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Filled.LibraryMusic,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.profiles_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.profiles_empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onImportClicked, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.profiles_import))
        }
    }
}

@Composable
private fun ImportDialog(
    state: ImportDialogState,
    onTextChanged: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profiles_import_title)) },
        text = {
            Column {
                Text(stringResource(R.string.profiles_import_body), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = state.text,
                    onValueChange = onTextChanged,
                    label = { Text(stringResource(R.string.profiles_import_label)) },
                    isError = state.error != null,
                    supportingText = state.error?.let { error -> { Text(importErrorText(error)) } },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = state.text.isNotBlank()) {
                Text(stringResource(R.string.profiles_import_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun RenameDialog(
    state: RenameDialogState,
    onTextChanged: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename_title)) },
        text = {
            OutlinedTextField(
                value = state.name,
                onValueChange = onTextChanged,
                label = { Text(stringResource(R.string.save_name_label)) },
                isError = state.error != null,
                supportingText = state.error?.let { error -> { Text(renameErrorText(error, state.takenBy)) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onConfirm() }),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = state.name.isNotBlank()) {
                Text(stringResource(R.string.rename_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun renameErrorText(error: RenameError, takenBy: String?): String = when (error) {
    RenameError.EMPTY -> stringResource(R.string.save_error_empty)
    RenameError.TOO_LONG -> stringResource(R.string.save_error_too_long, ProfileName.MAX_LENGTH)
    RenameError.RESERVED -> stringResource(R.string.save_error_reserved)
    RenameError.TAKEN -> stringResource(R.string.save_replace_warning, takenBy.orEmpty())
    RenameError.STORAGE -> stringResource(R.string.import_error_storage)
}

@Composable
private fun importErrorText(error: ImportError): String = stringResource(
    when (error) {
        ImportError.NOT_A_CODE -> R.string.import_error_not_a_code
        ImportError.STORAGE -> R.string.import_error_storage
        ImportError.NEWER_VERSION -> R.string.import_error_newer
        ImportError.CORRUPTED -> R.string.import_error_corrupted
        ImportError.INVALID_CONTENT -> R.string.import_error_invalid
    },
)
