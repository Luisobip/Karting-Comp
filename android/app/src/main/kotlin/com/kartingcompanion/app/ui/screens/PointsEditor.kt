package com.kartingcompanion.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kartingcompanion.app.data.PointsFormat

/** Optional points system editor: pick a preset or type per-place points. null means "no points system". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PointsEditor(value: PointsFormat?, onChange: (PointsFormat?) -> Unit, modifier: Modifier = Modifier, noneLabel: String = "None") {
    var custom by remember { mutableStateOf(value != null && PointsFormat.presets.none { it.places == value.places && it.label == value.label }) }
    var placesText by remember { mutableStateOf(value?.places?.joinToString(", ").orEmpty()) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = value == null && !custom, onClick = { custom = false; onChange(null) }, label = { Text(noneLabel) })
            PointsFormat.presets.forEach { p ->
                FilterChip(
                    selected = !custom && value?.label == p.label,
                    onClick = {
                        custom = false
                        placesText = p.places.joinToString(", ")
                        onChange(p.copy(poleBonus = value?.poleBonus ?: 0, fastestLapBonus = value?.fastestLapBonus ?: 0))
                    },
                    label = { Text(p.label) },
                )
            }
            FilterChip(
                selected = custom,
                onClick = {
                    custom = true
                    val places = PointsFormat.parsePlaces(placesText)
                    onChange(PointsFormat("Custom", places, value?.poleBonus ?: 0, value?.fastestLapBonus ?: 0))
                },
                label = { Text("Custom") },
            )
        }
        if (custom) {
            OutlinedTextField(
                value = placesText,
                onValueChange = {
                    placesText = it
                    onChange(PointsFormat("Custom", PointsFormat.parsePlaces(it), value?.poleBonus ?: 0, value?.fastestLapBonus ?: 0))
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Points per place (1st, 2nd, ...)") },
                placeholder = { Text("25, 18, 15, 12, 10") },
                supportingText = { Text("Separate with commas or spaces") },
            )
        }
        if (value != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField("Pole bonus", value.poleBonus, Modifier.weight(1f)) { onChange(value.copy(poleBonus = it)) }
                NumberField("Fastest lap bonus", value.fastestLapBonus, Modifier.weight(1f)) { onChange(value.copy(fastestLapBonus = it)) }
            }
            Text(value.summary(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NumberField(label: String, value: Int, modifier: Modifier, onChange: (Int) -> Unit) {
    var text by remember(value) { mutableStateOf(if (value == 0) "" else value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { t -> text = t.filter { it.isDigit() }.take(3); onChange(text.toIntOrNull() ?: 0) },
        modifier = modifier,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}
