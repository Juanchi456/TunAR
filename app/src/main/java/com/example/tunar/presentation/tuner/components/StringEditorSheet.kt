package com.example.tunar.presentation.tuner.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.tunar.R
import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.TuningProfile.Companion.MAX_CENTS_OFFSET
import com.example.tunar.domain.model.TuningProfile.Companion.roundCents
import com.example.tunar.domain.model.TuningSystem
import kotlin.math.abs

/**
 * Editor de una cuerda (Modo Pro): nota → octava → ajuste manual en céntimos → confirmar.
 *
 * Solo habilita las notas dentro del rango soportado (B0 a E5) y ajustes de −50 a +50 ¢.
 * Muestra cuánto corre la cuerda el sistema de afinación, para que el total sea explícito.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StringEditorSheet(
    stringNumber: Int,
    current: Pitch,
    currentCents: Double,
    system: TuningSystem,
    tonic: NoteName,
    onConfirm: (Pitch, Double) -> Unit,
    onDismiss: () -> Unit,
) {
    var note by remember(current) { mutableStateOf(current.note) }
    var octave by remember(current) { mutableStateOf(current.octave) }
    var cents by remember(currentCents) { mutableDoubleStateOf(currentCents) }
    val candidate = Pitch(note, octave)
    val octaves = Pitch.LOWEST_SUPPORTED.octave..Pitch.HIGHEST_SUPPORTED.octave
    val systemCents = system.deviationCents(note, tonic)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                stringResource(R.string.picker_title, stringNumber),
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.picker_note), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoteName.entries.forEach { n ->
                    FilterChip(
                        selected = n == note,
                        onClick = {
                            note = n
                            // Si la octava elegida queda fuera de rango, se ajusta a la más cercana válida.
                            if (!Pitch.isSupported(Pitch(n, octave))) {
                                octave = octaves.minBy { o ->
                                    if (Pitch.isSupported(Pitch(n, o))) abs(o - octave) else Int.MAX_VALUE
                                }
                            }
                        },
                        label = { Text(n.symbol, style = MaterialTheme.typography.titleMedium) },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.picker_octave), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                octaves.forEach { o ->
                    FilterChip(
                        selected = o == octave,
                        enabled = Pitch.isSupported(Pitch(note, o)),
                        onClick = { octave = o },
                        label = { Text(o.toString(), style = MaterialTheme.typography.titleMedium) },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.fine_title), style = MaterialTheme.typography.labelLarge)
            CentsStepper(cents = cents, onChange = { cents = it })
            Text(
                text = if (system.usesTonic) {
                    stringResource(
                        R.string.fine_total,
                        tuningSystemShortName(system),
                        formatSignedCents(systemCents),
                        formatSignedCents(systemCents + cents),
                    )
                } else {
                    stringResource(R.string.fine_hint_equal)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onConfirm(candidate, cents) },
                    enabled = Pitch.isSupported(candidate),
                ) { Text(stringResource(R.string.picker_confirm, candidate.label)) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** −1 · −0,1 · valor · +0,1 · +1, y «0» para volver a la nota sin ajuste. */
@Composable
private fun CentsStepper(cents: Double, onChange: (Double) -> Unit) {
    fun step(delta: Double) = onChange(roundCents((cents + delta).coerceIn(-MAX_CENTS_OFFSET, MAX_CENTS_OFFSET)))

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        StepButton(-1.0, cents > -MAX_CENTS_OFFSET) { step(-1.0) }
        StepButton(-0.1, cents > -MAX_CENTS_OFFSET) { step(-0.1) }
        Text(
            text = stringResource(R.string.cents_value, formatSignedCents(cents)),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        StepButton(0.1, cents < MAX_CENTS_OFFSET) { step(0.1) }
        StepButton(1.0, cents < MAX_CENTS_OFFSET) { step(1.0) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        TextButton(onClick = { onChange(0.0) }, enabled = cents != 0.0) {
            Text(stringResource(R.string.fine_reset))
        }
    }
}

@Composable
private fun StepButton(delta: Double, enabled: Boolean, onClick: () -> Unit) {
    val amount = formatSignedCents(abs(delta)).removePrefix("+")
    val description = stringResource(if (delta > 0) R.string.fine_increase else R.string.fine_decrease, amount)
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 8.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics { contentDescription = description },
    ) { Text(formatSignedCents(delta), maxLines = 1) }
}

/** Céntimos con signo y un decimal («+13,7», «−2,0», «0,0»), en el formato del idioma del equipo. */
fun formatSignedCents(cents: Double): String {
    val rounded = roundCents(cents)
    val text = String.format(java.util.Locale.getDefault(), "%.1f", abs(rounded))
    return when {
        rounded > 0 -> "+$text"
        rounded < 0 -> "−$text"
        else -> text
    }
}
