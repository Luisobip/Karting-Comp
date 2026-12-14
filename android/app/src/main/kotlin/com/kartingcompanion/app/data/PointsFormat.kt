package com.kartingcompanion.app.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PointsFormat(
    val label: String,
    val places: List<Int>,
    val poleBonus: Int = 0,
    val fastestLapBonus: Int = 0,
) {
    fun pointsFor(position: Int): Int = places.getOrElse(position - 1) { 0 }

    fun summary(): String {
        val head = places.take(6).joinToString("-")
        val more = if (places.size > 6) "..." else ""
        val bonus = buildList {
            if (poleBonus > 0) add("pole +$poleBonus")
            if (fastestLapBonus > 0) add("FL +$fastestLapBonus")
        }.joinToString(", ")
        return listOf("$label: $head$more", bonus).filter { it.isNotEmpty() }.joinToString(" | ")
    }

    companion object {
        val presets = listOf(
            PointsFormat("F1 style", listOf(25, 18, 15, 12, 10, 8, 6, 4, 2, 1)),
            PointsFormat("Top 10 (10-1)", listOf(10, 9, 8, 7, 6, 5, 4, 3, 2, 1)),
            PointsFormat("Top 6 (10-6-4-3-2-1)", listOf(10, 6, 4, 3, 2, 1)),
            PointsFormat("Winner takes 25, top 5", listOf(25, 20, 16, 13, 11)),
        )

        private val json = Json { ignoreUnknownKeys = true }

        fun encode(f: PointsFormat?): String? = f?.let { json.encodeToString(it) }
        fun decode(s: String?): PointsFormat? =
            s?.takeIf { it.isNotBlank() }?.let { runCatching { json.decodeFromString<PointsFormat>(it) }.getOrNull() }

        /** Parses "25, 18, 15" or "25-18-15" style input. */
        fun parsePlaces(input: String): List<Int> =
            input.split(Regex("""[,\s;-]+""")).mapNotNull { it.trim().toIntOrNull() }.filter { it >= 0 }
    }
}
