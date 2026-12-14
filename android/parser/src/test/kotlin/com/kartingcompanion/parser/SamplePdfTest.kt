package com.kartingcompanion.parser

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Validates the parser against the two RaceFacer sample PDFs (Q1 + Race 1, Heat D) using the
 * independently extracted PyMuPDF ground truth. The PDFs contain real driver names and are not
 * committed: point KARTING_SAMPLE_DIR at a folder containing them to run these tests.
 */
class SamplePdfTest {
    private val sampleDir: File? =
        (System.getenv("KARTING_SAMPLE_DIR") ?: "/cursor/stores/self/uploads").let(::File).takeIf { it.isDirectory }

    private val expected: JsonObject = Json.parseToJsonElement(
        javaClass.getResource("/expected-sample.json")!!.readText()
    ).jsonObject

    private fun parse(name: String): ParsedSheet {
        assumeTrue("sample PDFs not available", sampleDir != null && File(sampleDir, name).exists())
        return RaceFacerParser.parse(PdfBoxExtractor.extract(File(sampleDir, name)), name)
    }

    private fun JsonObject.str(k: String) = this[k]!!.jsonPrimitive.content
    private fun JsonObject.intOrNull(k: String): Int? = (this[k] as? JsonPrimitive)?.takeIf { it.content != "null" }?.int
    private fun JsonObject.longOrNull(k: String): Long? = (this[k] as? JsonPrimitive)?.takeIf { it.content != "null" }?.long

    private fun check(sheet: ParsedSheet, section: String) {
        val exp = expected[section]!!.jsonObject
        assertEquals(exp.str("event"), sheet.event)
        assertEquals(exp.str("session_name"), sheet.sessionName)
        assertEquals(exp.str("heat"), sheet.heat)
        assertEquals(exp.str("date"), sheet.date)
        assertEquals(exp.str("header_time"), sheet.headerTime)
        assertEquals(exp.str("duration"), sheet.durationRaw)
        assertEquals(exp["sidebar_laps"]!!.jsonPrimitive.int, sheet.declaredLaps)
        assertEquals(null, sheet.category)

        val rows = exp["results"]!!.jsonArray.map { it.jsonObject }
        assertEquals(rows.size, sheet.rows.size)
        for ((i, e) in rows.withIndex()) {
            val r = sheet.rows[i]
            val ctx = "$section row ${i + 1} (${e.str("driver")})"
            assertEquals(ctx, e.intOrNull("pos"), r.pos)
            assertEquals(ctx, e.intOrNull("grid_delta"), r.gridDelta)
            assertEquals(ctx, e.intOrNull("grid_start"), r.gridStart)
            assertEquals(ctx, e.intOrNull("kart"), r.kart)
            assertEquals(ctx, e.str("driver"), r.driver)
            assertEquals(ctx, e.intOrNull("laps"), r.laps)
            assertEquals(ctx, e.intOrNull("pits"), r.pits)
            assertEquals(ctx, e.str("total_time_raw"), r.totalTimeRaw)
            assertEquals(ctx, e.longOrNull("total_time_raw_ms"), r.totalTimeMs)
            assertEquals(ctx, e.str("gap_raw"), r.gapRaw)
            assertEquals(ctx, e.str("int_raw"), r.intRaw)
            assertEquals(ctx, e.longOrNull("best_lap_ms"), r.bestLapMs)
            assertEquals(ctx, e.str("status"), r.status)
            assertEquals(ctx, e["penalty_flag_icon"]!!.jsonPrimitive.content == "true", r.penaltyFlag)
            val laps = e["lap_times_ms"]!!.jsonArray.map { it.jsonPrimitive.long }
            assertEquals("$ctx lap times", laps, r.lapTimesMs)
            assertEquals("$ctx lap complete", e["lap_times_complete"]!!.jsonPrimitive.content == "true", r.lapTimesComplete)
        }

        val pens = (exp["penalties"] as JsonArray).map { it.jsonObject }
        assertEquals(pens.size, sheet.penalties.size)
        for ((e, p) in pens.zip(sheet.penalties)) {
            assertEquals(e.intOrNull("kart"), p.kart)
            assertEquals(e.str("driver_raw"), p.driver)
            assertEquals(e.str("reason_raw"), p.reason)
            assertEquals(e.intOrNull("seconds"), p.seconds)
        }
    }

    @Test
    fun qualyHeat() {
        val sheet = parse("split +95 q1.pdf")
        assertEquals(SessionKind.QUALIFYING.name, sheet.sessionKind)
        check(sheet, "qualifying")
        assertTrue(sheet.warnings.any { "Luis Romero Perez" in it })
    }

    @Test
    fun raceHeat() {
        val sheet = parse("race 1 grupo +95.pdf")
        assertEquals(SessionKind.RACE.name, sheet.sessionKind)
        check(sheet, "race")
        assertEquals(10, sheet.rows.first { it.kart == 14 }.penaltySeconds)
        assertEquals(5, sheet.rows.first { it.kart == 13 }.penaltySeconds)
        assertTrue(sheet.warnings.isEmpty())
    }

    @Test
    fun filenameCategory() {
        assertEquals("+95", RaceFacerParser.guessCategory("race 1 grupo +95.pdf"))
        assertEquals(null, RaceFacerParser.guessCategory("results.pdf"))
    }

    @Test
    fun timeGrammar() {
        assertEquals(54562L, Times.parseLap("54.562"))
        assertEquals(60943L, Times.parseLap("1:00.943"))
        assertEquals(574302L, Times.parseLap("9:34.302"))
        assertEquals(625304L, Times.parseTotal("00:10:25.304"))
        assertEquals(null, Times.parseLap("-"))
        assertEquals(null, Times.parseLap("1 laps"))
        assertEquals(901, Times.parseDurationSeconds("00:15:01"))
    }
}
