package com.kartingcompanion.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class ChampionshipSummary(
    val id: Long,
    val name: String,
    val season: String,
    val pointsJson: String?,
    val raceCount: Int,
)

data class RaceListItem(
    val id: Long,
    val championshipId: Long?,
    val championshipName: String?,
    val name: String,
    val date: String,
    val venue: String,
    val format: String,
    val category: String,
    val raceGroup: String,
    val pointsJson: String?,
    val createdAt: Long,
    val sessionCount: Int,
)

data class SessionListItem(
    val id: Long,
    val raceId: Long,
    val type: String,
    val name: String,
    val date: String,
    val heat: String,
    val fileName: String,
    val searchText: String,
    val createdAt: Long,
    val raceName: String,
    val raceCategory: String,
    val raceGroup: String,
    val championshipName: String?,
)

private const val RACE_ITEM_SELECT = """
    SELECT r.id AS id, r.championshipId AS championshipId, c.name AS championshipName, r.name AS name, r.date AS date,
           r.venue AS venue, r.format AS format, r.category AS category, r.raceGroup AS raceGroup, r.pointsJson AS pointsJson, r.createdAt AS createdAt,
           (SELECT COUNT(*) FROM sessions s WHERE s.raceId = r.id) AS sessionCount
    FROM races r LEFT JOIN championships c ON c.id = r.championshipId
"""

@Dao
interface KartingDao {
    @Insert suspend fun insertChampionship(c: ChampionshipEntity): Long
    @Update suspend fun updateChampionship(c: ChampionshipEntity)
    @Delete suspend fun deleteChampionship(c: ChampionshipEntity)

    @Query("SELECT * FROM championships WHERE id = :id")
    fun championship(id: Long): Flow<ChampionshipEntity?>

    @Query("SELECT * FROM championships WHERE id = :id")
    suspend fun championshipOnce(id: Long): ChampionshipEntity?

    @Query(
        """SELECT c.id AS id, c.name AS name, c.season AS season, c.pointsJson AS pointsJson,
           (SELECT COUNT(*) FROM races r WHERE r.championshipId = c.id) AS raceCount
           FROM championships c ORDER BY c.createdAt DESC"""
    )
    fun championships(): Flow<List<ChampionshipSummary>>

    @Insert suspend fun insertRace(r: RaceEntity): Long
    @Update suspend fun updateRace(r: RaceEntity)
    @Query("DELETE FROM races WHERE id = :id") suspend fun deleteRace(id: Long)

    @Query("SELECT * FROM races WHERE id = :id") suspend fun raceOnce(id: Long): RaceEntity?
    @Query("SELECT * FROM races WHERE id = :id") fun race(id: Long): Flow<RaceEntity?>

    @Query("$RACE_ITEM_SELECT WHERE r.championshipId = :championshipId ORDER BY r.date DESC, r.createdAt DESC")
    fun racesOf(championshipId: Long): Flow<List<RaceListItem>>

    @Query("$RACE_ITEM_SELECT WHERE r.championshipId IS NULL ORDER BY r.date DESC, r.createdAt DESC")
    fun freeRaces(): Flow<List<RaceListItem>>

    @Query("$RACE_ITEM_SELECT ORDER BY r.createdAt DESC LIMIT 1")
    fun lastRace(): Flow<RaceListItem?>

    @Insert suspend fun insertSession(s: SessionEntity): Long
    @Update suspend fun updateSession(s: SessionEntity)
    @Query("DELETE FROM sessions WHERE id = :id") suspend fun deleteSession(id: Long)

    @Query("SELECT * FROM sessions WHERE raceId = :raceId ORDER BY sortOrder, id")
    fun sessionsOf(raceId: Long): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE raceId = :raceId ORDER BY sortOrder, id")
    suspend fun sessionsOnce(raceId: Long): List<SessionEntity>

    @Query("SELECT * FROM sessions WHERE id = :id") fun session(id: Long): Flow<SessionEntity?>

    @Query("SELECT s.* FROM sessions s JOIN races r ON r.id = s.raceId WHERE r.championshipId = :championshipId ORDER BY s.date, s.id")
    fun sessionsOfChampionship(championshipId: Long): Flow<List<SessionEntity>>

    @Query(
        """SELECT s.id AS id, s.raceId AS raceId, s.type AS type, s.name AS name, s.date AS date, s.heat AS heat,
           s.fileName AS fileName, s.searchText AS searchText, s.createdAt AS createdAt,
           r.name AS raceName, r.category AS raceCategory, r.raceGroup AS raceGroup, c.name AS championshipName
           FROM sessions s JOIN races r ON r.id = s.raceId LEFT JOIN championships c ON c.id = r.championshipId
           ORDER BY CASE WHEN s.date = '' THEN 1 ELSE 0 END, s.date DESC, s.createdAt DESC"""
    )
    fun allSessions(): Flow<List<SessionListItem>>

    @Insert suspend fun insertComment(c: CommentEntity): Long
    @Query("DELETE FROM comments WHERE raceId = :raceId") suspend fun deleteCommentsOfRace(raceId: Long)
    @Query("SELECT * FROM comments WHERE raceId = :raceId ORDER BY createdAt, id")
    fun commentsOf(raceId: Long): Flow<List<CommentEntity>>
    @Query("SELECT * FROM comments WHERE raceId = :raceId ORDER BY createdAt, id")
    suspend fun commentsOnce(raceId: Long): List<CommentEntity>

    @Query("SELECT COUNT(*) FROM sessions") fun sessionCount(): Flow<Int>
    @Query("SELECT COUNT(*) FROM races") fun raceCount(): Flow<Int>
    @Query("SELECT COUNT(*) FROM championships") fun championshipCount(): Flow<Int>
    @Query("SELECT parsedJson FROM sessions WHERE parsedJson IS NOT NULL") fun allParsed(): Flow<List<String>>
}
