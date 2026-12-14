package com.kartingcompanion.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "championships")
data class ChampionshipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val season: String = "",
    /** JSON-encoded [PointsFormat]; null when the championship has no points system yet. */
    val pointsJson: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

/** A race day / event. Belongs to a championship, or is a free race when [championshipId] is null. */
@Entity(
    tableName = "races",
    foreignKeys = [ForeignKey(ChampionshipEntity::class, ["id"], ["championshipId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("championshipId")],
)
data class RaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val championshipId: Long? = null,
    val name: String = "",
    /** ISO date (yyyy-MM-dd) or blank. */
    val date: String = "",
    val venue: String = "",
    val format: String,
    val category: String,
    val raceGroup: String,
    /** Optional per-race points system override (JSON [PointsFormat]). */
    val pointsJson: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "sessions",
    foreignKeys = [ForeignKey(RaceEntity::class, ["id"], ["raceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("raceId")],
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val raceId: Long,
    val type: String,
    val name: String = "",
    val date: String = "",
    val heat: String = "",
    val fileName: String = "",
    /** JSON-encoded [com.kartingcompanion.parser.ParsedSheet], null for sessions added without a PDF. */
    val parsedJson: String? = null,
    /** Lower-cased driver names, event and session names for the global search. */
    val searchText: String = "",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "comments",
    foreignKeys = [
        ForeignKey(RaceEntity::class, ["id"], ["raceId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("raceId"), Index("sessionId")],
)
data class CommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val raceId: Long,
    /** Null when the comment applies to the whole race. */
    val sessionId: Long? = null,
    val kind: String,
    val kart: Int? = null,
    val driver: String = "",
    val seconds: Int? = null,
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
)

enum class SessionType(val label: String) { QUALIFYING("Qualifying"), RACE("Race"), FREE("Free practice") }
enum class CommentKind(val label: String) { PENALTY("Penalty"), WARNING("Warning"), NOTE("Note") }
