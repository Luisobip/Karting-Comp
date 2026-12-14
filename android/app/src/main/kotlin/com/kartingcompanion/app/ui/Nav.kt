package com.kartingcompanion.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.kartingcompanion.app.AppContainer
import com.kartingcompanion.app.KartingApp

@Composable
fun appContainer(): AppContainer = (LocalContext.current.applicationContext as KartingApp).container

object Routes {
    const val HOME = "home"
    const val SESSIONS = "sessions"
    const val ACCOUNT = "account"
    const val NEW_CHAMPIONSHIP = "championship/new"
    const val CHAMPIONSHIP = "championship/{id}"
    const val SEASON = "season/{id}"
    const val RACE = "race/{id}"
    const val SESSION = "session/{id}"
    const val WIZARD = "wizard?championshipId={championshipId}&raceId={raceId}"

    fun championship(id: Long) = "championship/$id"
    fun season(id: Long) = "season/$id"
    fun race(id: Long) = "race/$id"
    fun session(id: Long) = "session/$id"
    fun wizard(championshipId: Long?, raceId: Long? = null) =
        "wizard?championshipId=${championshipId ?: -1}&raceId=${raceId ?: -1}"
}
