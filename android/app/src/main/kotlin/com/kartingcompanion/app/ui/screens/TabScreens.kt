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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kartingcompanion.app.data.SessionListItem
import com.kartingcompanion.app.data.SessionType
import com.kartingcompanion.app.ui.AccountVm
import com.kartingcompanion.app.ui.HomeVm
import com.kartingcompanion.app.ui.SessionsVm
import com.kartingcompanion.app.ui.appContainer
import com.kartingcompanion.app.ui.components.ChampionshipCard
import com.kartingcompanion.app.ui.components.EmptyHint
import com.kartingcompanion.app.ui.components.RaceCard
import com.kartingcompanion.app.ui.components.SectionHeader
import com.kartingcompanion.app.ui.components.TabTopBar
import com.kartingcompanion.app.ui.formatLap
import com.kartingcompanion.app.ui.prettyDate
import com.kartingcompanion.app.ui.sessionTitle

@Composable
fun HomeScreen(
    onOpenChampionship: (Long) -> Unit,
    onNewChampionship: () -> Unit,
    onOpenRace: (Long) -> Unit,
    onNewFreeRace: () -> Unit,
) {
    val repo = appContainer().repository
    val vm: HomeVm = viewModel(factory = viewModelFactory { initializer { HomeVm(repo) } })
    val championships by vm.championships.collectAsStateWithLifecycle()
    val freeRaces by vm.freeRaces.collectAsStateWithLifecycle()
    val lastRace by vm.lastRace.collectAsStateWithLifecycle()

    Scaffold(topBar = { TabTopBar("Karting Companion") }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { SectionHeader("Championships", "New", onNewChampionship) }
            if (championships.isEmpty()) item { EmptyHint("No championships yet. Create one to start adding races and results.") }
            items(championships, key = { "c${it.id}" }) { ChampionshipCard(it, onClick = { onOpenChampionship(it.id) }) }

            item { SectionHeader("Free races", "New", onNewFreeRace) }
            if (freeRaces.isEmpty()) item { EmptyHint("One-off races outside a championship show up here.") }
            items(freeRaces, key = { "f${it.id}" }) { RaceCard(it, onClick = { onOpenRace(it.id) }) }

            item { SectionHeader("Last race") }
            val last = lastRace
            if (last == null) item { EmptyHint("Your most recent race will appear here.") }
            else item { RaceCard(last, onClick = { onOpenRace(last.id) }) }
        }
    }
}

@Composable
fun AllSessionsScreen(onOpenSession: (Long) -> Unit) {
    val repo = appContainer().repository
    val vm: SessionsVm = viewModel(factory = viewModelFactory { initializer { SessionsVm(repo) } })
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()

    Scaffold(topBar = { TabTopBar("All sessions") }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { vm.query.value = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Search sessions, drivers, races") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { vm.query.value = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            )
            if (sessions.isEmpty()) {
                EmptyHint(
                    if (query.isBlank()) "No sessions yet. Add a race and import a results PDF." else "No sessions match \"$query\".",
                    Modifier.padding(horizontal = 16.dp),
                )
            } else {
                val grouped = sessions.groupBy { it.date.ifBlank { "" } }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                    grouped.forEach { (date, list) ->
                        item(key = "h$date") {
                            Text(
                                if (date.isBlank()) "No date" else prettyDate(date),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
                            )
                        }
                        items(list, key = { "s${it.id}" }) { SessionRow(it) { onOpenSession(it.id) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionRow(s: SessionListItem, onClick: () -> Unit) {
    val type = runCatching { SessionType.valueOf(s.type).label }.getOrDefault(s.type)
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(sessionTitle(s.name, type, s.heat)) },
        supportingContent = {
            Text(
                listOf(s.championshipName ?: "Free race", s.raceName.ifBlank { null }, s.raceCategory, s.raceGroup)
                    .filterNotNull().filter { it.isNotBlank() }.distinct().joinToString(" | ")
            )
        },
        overlineContent = { Text(type) },
        trailingContent = { if (s.fileName.isNotBlank()) Text("PDF", style = MaterialTheme.typography.labelSmall) },
        colors = ListItemDefaults.colors(),
    )
    HorizontalDivider()
}

@Composable
fun AccountScreen() {
    val repo = appContainer().repository
    val vm: AccountVm = viewModel(factory = viewModelFactory { initializer { AccountVm(repo) } })
    val stats by vm.stats.collectAsStateWithLifecycle()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Scaffold(topBar = { TabTopBar("Account") }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Sign in", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Accounts and cloud sync are not available yet. Your data stays on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                        OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Password") }, singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                        Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) { Text("Sign in (coming soon)") }
                    }
                }
            }
            item { Text("Your stats", style = MaterialTheme.typography.titleLarge) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Championships", stats.championships.toString(), Modifier.weight(1f))
                    StatCard("Races", stats.races.toString(), Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Sessions", stats.sessions.toString(), Modifier.weight(1f))
                    StatCard("Drivers seen", stats.drivers.toString(), Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Fastest lap imported", stats.bestLapMs?.let(::formatLap) ?: "-", Modifier.weight(1f))
                    StatCard("Personal report", "Coming soon", Modifier.weight(1f))
                }
            }
            item {
                Text(
                    "Driver and kart performance reports will build on these sessions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}
