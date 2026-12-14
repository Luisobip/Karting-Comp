package com.kartingcompanion.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kartingcompanion.app.data.PointsFormat
import com.kartingcompanion.app.ui.ChampionshipVm
import com.kartingcompanion.app.ui.NewChampionshipVm
import com.kartingcompanion.app.ui.SeasonStats
import com.kartingcompanion.app.ui.SeasonVm
import com.kartingcompanion.app.ui.appContainer
import com.kartingcompanion.app.ui.components.BackTopBar
import com.kartingcompanion.app.ui.components.EmptyHint
import com.kartingcompanion.app.ui.components.RaceCard
import com.kartingcompanion.app.ui.components.SectionHeader
import com.kartingcompanion.app.ui.formatLap

@Composable
fun NewChampionshipScreen(onBack: () -> Unit, onCreated: (Long) -> Unit) {
    val repo = appContainer().repository
    val vm: NewChampionshipVm = viewModel(factory = viewModelFactory { initializer { NewChampionshipVm(repo) } })
    var name by remember { mutableStateOf("") }
    var season by remember { mutableStateOf("") }
    var withPoints by remember { mutableStateOf(false) }
    var points by remember { mutableStateOf<PointsFormat?>(PointsFormat.presets.first()) }

    Scaffold(topBar = { BackTopBar("New championship", onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name *") }, singleLine = true)
            OutlinedTextField(season, { season = it }, Modifier.fillMaxWidth(), label = { Text("Season (optional)") }, singleLine = true)
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text("Points system", style = MaterialTheme.typography.titleMedium)
                            Text("Optional. Used for season standings; you can leave it blank.", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = withPoints, onCheckedChange = { withPoints = it; if (!it) points = null else if (points == null) points = PointsFormat.presets.first() })
                    }
                    if (withPoints) PointsEditor(points, { points = it }, noneLabel = "Decide later")
                }
            }
            Button(
                onClick = { vm.save(name, season, if (withPoints) points?.takeIf { it.places.isNotEmpty() } else null, onCreated) },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Create championship") }
        }
    }
}

@Composable
fun ChampionshipScreen(
    id: Long,
    onBack: () -> Unit,
    onAddRace: () -> Unit,
    onOpenRace: (Long) -> Unit,
    onOpenSeason: () -> Unit,
) {
    val repo = appContainer().repository
    val vm: ChampionshipVm = viewModel(key = "champ$id", factory = viewModelFactory { initializer { ChampionshipVm(repo, id) } })
    val champ by vm.championship.collectAsStateWithLifecycle()
    val races by vm.races.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            BackTopBar(champ?.name ?: "Championship", onBack) {
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, contentDescription = "Delete championship") }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onAddRace, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Add race") })
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(champ?.season?.ifBlank { "No season set" } ?: "", style = MaterialTheme.typography.titleMedium)
                        Text(
                            PointsFormat.decode(champ?.pointsJson)?.summary() ?: "No points system",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            item {
                OutlinedButton(onClick = onOpenSeason, modifier = Modifier.fillMaxWidth()) { Text("Standings, drivers and karts") }
            }
            item { SectionHeader("Races") }
            if (races.isEmpty()) item { EmptyHint("No races yet. Tap Add race to start the wizard.") }
            items(races, key = { it.id }) { RaceCard(it, onClick = { onOpenRace(it.id) }) }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete championship?") },
            text = { Text("This removes the championship with all its races, sessions and comments from this device.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; vm.delete(onBack) }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeasonScreen(id: Long, onBack: () -> Unit) {
    val repo = appContainer().repository
    val vm: SeasonVm = viewModel(key = "season$id", factory = viewModelFactory { initializer { SeasonVm(repo, id) } })
    val st by vm.state.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    var category by remember { mutableStateOf<String?>(null) }
    val categories = st.races.values.map { it.category }.distinct().sorted()
    val champPoints = PointsFormat.decode(st.championship?.pointsJson)

    Scaffold(topBar = { BackTopBar(st.championship?.name?.let { "$it season" } ?: "Season", onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                listOf("Standings", "Drivers", "Karts").forEachIndexed { i, t ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) })
                }
            }
            if (categories.size > 1) {
                FlowRow(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = category == null, onClick = { category = null }, label = { Text("All") })
                    categories.forEach { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
                }
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                when (tab) {
                    0 -> {
                        val rows = SeasonStats.standings(st.sessions, st.races, champPoints, category)
                        if (rows.isEmpty()) item { EmptyHint("No race results imported yet.", Modifier.padding(16.dp)) }
                        else {
                            if (champPoints == null) item { EmptyHint("No points system set: ordered by wins and best finish.", Modifier.padding(horizontal = 16.dp)) }
                            itemsIndexed(rows) { i, r ->
                                ListItem(
                                    leadingContent = { Text("${i + 1}", style = MaterialTheme.typography.titleMedium) },
                                    headlineContent = { Text(r.driver) },
                                    supportingContent = { Text("${r.races} race${if (r.races == 1) "" else "s"} | ${r.wins} win${if (r.wins == 1) "" else "s"} | best P${r.bestPos ?: "-"}") },
                                    trailingContent = { if (champPoints != null) Text("${r.points} pts", style = MaterialTheme.typography.titleMedium) },
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                    1 -> {
                        val rows = SeasonStats.drivers(st.sessions, st.races, category)
                        if (rows.isEmpty()) item { EmptyHint("Drivers appear once you import a results PDF.", Modifier.padding(16.dp)) }
                        items(rows, key = { it.driver }) { r ->
                            ListItem(
                                headlineContent = { Text(r.driver) },
                                supportingContent = { Text("${r.sessions} session${if (r.sessions == 1) "" else "s"} | karts ${r.karts.joinToString(", ")}") },
                                trailingContent = { Text(formatLap(r.bestLapMs)) },
                            )
                            HorizontalDivider()
                        }
                    }
                    else -> {
                        val rows = SeasonStats.karts(st.sessions, st.races, category)
                        if (rows.isEmpty()) item { EmptyHint("Kart numbers appear once you import a results PDF.", Modifier.padding(16.dp)) }
                        items(rows, key = { it.kart }) { r ->
                            ListItem(
                                headlineContent = { Text("Kart ${r.kart}") },
                                supportingContent = { Text("${r.sessions} session${if (r.sessions == 1) "" else "s"} | ${r.drivers.joinToString()}") },
                                trailingContent = { Text(formatLap(r.bestLapMs)) },
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}
