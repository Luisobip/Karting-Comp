package com.kartingcompanion.app.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kartingcompanion.app.data.ChampionshipEntity
import com.kartingcompanion.app.data.ChampionshipSummary
import com.kartingcompanion.app.data.CommentDraft
import com.kartingcompanion.app.data.CommentEntity
import com.kartingcompanion.app.data.KartingRepository
import com.kartingcompanion.app.data.PointsFormat
import com.kartingcompanion.app.data.RaceDraft
import com.kartingcompanion.app.data.RaceEntity
import com.kartingcompanion.app.data.RaceListItem
import com.kartingcompanion.app.data.SessionDraft
import com.kartingcompanion.app.data.SessionEntity
import com.kartingcompanion.app.data.SessionListItem
import com.kartingcompanion.app.data.SessionType
import com.kartingcompanion.app.pdf.PdfImporter
import com.kartingcompanion.parser.ParseException
import com.kartingcompanion.parser.RaceFacerParser
import com.kartingcompanion.parser.SessionKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private fun <T> kotlinx.coroutines.flow.Flow<T>.state(scope: kotlinx.coroutines.CoroutineScope, initial: T): StateFlow<T> =
    stateIn(scope, SharingStarted.WhileSubscribed(5_000), initial)

class HomeVm(repo: KartingRepository) : ViewModel() {
    val championships: StateFlow<List<ChampionshipSummary>> = repo.championships().state(viewModelScope, emptyList())
    val freeRaces: StateFlow<List<RaceListItem>> = repo.freeRaces().state(viewModelScope, emptyList())
    val lastRace: StateFlow<RaceListItem?> = repo.lastRace().state(viewModelScope, null)
}

class SessionsVm(repo: KartingRepository) : ViewModel() {
    val query = MutableStateFlow("")
    val sessions: StateFlow<List<SessionListItem>> =
        combine(repo.allSessions(), query) { all, q ->
            val terms = q.lowercase().split(' ').filter { it.isNotBlank() }
            if (terms.isEmpty()) all else all.filter { s ->
                val hay = s.searchText + " " + s.raceName.lowercase() + " " + (s.championshipName ?: "free race").lowercase()
                terms.all { it in hay }
            }
        }.state(viewModelScope, emptyList())
}

data class AccountStats(val championships: Int = 0, val races: Int = 0, val sessions: Int = 0, val drivers: Int = 0, val bestLapMs: Long? = null)

class AccountVm(repo: KartingRepository) : ViewModel() {
    val stats: StateFlow<AccountStats> = combine(
        repo.championshipCount(), repo.raceCount(), repo.sessionCount(), repo.allParsed(),
    ) { c, r, s, parsed ->
        val sheets = parsed.mapNotNull { com.kartingcompanion.app.data.decodeSheet(it) }
        AccountStats(
            c, r, s,
            drivers = sheets.flatMap { sh -> sh.rows.map { it.driver.lowercase() } }.toSet().size,
            bestLapMs = sheets.flatMap { sh -> sh.rows.mapNotNull { it.bestLapMs } }.minOrNull(),
        )
    }.state(viewModelScope, AccountStats())
}

class NewChampionshipVm(private val repo: KartingRepository) : ViewModel() {
    fun save(name: String, season: String, points: PointsFormat?, onSaved: (Long) -> Unit) {
        viewModelScope.launch { onSaved(repo.createChampionship(name, season, points)) }
    }
}

class ChampionshipVm(private val repo: KartingRepository, private val id: Long) : ViewModel() {
    val championship: StateFlow<ChampionshipEntity?> = repo.championship(id).state(viewModelScope, null)
    val races: StateFlow<List<RaceListItem>> = repo.racesOf(id).state(viewModelScope, emptyList())
    fun delete(onDone: () -> Unit) {
        viewModelScope.launch { repo.deleteChampionship(id); onDone() }
    }
}

data class SeasonState(
    val championship: ChampionshipEntity? = null,
    val races: Map<Long, RaceListItem> = emptyMap(),
    val sessions: List<SessionEntity> = emptyList(),
)

class SeasonVm(repo: KartingRepository, id: Long) : ViewModel() {
    val state: StateFlow<SeasonState> = combine(
        repo.championship(id), repo.racesOf(id), repo.sessionsOfChampionship(id),
    ) { c, r, s -> SeasonState(c, r.associateBy { it.id }, s) }.state(viewModelScope, SeasonState())
}

data class RaceState(
    val race: RaceEntity? = null,
    val championshipName: String? = null,
    val sessions: List<SessionEntity> = emptyList(),
    val comments: List<CommentEntity> = emptyList(),
    val loaded: Boolean = false,
)

class RaceVm(private val repo: KartingRepository, private val id: Long) : ViewModel() {
    val state: StateFlow<RaceState> = combine(repo.race(id), repo.sessionsOf(id), repo.commentsOf(id), repo.championships()) { race, s, c, champs ->
        RaceState(race, champs.firstOrNull { it.id == race?.championshipId }?.name, s, c, loaded = true)
    }.state(viewModelScope, RaceState())

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch { repo.deleteRace(id); onDone() }
    }
}

data class SessionState(
    val session: SessionEntity? = null,
    val race: RaceEntity? = null,
    val comments: List<CommentEntity> = emptyList(),
    val loaded: Boolean = false,
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SessionVm(repo: KartingRepository, id: Long) : ViewModel() {
    val state: StateFlow<SessionState> = repo.session(id).flatMapLatest { s ->
        if (s == null) kotlinx.coroutines.flow.flowOf(SessionState(loaded = true))
        else combine(repo.race(s.raceId), repo.commentsOf(s.raceId)) { r, c ->
            SessionState(s, r, c.filter { it.sessionId == s.id || it.sessionId == null }, loaded = true)
        }
    }.state(viewModelScope, SessionState())
}

data class WizardUi(
    val draft: RaceDraft = RaceDraft(),
    val loading: Boolean = true,
    val step: Int = 0,
    val parsing: Boolean = false,
    val error: String? = null,
    val saving: Boolean = false,
    val dirty: Boolean = false,
    val championshipName: String? = null,
    val championshipPoints: PointsFormat? = null,
)

class WizardVm(
    private val repo: KartingRepository,
    private val importer: PdfImporter,
    private val championshipId: Long?,
    private val raceId: Long?,
) : ViewModel() {
    private val _ui = MutableStateFlow(WizardUi())
    val ui: StateFlow<WizardUi> = _ui

    init {
        viewModelScope.launch {
            val champ = championshipId?.let { repo.championshipOnce(it) }
            val base = if (raceId != null) repo.loadDraft(raceId) else null
            val draft = base ?: RaceDraft(championshipId = championshipId)
            _ui.update {
                it.copy(
                    draft = draft, loading = false, championshipName = champ?.name,
                    championshipPoints = PointsFormat.decode(champ?.pointsJson),
                )
            }
        }
    }

    val isEdit: Boolean get() = raceId != null

    private fun edit(block: (RaceDraft) -> RaceDraft) = _ui.update { it.copy(draft = block(it.draft), dirty = true) }

    fun setName(v: String) = edit { it.copy(name = v) }
    fun setDate(v: String) = edit { it.copy(date = v) }
    fun setVenue(v: String) = edit { it.copy(venue = v) }
    fun setFormat(v: String) = edit { it.copy(format = v) }
    fun setCategory(v: String) = edit { it.copy(category = v) }
    fun setGroup(v: String) = edit { it.copy(group = v) }
    fun setPoints(v: PointsFormat?) = edit { it.copy(points = v) }

    fun goTo(step: Int) = _ui.update { it.copy(step = step, error = null) }
    fun dismissError() = _ui.update { it.copy(error = null) }

    fun addSession(type: SessionType = SessionType.RACE) =
        edit { it.copy(sessions = it.sessions + SessionDraft(type = type)) }

    fun updateSession(key: String, block: (SessionDraft) -> SessionDraft) =
        edit { d -> d.copy(sessions = d.sessions.map { if (it.key == key) block(it) else it }) }

    fun removeSession(key: String) = edit { d ->
        d.copy(sessions = d.sessions.filterNot { it.key == key }, comments = d.comments.map { if (it.sessionKey == key) it.copy(sessionKey = null) else it })
    }

    fun importPdfs(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _ui.update { it.copy(parsing = true, error = null) }
        viewModelScope.launch {
            val errors = ArrayList<String>()
            for (uri in uris) {
                try {
                    val sheet = importer.parse(uri)
                    val type = when (RaceFacerParser.sessionKind(sheet.sessionName)) {
                        SessionKind.QUALIFYING -> SessionType.QUALIFYING
                        SessionKind.FREE -> SessionType.FREE
                        else -> SessionType.RACE
                    }
                    val session = SessionDraft(
                        type = type, name = sheet.sessionName, date = sheet.date.orEmpty(), heat = sheet.heat.orEmpty(),
                        fileName = sheet.sourceFile, sheet = sheet,
                    )
                    _ui.update { st ->
                        val d = st.draft
                        st.copy(
                            dirty = true,
                            draft = d.copy(
                                sessions = d.sessions + session,
                                name = d.name.ifBlank { sheet.event },
                                date = d.date.ifBlank { sheet.date.orEmpty() },
                            ),
                        )
                    }
                } catch (e: ParseException) {
                    errors += e.message ?: "Could not parse this PDF."
                } catch (e: Throwable) {
                    errors += "Unexpected error reading the PDF: ${e.message ?: e.javaClass.simpleName}"
                }
            }
            _ui.update { it.copy(parsing = false, error = errors.takeIf { e -> e.isNotEmpty() }?.joinToString("\n")) }
        }
    }

    fun addComment(c: CommentDraft) = edit { it.copy(comments = it.comments + c) }
    fun removeComment(key: String) = edit { it.copy(comments = it.comments.filterNot { c -> c.key == key }) }

    fun save(onSaved: (Long) -> Unit) {
        val d = _ui.value.draft
        if (!d.essentialsComplete) return
        _ui.update { it.copy(saving = true) }
        viewModelScope.launch {
            val id = repo.saveRace(d)
            _ui.update { it.copy(saving = false, dirty = false) }
            onSaved(id)
        }
    }
}
