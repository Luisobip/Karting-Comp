package com.kartingcompanion.app.ui

import com.kartingcompanion.app.data.PointsFormat
import com.kartingcompanion.app.data.RaceListItem
import com.kartingcompanion.app.data.SessionEntity
import com.kartingcompanion.app.data.SessionType
import com.kartingcompanion.app.data.decodeSheet
import java.text.Normalizer

data class StandingRow(val driver: String, val points: Int, val races: Int, val wins: Int, val bestPos: Int?)
data class DriverRow(val driver: String, val sessions: Int, val bestLapMs: Long?, val karts: List<Int>)
data class KartRow(val kart: Int, val sessions: Int, val drivers: List<String>, val bestLapMs: Long?)

private class StandAcc(var name: String, var points: Int = 0, var races: Int = 0, var wins: Int = 0, var best: Int? = null)
private class DriverAcc(val name: String, var n: Int = 0, var best: Long? = null, val karts: MutableSet<Int> = sortedSetOf())
private class KartAcc(val kart: Int, var n: Int = 0, var best: Long? = null, val drivers: MutableSet<String> = linkedSetOf())

object SeasonStats {
    private fun key(name: String) =
        Normalizer.normalize(name, Normalizer.Form.NFKD).replace(Regex("\\p{M}+"), "").lowercase().trim()

    private fun filtered(sessions: List<SessionEntity>, races: Map<Long, RaceListItem>, category: String?) =
        sessions.filter { category == null || races[it.raceId]?.category == category }

    fun standings(
        sessions: List<SessionEntity>,
        races: Map<Long, RaceListItem>,
        championshipPoints: PointsFormat?,
        category: String?,
    ): List<StandingRow> {
        val acc = LinkedHashMap<String, StandAcc>()
        for (s in filtered(sessions, races, category)) {
            if (s.type != SessionType.RACE.name) continue
            val sheet = decodeSheet(s.parsedJson) ?: continue
            val race = races[s.raceId]
            val format = PointsFormat.decode(race?.pointsJson) ?: championshipPoints
            for (r in sheet.rows) {
                if (r.status == "dns") continue
                val a = acc.getOrPut(key(r.driver)) { StandAcc(r.driver) }
                a.races++
                if (r.pos == 1) a.wins++
                a.best = minOf(a.best ?: r.pos, r.pos)
                if (format != null) a.points += format.pointsFor(r.pos)
            }
            if (format != null && format.fastestLapBonus > 0) {
                sheet.rows.filter { it.bestLapMs != null }.minByOrNull { it.bestLapMs!! }
                    ?.let { acc[key(it.driver)]?.let { a -> a.points += format.fastestLapBonus } }
            }
        }
        for (s in filtered(sessions, races, category)) {
            if (s.type != SessionType.QUALIFYING.name) continue
            val sheet = decodeSheet(s.parsedJson) ?: continue
            val format = PointsFormat.decode(races[s.raceId]?.pointsJson) ?: championshipPoints
            if (format != null && format.poleBonus > 0) {
                sheet.rows.firstOrNull { it.pos == 1 }?.let { r ->
                    acc.getOrPut(key(r.driver)) { StandAcc(r.driver) }.points += format.poleBonus
                }
            }
        }
        return acc.values.map { StandingRow(it.name, it.points, it.races, it.wins, it.best) }
            .sortedWith(compareByDescending<StandingRow> { it.points }.thenByDescending { it.wins }.thenBy { it.bestPos ?: Int.MAX_VALUE })
    }

    fun drivers(sessions: List<SessionEntity>, races: Map<Long, RaceListItem>, category: String?): List<DriverRow> {
        val acc = LinkedHashMap<String, DriverAcc>()
        for (s in filtered(sessions, races, category)) {
            val sheet = decodeSheet(s.parsedJson) ?: continue
            for (r in sheet.rows) {
                val a = acc.getOrPut(key(r.driver)) { DriverAcc(r.driver) }
                a.n++
                a.karts += r.kart
                r.bestLapMs?.let { a.best = minOf(a.best ?: it, it) }
            }
        }
        return acc.values.map { DriverRow(it.name, it.n, it.best, it.karts.toList()) }.sortedBy { it.driver.lowercase() }
    }

    fun karts(sessions: List<SessionEntity>, races: Map<Long, RaceListItem>, category: String?): List<KartRow> {
        val acc = sortedMapOf<Int, KartAcc>()
        for (s in filtered(sessions, races, category)) {
            val sheet = decodeSheet(s.parsedJson) ?: continue
            for (r in sheet.rows) {
                val a = acc.getOrPut(r.kart) { KartAcc(r.kart) }
                a.n++
                a.drivers += r.driver
                r.bestLapMs?.let { a.best = minOf(a.best ?: it, it) }
            }
        }
        return acc.values.map { KartRow(it.kart, it.n, it.drivers.toList(), it.best) }
    }
}
