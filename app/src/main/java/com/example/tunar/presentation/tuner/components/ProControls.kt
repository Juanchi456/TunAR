package com.example.tunar.presentation.tuner.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.tunar.R
import com.example.tunar.domain.model.NoteName
import com.example.tunar.domain.model.TuningProfile
import com.example.tunar.domain.model.TuningSystem
import java.util.Locale

/**
 * Selector de afinación (Modo Pro): presets incluidos, perfiles guardados y el acceso a
 * «Mis perfiles». Muestra «Personalizado» si el perfil no coincide con ninguno.
 */
@Composable
fun PresetSelector(
    presets: List<TuningProfile>,
    savedProfiles: List<TuningProfile>,
    matchingPreset: TuningProfile?,
    onPresetSelected: (TuningProfile) -> Unit,
    onManageProfiles: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(
                text = stringResource(
                    R.string.preset_label,
                    matchingPreset?.name ?: stringResource(R.string.preset_custom),
                ),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Start,
                maxLines = 1,
            )
            Icon(Icons.Filled.ArrowDropDown, contentDescription = stringResource(R.string.preset_choose))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            @Composable
            fun item(profile: TuningProfile) = DropdownMenuItem(
                text = {
                    Column {
                        Text(profile.name)
                        Text(
                            profileSummary(profile),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                leadingIcon = {
                    if (profile.id == matchingPreset?.id) Icon(Icons.Filled.Check, contentDescription = null)
                },
                onClick = {
                    expanded = false
                    onPresetSelected(profile)
                },
            )

            MenuSection(stringResource(R.string.preset_section_builtin))
            presets.forEach { item(it) }
            if (savedProfiles.isNotEmpty()) {
                HorizontalDivider()
                MenuSection(stringResource(R.string.preset_section_saved))
                savedProfiles.forEach { item(it) }
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.preset_manage)) },
                leadingIcon = { Icon(Icons.Filled.LibraryMusic, contentDescription = null) },
                onClick = {
                    expanded = false
                    onManageProfiles()
                },
            )
        }
    }
}

@Composable
private fun MenuSection(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

/** Resumen de un perfil: cuerdas, sistema (con tónica) y referencia si no es 440 Hz. */
@Composable
fun profileSummary(profile: TuningProfile): String {
    val parts = mutableListOf(profile.strings.joinToString(" ") { it.pitch.label })
    if (profile.tuningSystem.usesTonic) {
        parts += stringResource(R.string.summary_system, tuningSystemShortName(profile.tuningSystem), profile.tonic.symbol)
    }
    if (profile.referenceA4Hz != TuningProfile.DEFAULT_REFERENCE_HZ) {
        parts += stringResource(R.string.reference_value, formatReference(profile.referenceA4Hz))
    }
    return parts.joinToString(" · ")
}

/** Panel de edición del Modo Pro: referencia, sistema de afinación, tónica y cantidad de cuerdas. */
@Composable
fun EditPanel(
    profile: TuningProfile,
    onReferenceChanged: (Double) -> Unit,
    onTuningSystemSelected: (TuningSystem) -> Unit,
    onTonicSelected: (NoteName) -> Unit,
    onAddString: () -> Unit,
    onRemoveString: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.reference_title), style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ReferenceStepper(referenceHz = profile.referenceA4Hz, onReferenceChanged = onReferenceChanged)
                Spacer(Modifier.weight(1f))
                listOf(440.0, 432.0).forEach { hz ->
                    AssistChip(
                        onClick = { onReferenceChanged(hz) },
                        label = { Text(formatReference(hz)) },
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
            Spacer(Modifier.padding(4.dp))
            TuningSystemControls(
                system = profile.tuningSystem,
                tonic = profile.tonic,
                onTuningSystemSelected = onTuningSystemSelected,
                onTonicSelected = onTonicSelected,
            )
            Spacer(Modifier.padding(4.dp))
            Text(stringResource(R.string.strings_title), style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Start) {
                FilledTonalIconButton(onClick = onRemoveString, enabled = profile.canRemoveString) {
                    Icon(Icons.Filled.Remove, stringResource(R.string.strings_remove))
                }
                Text(
                    text = stringResource(R.string.strings_count, profile.strings.size),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(120.dp),
                )
                FilledTonalIconButton(onClick = onAddString, enabled = profile.canAddString) {
                    Icon(Icons.Filled.Add, stringResource(R.string.strings_add))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.strings_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Referencia del La4 con botones para bajarla o subirla de a 1 Hz. */
@Composable
fun ReferenceStepper(
    referenceHz: Double,
    onReferenceChanged: (Double) -> Unit,
    canDecrease: Boolean = true,
    canIncrease: Boolean = true,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(onClick = { onReferenceChanged(referenceHz - 1) }, enabled = canDecrease) {
            Icon(Icons.Filled.Remove, stringResource(R.string.reference_decrease))
        }
        Text(
            text = stringResource(R.string.reference_value, formatReference(referenceHz)),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(120.dp),
        )
        FilledTonalIconButton(onClick = { onReferenceChanged(referenceHz + 1) }, enabled = canIncrease) {
            Icon(Icons.Filled.Add, stringResource(R.string.reference_increase))
        }
    }
}

/** Sistema de afinación (botones segmentados) y tónica, que solo se habilita si el sistema la usa. */
@Composable
private fun TuningSystemControls(
    system: TuningSystem,
    tonic: NoteName,
    onTuningSystemSelected: (TuningSystem) -> Unit,
    onTonicSelected: (NoteName) -> Unit,
) {
    Text(stringResource(R.string.system_title), style = MaterialTheme.typography.labelLarge)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        TuningSystem.entries.forEachIndexed { i, option ->
            SegmentedButton(
                selected = option == system,
                onClick = { onTuningSystemSelected(option) },
                shape = SegmentedButtonDefaults.itemShape(i, TuningSystem.entries.size),
                label = { Text(tuningSystemShortName(option), maxLines = 1) },
            )
        }
    }
    Spacer(Modifier.padding(2.dp))
    var expanded by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = system.usesTonic,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.tonic_label, tonic.symbol))
                Icon(Icons.Filled.ArrowDropDown, contentDescription = stringResource(R.string.tonic_choose))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                NoteName.entries.forEach { note ->
                    DropdownMenuItem(
                        text = { Text(note.symbol) },
                        leadingIcon = { if (note == tonic) Icon(Icons.Filled.Check, contentDescription = null) },
                        onClick = {
                            expanded = false
                            onTonicSelected(note)
                        },
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            stringResource(if (system.usesTonic) R.string.tonic_hint else R.string.tonic_hint_equal),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun tuningSystemShortName(system: TuningSystem): String = stringResource(
    when (system) {
        TuningSystem.EQUAL_TEMPERAMENT -> R.string.system_equal_short
        TuningSystem.JUST_INTONATION -> R.string.system_just_short
        TuningSystem.PYTHAGOREAN -> R.string.system_pythagorean_short
    },
)

private fun formatReference(hz: Double): String =
    if (hz % 1.0 == 0.0) hz.toInt().toString() else String.format(Locale.getDefault(), "%.1f", hz)
