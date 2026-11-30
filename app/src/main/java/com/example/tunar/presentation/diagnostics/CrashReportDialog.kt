package com.example.tunar.presentation.diagnostics

import android.content.Context
import android.content.Intent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tunar.R

/** Diálogo con el informe del último cierre inesperado (solo aparece en debug). */
@Composable
fun CrashReportDialog(viewModel: CrashReportViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val report = (state as? CrashReportUiState.Pending)?.report ?: return
    val context = LocalContext.current

    AlertDialog(
        // Solo se cierra con los botones: un toque afuera no debe perder el informe.
        onDismissRequest = {},
        title = { Text(stringResource(R.string.crash_report_title)) },
        text = { Text(stringResource(R.string.crash_report_body)) },
        confirmButton = {
            TextButton(onClick = { shareReport(context, report) }) {
                Text(stringResource(R.string.crash_report_share))
            }
        },
        dismissButton = {
            TextButton(onClick = viewModel::onDismissed) {
                Text(stringResource(R.string.crash_report_discard))
            }
        },
    )
}

private fun shareReport(context: Context, report: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.crash_report_subject))
        putExtra(Intent.EXTRA_TEXT, report)
    }
    context.startActivity(Intent.createChooser(send, context.getString(R.string.crash_report_share)))
}
