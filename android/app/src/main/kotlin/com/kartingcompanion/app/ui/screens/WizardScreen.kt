package com.kartingcompanion.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kartingcompanion.app.data.CommentDraft
import com.kartingcompanion.app.data.CommentKind
import com.kartingcompanion.app.data.PointsFormat
import com.kartingcompanion.app.data.RaceDraft
import com.kartingcompanion.app.data.SessionDraft
import com.kartingcompanion.app.data.SessionType
import com.kartingcompanion.app.ui.WizardVm
import com.kartingcompanion.app.ui.appContainer
import com.kartingcompanion.app.ui.components.EmptyHint
import com.kartingcompanion.app.ui.components.LabeledValue
import com.kartingcompanion.app.ui.components.WarningBanner
import com.kartingcompanion.app.ui.prettyDate
import com.kartingcompanion.app.ui.sessionTitle
import com.kartingcompanion.parser.RaceFacerParser
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val stepTitles = listOf("Race details", "Sessions", "Penalties and notes", "Review")

private val formatSuggestions = listOf("Superpole", "Qualy + Race", "Race only", "Sprint", "Endurance", "Free practice")
private val categorySuggestions = listOf("+85", "+95")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WizardScreen(championshipId: Long?, raceId: Long?, onClose: () -> Unit, onSaved: (Long) -> Unit) {
    val container = appContainer()
    val vm: WizardVm = viewModel(
        key = "wizard-$championshipId-$raceId",
        factory = viewModelFactory { initializer { WizardVm(container.repository, container.pdfImporter, championshipId, raceId) } },
    )
    val ui by vm.ui.collectAsStateWithLifecycle()
    var confirmExit by remember { mutableStateOf(false) }
    val requestClose = { if (ui.dirty) confirmExit = true else onClose() }
    BackHandler { if (ui.step > 0) vm.goTo(ui.step - 1) else requestClose() }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                (if (vm.isEdit) "Edit race" else if (championshipId != null) "Add race" else "New free race"),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                "Step ${ui.step + 1} of ${stepTitles.size}: ${stepTitles[ui.step]}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    navigationIcon = { IconButton(onClick = requestClose) { Icon(Icons.Default.Close, contentDescription = "Close wizard") } },
                )
                LinearProgressIndicator(progress = { (ui.step + 1f) / stepTitles.size }, modifier = Modifier.fillMaxWidth())
            }
        },
        bottomBar = {
            BottomAppBar {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { if (ui.step > 0) vm.goTo(ui.step - 1) else requestClose() }) {
                        Text(if (ui.step > 0) "Back" else "Cancel")
                    }
                    if (ui.step < stepTitles.lastIndex) {
                        Button(onClick = { vm.goTo(ui.step + 1) }, enabled = !ui.loading && (ui.step != 0 || ui.draft.essentialsComplete) && !ui.parsing) {
                            Text("Next")
                        }
                    } else {
                        Button(onClick = { vm.save(onSaved) }, enabled = ui.draft.essentialsComplete && !ui.saving && !ui.loading) {
                            Icon(Icons.Default.Check, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (vm.isEdit) "Save changes" else "Save race")
                        }
                    }
                }
            }
        },
        modifier = Modifier.imePadding(),
    ) { padding ->
        if (ui.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            when (ui.step) {
                0 -> DetailsStep(ui.draft, vm, ui.championshipName, ui.championshipPoints)
                1 -> SessionsStep(ui.draft, vm, ui.parsing, ui.error)
                2 -> CommentsStep(ui.draft, vm)
                else -> ReviewStep(ui.draft, ui.championshipName) { vm.goTo(it) }
            }
        }
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Discard changes?") },
            text = { Text("Your unsaved race details will be lost.") },
            confirmButton = { TextButton(onClick = { confirmExit = false; onClose() }) { Text("Discard") } },
            dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Keep editing") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailsStep(d: RaceDraft, vm: WizardVm, championshipName: String?, championshipPoints: PointsFormat?) {
    Text(
        if (championshipName != null) "Championship: $championshipName" else "Free race (no championship)",
        style = MaterialTheme.typography.titleSmall,
    )
    Text("Fields marked * are required. Everything else can stay blank.", style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)

    OutlinedTextField(d.format, vm::setFormat, Modifier.fillMaxWidth(), label = { Text("Race format *") }, singleLine = true,
        supportingText = { Text("e.g. Superpole: one qualifying lap + short race") })
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        formatSuggestions.forEach { f -> FilterChip(selected = d.format == f, onClick = { vm.setFormat(f) }, label = { Text(f) }) }
    }

    OutlinedTextField(d.category, vm::setCategory, Modifier.fillMaxWidth(), label = { Text("Category *") }, singleLine = true,
        supportingText = { Text("Weight class such as +85 or +95") })
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        categorySuggestions.forEach { c -> FilterChip(selected = d.category == c, onClick = { vm.setCategory(c) }, label = { Text(c) }) }
    }

    OutlinedTextField(d.group, vm::setGroup, Modifier.fillMaxWidth(), label = { Text("Group *") }, singleLine = true,
        supportingText = { Text("e.g. Heat D or Grupo A") })
    val heats = d.sessions.mapNotNull { it.heat.takeIf { h -> h.isNotBlank() } }.distinct()
    if (heats.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        heats.forEach { h -> FilterChip(selected = d.group == "Heat $h", onClick = { vm.setGroup("Heat $h") }, label = { Text("Heat $h (from PDF)") }) }
    }

    HorizontalDivider()
    OutlinedTextField(d.name, vm::setName, Modifier.fillMaxWidth(), label = { Text("Race name (optional)") }, singleLine = true)
    DateField(d.date, vm::setDate)
    OutlinedTextField(d.venue, vm::setVenue, Modifier.fillMaxWidth(), label = { Text("Venue (optional)") }, singleLine = true)

    Text("Points system (optional)", style = MaterialTheme.typography.titleSmall)
    PointsEditor(
        d.points, vm::setPoints,
        noneLabel = if (championshipPoints != null) "Use championship (${championshipPoints.label})" else "None",
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(value: String, onChange: (String) -> Unit) {
    var show by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = value, onValueChange = onChange, modifier = Modifier.weight(1f), singleLine = true,
            label = { Text("Date (optional)") }, placeholder = { Text("yyyy-mm-dd") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        OutlinedButton(onClick = { show = true }) { Text("Pick") }
    }
    if (show) {
        val initial = runCatching { LocalDate.parse(value).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli() }.getOrNull()
        val state = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { show = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()) }
                    show = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { show = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionsStep(d: RaceDraft, vm: WizardVm, parsing: Boolean, error: String?) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> vm.importPdfs(uris) }
    Text(
        "A race can have several sessions (qualifying, race, free practice). Import a RaceFacer results PDF for each one; it is parsed on this device.",
        style = MaterialTheme.typography.bodyMedium,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { picker.launch(arrayOf("application/pdf")) }, enabled = !parsing) { Icon(Icons.Default.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Import PDF") }
        OutlinedButton(onClick = { vm.addSession() }, enabled = !parsing) { Text("Session without PDF") }
    }
    if (parsing) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
        Text("Reading PDF...")
    }
    if (error != null) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                Text(error, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                TextButton(onClick = vm::dismissError) { Text("Dismiss") }
            }
        }
    }
    if (d.sessions.isEmpty() && !parsing) EmptyHint("No sessions yet. You can also skip this step and add sessions later.")
    d.sessions.forEach { s -> SessionCard(s, d.category, vm) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionCard(s: SessionDraft, raceCategory: String, vm: WizardVm) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(sessionTitle(s.name, s.type.label, s.heat), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { vm.removeSession(s.key) }) { Icon(Icons.Default.Delete, contentDescription = "Remove session") }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SessionType.entries.forEach { t ->
                    FilterChip(selected = s.type == t, onClick = { vm.updateSession(s.key) { it.copy(type = t) } }, label = { Text(t.label) })
                }
            }
            OutlinedTextField(s.name, { v -> vm.updateSession(s.key) { it.copy(name = v) } }, Modifier.fillMaxWidth(), label = { Text("Session name (optional)") }, singleLine = true)
            val sheet = s.sheet
            if (sheet != null) {
                val first = sheet.rows.firstOrNull()
                val fastest = sheet.rows.filter { it.bestLapMs != null }.minByOrNull { it.bestLapMs!! }
                Text(
                    buildString {
                        append("${s.fileName}: ${sheet.rows.size} drivers")
                        if (sheet.durationRaw != null) append(", duration ${sheet.durationRaw}")
                        if (sheet.penalties.isNotEmpty()) append(", ${sheet.penalties.size} penalties")
                        if (first != null) append("\nP1: ${first.driver} (kart ${first.kart})")
                        if (fastest != null) append("\nFastest lap: ${fastest.driver} ${com.kartingcompanion.app.ui.formatLap(fastest.bestLapMs)}")
                        val guess = RaceFacerParser.guessCategory(s.fileName)
                        if (guess != null && raceCategory.isNotBlank() && guess != raceCategory) append("\nFile name suggests category $guess, race is $raceCategory.")
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
                WarningBanner(sheet.warnings)
            } else {
                Text("No PDF attached.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommentsStep(d: RaceDraft, vm: WizardVm) {
    var kind by remember { mutableStateOf(CommentKind.PENALTY) }
    var sessionKey by remember { mutableStateOf<String?>(null) }
    var kart by remember { mutableStateOf("") }
    var driver by remember { mutableStateOf("") }
    var seconds by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }

    Text(
        "Add penalties, warnings or notes that are not in the PDF. Penalties already printed in the PDF are imported automatically.",
        style = MaterialTheme.typography.bodyMedium,
    )
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CommentKind.entries.forEach { k -> FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.label) }) }
            }
            if (d.sessions.isNotEmpty()) {
                Text("Applies to", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = sessionKey == null, onClick = { sessionKey = null }, label = { Text("Whole race") })
                    d.sessions.forEach { s ->
                        FilterChip(selected = sessionKey == s.key, onClick = { sessionKey = s.key }, label = { Text(sessionTitle(s.name, s.type.label, s.heat)) })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(kart, { kart = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f), label = { Text("Kart") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                if (kind == CommentKind.PENALTY) {
                    OutlinedTextField(seconds, { seconds = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f), label = { Text("Seconds") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
            }
            OutlinedTextField(driver, { driver = it }, Modifier.fillMaxWidth(), label = { Text("Driver (optional)") }, singleLine = true)
            OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text("Comment") }, minLines = 2)
            Button(
                onClick = {
                    vm.addComment(CommentDraft(sessionKey = sessionKey, kind = kind, kart = kart.toIntOrNull(), driver = driver, seconds = seconds.toIntOrNull(), text = text))
                    kart = ""; driver = ""; seconds = ""; text = ""
                },
                enabled = text.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Add ${kind.label.lowercase()}") }
        }
    }
    if (d.comments.isEmpty()) EmptyHint("Nothing added. This step is optional.")
    d.comments.forEach { c ->
        ListItem(
            overlineContent = { Text(c.kind.label + (c.sessionKey?.let { k -> d.sessions.firstOrNull { it.key == k }?.let { s -> " | " + sessionTitle(s.name, s.type.label, s.heat) } } ?: "")) },
            headlineContent = { Text(c.text) },
            supportingContent = {
                val bits = listOfNotNull(c.kart?.let { "Kart $it" }, c.driver.takeIf { it.isNotBlank() }, c.seconds?.let { "+$it s" })
                if (bits.isNotEmpty()) Text(bits.joinToString(" | "))
            },
            trailingContent = { IconButton(onClick = { vm.removeComment(c.key) }) { Icon(Icons.Default.Delete, contentDescription = "Remove comment") } },
        )
        HorizontalDivider()
    }
}

@Composable
private fun ReviewStep(d: RaceDraft, championshipName: String?, onEditStep: (Int) -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(16.dp)) {
            LabeledValue("Championship", championshipName ?: "Free race")
            LabeledValue("Format", d.format)
            Row(Modifier.fillMaxWidth()) {
                LabeledValue("Category", d.category, Modifier.weight(1f))
                LabeledValue("Group", d.group, Modifier.weight(1f))
            }
            LabeledValue("Name", d.name)
            LabeledValue("Date", d.date.takeIf { it.isNotBlank() }?.let(::prettyDate).orEmpty())
            LabeledValue("Venue", d.venue)
            LabeledValue("Points system", d.points?.summary().orEmpty())
            TextButton(onClick = { onEditStep(0) }) { Text("Edit details") }
        }
    }
    Text("Sessions (${d.sessions.size})", style = MaterialTheme.typography.titleMedium)
    if (d.sessions.isEmpty()) EmptyHint("No sessions. You can add them later by editing the race.")
    d.sessions.forEach { s ->
        ListItem(
            headlineContent = { Text(sessionTitle(s.name, s.type.label, s.heat)) },
            supportingContent = { Text(s.sheet?.let { "${it.rows.size} drivers from ${s.fileName}" } ?: "No PDF") },
        )
    }
    TextButton(onClick = { onEditStep(1) }) { Text("Edit sessions") }
    Text("Comments (${d.comments.size})", style = MaterialTheme.typography.titleMedium)
    TextButton(onClick = { onEditStep(2) }) { Text("Edit comments") }
    if (!d.essentialsComplete) Text("Race format, category and group are required.", color = MaterialTheme.colorScheme.error)
    Spacer(Modifier.height(8.dp))
}
