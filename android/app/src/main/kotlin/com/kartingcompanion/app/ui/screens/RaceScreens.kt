package com.kartingcompanion.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kartingcompanion.app.data.CommentEntity
import com.kartingcompanion.app.data.CommentKind
import com.kartingcompanion.app.data.PointsFormat
import com.kartingcompanion.app.data.SessionEntity
import com.kartingcompanion.app.data.SessionType
import com.kartingcompanion.app.data.decodeSheet
import com.kartingcompanion.app.ui.RaceVm
import com.kartingcompanion.app.ui.SessionVm
import com.kartingcompanion.app.ui.appContainer
import com.kartingcompanion.app.ui.components.BackTopBar
import com.kartingcompanion.app.ui.components.EmptyHint
import com.kartingcompanion.app.ui.components.LabeledValue
import com.kartingcompanion.app.ui.components.SectionHeader
import com.kartingcompanion.app.ui.components.WarningBanner
import com.kartingcompanion.app.ui.formatLap
import com.kartingcompanion.app.ui.prettyDate
import com.kartingcompanion.app.ui.raceTitle
import com.kartingcompanion.app.ui.sessionTitle
import com.kartingcompanion.parser.ParsedRow

fun SessionEntity.typeLabel(): String = runCatching { SessionType.valueOf(type).label }.getOrDefault(type)

private fun CommentEntity.describe(): String =
    listOfNotNull(
        kart?.let { "Kart $it" },
        driver.takeIf { it.isNotBlank() },
        seconds?.takeIf { it > 0 }?.let { "+$it s" },
    ).joinToString(" | ")

@Composable
fun RaceScreen(id: Long, onBack: () -> Unit, onEdit: () -> Unit, onOpenSession: (Long) -> Unit) {
    val repo = appContainer().repository
    val vm: RaceVm = viewModel(key = "race$id", factory = viewModelFactory { initializer { RaceVm(repo, id) } })
    val st by vm.state.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    val race = st.race

    Scaffold(
        topBar = {
            BackTopBar(race?.let { raceTitle(it.name, it.date, it.category, it.raceGroup) } ?: "Race", onBack) {
                IconButton(onClick = onEdit, enabled = race != null) { Icon(Icons.Default.Edit, contentDescription = "Edit race") }
                IconButton(onClick = { confirmDelete = true }, enabled = race != null) { Icon(Icons.Default.Delete, contentDescription = "Delete race") }
            }
        },
    ) { padding ->
        if (race == null) {
            if (st.loaded) EmptyHint("This race no longer exists.", Modifier.padding(padding).padding(16.dp))
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        LabeledValue("Championship", st.championshipName ?: "Free race")
                        LabeledValue("Format", race.format)
                        Row(Modifier.fillMaxWidth()) {
                            LabeledValue("Category", race.category, Modifier.weight(1f))
                            LabeledValue("Group", race.raceGroup, Modifier.weight(1f))
                        }
                        LabeledValue("Date", race.date.takeIf { it.isNotBlank() }?.let(::prettyDate).orEmpty())
                        LabeledValue("Venue", race.venue)
                        LabeledValue("Points system", PointsFormat.decode(race.pointsJson)?.summary().orEmpty())
                    }
                }
            }
            item { SectionHeader("Sessions", "Edit", onEdit) }
            if (st.sessions.isEmpty()) item { EmptyHint("No sessions yet. Edit the race to add sessions and import PDFs.") }
            items(st.sessions, key = { "s${it.id}" }) { s ->
                val sheet = remember(s.parsedJson) { decodeSheet(s.parsedJson) }
                Card(onClick = { onOpenSession(s.id) }, Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(s.typeLabel(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(sessionTitle(s.name, s.typeLabel(), s.heat), style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (sheet != null) {
                                val first = sheet.rows.firstOrNull()
                                "${sheet.rows.size} drivers" + (first?.let { " | P1 ${it.driver}" } ?: "")
                            } else "No results imported",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item { SectionHeader("Penalties, warnings and notes") }
            if (st.comments.isEmpty()) item { EmptyHint("No comments. Add them from the race wizard.") }
            items(st.comments, key = { "c${it.id}" }) { c ->
                ListItem(
                    overlineContent = { Text(runCatching { CommentKind.valueOf(c.kind).label }.getOrDefault(c.kind)) },
                    headlineContent = { Text(c.text.ifBlank { "(no text)" }) },
                    supportingContent = { c.describe().takeIf { it.isNotBlank() }?.let { Text(it) } },
                )
                HorizontalDivider()
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete race?") },
            text = { Text("The race with its sessions and comments will be removed from this device.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; vm.delete(onBack) }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun SessionScreen(id: Long, onBack: () -> Unit) {
    val repo = appContainer().repository
    val vm: SessionVm = viewModel(key = "session$id", factory = viewModelFactory { initializer { SessionVm(repo, id) } })
    val st by vm.state.collectAsStateWithLifecycle()
    val s = st.session
    val sheet = remember(s?.parsedJson) { decodeSheet(s?.parsedJson) }
    var expanded by remember { mutableStateOf<Int?>(null) }

    Scaffold(topBar = { BackTopBar(s?.let { sessionTitle(it.name, it.typeLabel(), it.heat) } ?: "Session", onBack) }) { padding ->
        if (s == null) {
            if (st.loaded) EmptyHint("This session no longer exists.", Modifier.padding(padding).padding(16.dp))
            return@Scaffold
        }
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        listOfNotNull(s.typeLabel(), st.race?.category, st.race?.raceGroup, s.date.takeIf { it.isNotBlank() }?.let(::prettyDate))
                            .filter { it.isNotBlank() }.joinToString(" | "),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    sheet?.let {
                        Text(
                            listOfNotNull(it.event.takeIf { e -> e.isNotBlank() }, it.durationRaw?.let { d -> "Duration $d" }, s.fileName.takeIf { f -> f.isNotBlank() })
                                .joinToString(" | "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        WarningBanner(it.warnings)
                    }
                }
            }
            if (sheet == null) {
                item { EmptyHint("No results were imported for this session.", Modifier.padding(horizontal = 16.dp)) }
            } else {
                if (sheet.penalties.isNotEmpty() || st.comments.isNotEmpty()) {
                    item { SectionHeader("Penalties and notes", modifier = Modifier.padding(horizontal = 16.dp)) }
                    items(sheet.penalties) { p ->
                        ListItem(
                            overlineContent = { Text("Penalty from PDF | +${p.seconds} s") },
                            headlineContent = { Text(p.reason) },
                            supportingContent = { Text(listOfNotNull(p.kart?.let { "Kart $it" }, p.driver.takeIf { d -> d.isNotBlank() }).joinToString(" | ")) },
                        )
                    }
                    items(st.comments, key = { "n${it.id}" }) { c ->
                        ListItem(
                            overlineContent = { Text(runCatching { CommentKind.valueOf(c.kind).label }.getOrDefault(c.kind)) },
                            headlineContent = { Text(c.text.ifBlank { "(no text)" }) },
                            supportingContent = { c.describe().takeIf { it.isNotBlank() }?.let { d -> Text(d) } },
                        )
                    }
                }
                item { SectionHeader("Results", modifier = Modifier.padding(horizontal = 16.dp)) }
                items(sheet.rows, key = { "r${it.pos}-${it.kart}" }) { row ->
                    ResultRow(row, isRace = s.type == SessionType.RACE.name, open = expanded == row.pos) {
                        expanded = if (expanded == row.pos) null else row.pos
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun ResultRow(row: ParsedRow, isRace: Boolean, open: Boolean, onToggle: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${row.pos}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(32.dp))
            Column(Modifier.weight(1f)) {
                Text(row.driver, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                    buildList {
                        add("Kart ${row.kart}")
                        add("${row.laps} lap${if (row.laps == 1) "" else "s"}")
                        if (row.status == "dns") add("DNS")
                        if (row.penaltySeconds > 0) add("+${row.penaltySeconds} s penalty") else if (row.penaltyFlag) add("penalty")
                        if (row.gapRaw != "-" && row.gapRaw.isNotBlank()) add("gap ${row.gapRaw}")
                    }.joinToString(" | "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(formatLap(row.bestLapMs), style = MaterialTheme.typography.titleSmall)
                Text("best", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        AnimatedVisibility(open) {
            Column(Modifier.padding(start = 32.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (row.lapTimesMs.isEmpty()) Text("No lap times in the PDF.", style = MaterialTheme.typography.bodySmall)
                else {
                    row.lapTimesMs.forEachIndexed { i, ms ->
                        val best = ms == row.bestLapMs
                        Text(
                            "Lap ${i + 1}: ${formatLap(ms)}" + if (best) "  (best)" else "",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (best) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                    if (!row.lapTimesComplete) Text("Lap list incomplete in the PDF (${row.lapTimesMs.size} of ${row.laps}).", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary)
                }
                if (isRace && row.totalTimeRaw.isNotBlank()) Text("Total ${row.totalTimeRaw}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
