package com.kartingcompanion.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kartingcompanion.app.ui.Routes
import com.kartingcompanion.app.ui.screens.AccountScreen
import com.kartingcompanion.app.ui.screens.AllSessionsScreen
import com.kartingcompanion.app.ui.screens.ChampionshipScreen
import com.kartingcompanion.app.ui.screens.HomeScreen
import com.kartingcompanion.app.ui.screens.NewChampionshipScreen
import com.kartingcompanion.app.ui.screens.RaceScreen
import com.kartingcompanion.app.ui.screens.SeasonScreen
import com.kartingcompanion.app.ui.screens.SessionScreen
import com.kartingcompanion.app.ui.screens.WizardScreen
import com.kartingcompanion.app.ui.theme.KartingTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { KartingTheme { KartingRoot() } }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Default.Home),
    Tab(Routes.SESSIONS, "All sessions", Icons.AutoMirrored.Filled.List),
    Tab(Routes.ACCOUNT, "Account", Icons.Default.Person),
)

@Composable
private fun KartingRoot() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBar = route in tabs.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBar) NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = route == tab.route,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { inner ->
        NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.padding(inner).consumeWindowInsets(inner)) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenChampionship = { nav.navigate(Routes.championship(it)) },
                    onNewChampionship = { nav.navigate(Routes.NEW_CHAMPIONSHIP) },
                    onOpenRace = { nav.navigate(Routes.race(it)) },
                    onNewFreeRace = { nav.navigate(Routes.wizard(null)) },
                )
            }
            composable(Routes.SESSIONS) { AllSessionsScreen(onOpenSession = { nav.navigate(Routes.session(it)) }) }
            composable(Routes.ACCOUNT) { AccountScreen() }
            composable(Routes.NEW_CHAMPIONSHIP) {
                NewChampionshipScreen(
                    onBack = { nav.popBackStack() },
                    onCreated = { id -> nav.navigate(Routes.championship(id)) { popUpTo(Routes.NEW_CHAMPIONSHIP) { inclusive = true } } },
                )
            }
            composable(Routes.CHAMPIONSHIP, listOf(navArgument("id") { type = NavType.LongType })) { e ->
                val id = e.arguments!!.getLong("id")
                ChampionshipScreen(
                    id = id,
                    onBack = { nav.popBackStack() },
                    onAddRace = { nav.navigate(Routes.wizard(id)) },
                    onOpenRace = { nav.navigate(Routes.race(it)) },
                    onOpenSeason = { nav.navigate(Routes.season(id)) },
                )
            }
            composable(Routes.SEASON, listOf(navArgument("id") { type = NavType.LongType })) { e ->
                SeasonScreen(e.arguments!!.getLong("id"), onBack = { nav.popBackStack() })
            }
            composable(Routes.RACE, listOf(navArgument("id") { type = NavType.LongType })) { e ->
                val id = e.arguments!!.getLong("id")
                RaceScreen(
                    id = id,
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate(Routes.wizard(null, id)) },
                    onOpenSession = { nav.navigate(Routes.session(it)) },
                )
            }
            composable(Routes.SESSION, listOf(navArgument("id") { type = NavType.LongType })) { e ->
                SessionScreen(e.arguments!!.getLong("id"), onBack = { nav.popBackStack() })
            }
            composable(
                Routes.WIZARD,
                listOf(
                    navArgument("championshipId") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("raceId") { type = NavType.LongType; defaultValue = -1L },
                ),
            ) { e ->
                val cid = e.arguments!!.getLong("championshipId").takeIf { it >= 0 }
                val rid = e.arguments!!.getLong("raceId").takeIf { it >= 0 }
                WizardScreen(
                    championshipId = cid,
                    raceId = rid,
                    onClose = { nav.popBackStack() },
                    onSaved = { id -> finishWizard(nav, id, rid != null) },
                )
            }
        }
    }
}

private fun finishWizard(nav: NavHostController, raceId: Long, wasEdit: Boolean) {
    if (wasEdit) {
        nav.popBackStack()
    } else {
        nav.navigate(Routes.race(raceId)) { popUpTo(Routes.WIZARD) { inclusive = true } }
    }
}
