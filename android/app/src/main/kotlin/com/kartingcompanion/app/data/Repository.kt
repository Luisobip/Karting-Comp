package com.kartingcompanion.app.data

import androidx.room.withTransaction
import com.kartingcompanion.parser.ParsedSheet
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

val AppJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

fun ParsedSheet.toJson(): String = AppJson.encodeToString(this)
fun decodeSheet(json: String?): ParsedSheet? =
    json?.let { runCatching { AppJson.decodeFromString<ParsedSheet>(it) }.getOrNull() }

data class SessionDraft(
    val key: String = UUID.randomUUID().toString(),
    val id: Long = 0,
    val type: SessionType = SessionType.RACE,
    val name: String = "",
    val date: String = "",
    val heat: String = "",
    val fileName: String = "",
    val sheet: ParsedSheet? = null,
)

data class CommentDraft(
    val key: String = UUID.randomUUID().toString(),
    val sessionKey: String? = null,
    val kind: CommentKind = CommentKind.PENALTY,
    val kart: Int? = null,
    val driver: String = "",
    val seconds: Int? = null,
    val text: String = "",
)

data class RaceDraft(
    val raceId: Long = 0,
    val championshipId: Long? = null,
    val name: String = "",
    val date: String = "",
    val venue: String = "",
    val format: String = "",
    val category: String = "",
    val group: String = "",
    val points: PointsFormat? = null,
    val sessions: List<SessionDraft> = emptyList(),
    val comments: List<CommentDraft> = emptyList(),
) {
    val essentialsComplete: Boolean get() = format.isNotBlank() && category.isNotBlank() && group.isNotBlank()
}

class KartingRepository(private val db: KartingDatabase) {
    private val dao = db.dao()

    fun championships() = dao.championships()
    fun championship(id: Long) = dao.championship(id)
    suspend fun championshipOnce(id: Long) = dao.championshipOnce(id)
    fun racesOf(cid: Long) = dao.racesOf(cid)
    fun freeRaces() = dao.freeRaces()
    fun lastRace() = dao.lastRace()
    fun race(id: Long) = dao.race(id)
    fun sessionsOf(raceId: Long) = dao.sessionsOf(raceId)
    fun session(id: Long) = dao.session(id)
    fun commentsOf(raceId: Long) = dao.commentsOf(raceId)
    fun allSessions() = dao.allSessions()
    fun sessionsOfChampionship(cid: Long) = dao.sessionsOfChampionship(cid)
    fun sessionCount() = dao.sessionCount()
    fun raceCount() = dao.raceCount()
    fun championshipCount() = dao.championshipCount()
    fun allParsed() = dao.allParsed()

    suspend fun createChampionship(name: String, season: String, points: PointsFormat?): Long =
        dao.insertChampionship(ChampionshipEntity(name = name.trim(), season = season.trim(), pointsJson = PointsFormat.encode(points)))

    suspend fun deleteChampionship(id: Long) {
        dao.championshipOnce(id)?.let { dao.deleteChampionship(it) }
    }

    suspend fun deleteRace(id: Long) = dao.deleteRace(id)

    suspend fun loadDraft(raceId: Long): RaceDraft? {
        val race = dao.raceOnce(raceId) ?: return null
        val sessions = dao.sessionsOnce(raceId)
        val drafts = sessions.map {
            SessionDraft(
                id = it.id,
                type = runCatching { SessionType.valueOf(it.type) }.getOrDefault(SessionType.RACE),
                name = it.name, date = it.date, heat = it.heat, fileName = it.fileName,
                sheet = decodeSheet(it.parsedJson),
            )
        }
        val keyById = drafts.associate { it.id to it.key }
        val comments = dao.commentsOnce(raceId).map {
            CommentDraft(
                sessionKey = it.sessionId?.let(keyById::get),
                kind = runCatching { CommentKind.valueOf(it.kind) }.getOrDefault(CommentKind.NOTE),
                kart = it.kart, driver = it.driver, seconds = it.seconds, text = it.text,
            )
        }
        return RaceDraft(
            raceId = race.id, championshipId = race.championshipId, name = race.name, date = race.date,
            venue = race.venue, format = race.format, category = race.category, group = race.raceGroup,
            points = PointsFormat.decode(race.pointsJson), sessions = drafts, comments = comments,
        )
    }

    suspend fun saveRace(d: RaceDraft): Long = db.withTransaction {
        val entity = RaceEntity(
            id = d.raceId, championshipId = d.championshipId, name = d.name.trim(), date = d.date.trim(),
            venue = d.venue.trim(), format = d.format.trim(), category = d.category.trim(), raceGroup = d.group.trim(),
            pointsJson = PointsFormat.encode(d.points),
        )
        val raceId = if (d.raceId == 0L) dao.insertRace(entity) else {
            val existing = dao.raceOnce(d.raceId)
            dao.updateRace(entity.copy(createdAt = existing?.createdAt ?: entity.createdAt))
            d.raceId
        }
        val keep = d.sessions.map { it.id }.filter { it != 0L }.toSet()
        dao.sessionsOnce(raceId).filter { it.id !in keep }.forEach { dao.deleteSession(it.id) }
        val idByKey = HashMap<String, Long>()
        d.sessions.forEachIndexed { index, s ->
            val sheet = s.sheet
            val e = SessionEntity(
                id = s.id, raceId = raceId, type = s.type.name, name = s.name.trim(), date = s.date.ifBlank { d.date },
                heat = s.heat.trim(), fileName = s.fileName, parsedJson = sheet?.toJson(),
                searchText = buildSearchText(s, d, sheet), sortOrder = index,
            )
            idByKey[s.key] = if (s.id == 0L) dao.insertSession(e) else { dao.updateSession(e); s.id }
        }
        dao.deleteCommentsOfRace(raceId)
        d.comments.filter { it.text.isNotBlank() || it.driver.isNotBlank() }.forEach { c ->
            dao.insertComment(
                CommentEntity(
                    raceId = raceId, sessionId = c.sessionKey?.let(idByKey::get), kind = c.kind.name,
                    kart = c.kart, driver = c.driver.trim(), seconds = c.seconds, text = c.text.trim(),
                )
            )
        }
        raceId
    }

    private fun buildSearchText(s: SessionDraft, d: RaceDraft, sheet: ParsedSheet?): String =
        listOfNotNull(
            s.name, s.heat, s.fileName, d.name, d.category, d.group, d.venue, d.format, s.type.label,
            sheet?.event, sheet?.sessionName, sheet?.rows?.joinToString(" ") { it.driver },
        ).joinToString(" ").lowercase()
}
