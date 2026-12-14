package com.kartingcompanion.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.kartingcompanion.app.pdf.PdfImporter
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Runs the real on-device extraction path (PdfBox-Android) under Robolectric against the two sample
 * RaceFacer PDFs. The PDFs are not committed; set KARTING_SAMPLE_DIR to run.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PdfBoxAndroidTest {
    private val dir = (System.getenv("KARTING_SAMPLE_DIR") ?: "/cursor/stores/self/uploads").let(::File)
    private val expected = Json.parseToJsonElement(javaClass.getResource("/expected-sample.json")!!.readText()).jsonObject

    private fun check(file: String, section: String) {
        val f = File(dir, file)
        assumeTrue("sample PDFs not available", f.exists())
        val importer = PdfImporter(ApplicationProvider.getApplicationContext())
        val sheet = f.inputStream().use { importer.parse(it, file) }
        val exp = expected[section]!!.jsonObject
        val rows = exp["results"]!!.jsonArray.map { it.jsonObject }
        assertEquals(rows.size, sheet.rows.size)
        rows.zip(sheet.rows).forEach { (e, r) ->
            val ctx = "$section ${e["driver"]!!.jsonPrimitive.content}"
            assertEquals(ctx, e["pos"]!!.jsonPrimitive.int, r.pos)
            assertEquals(ctx, e["kart"]!!.jsonPrimitive.int, r.kart)
            assertEquals(ctx, e["driver"]!!.jsonPrimitive.content, r.driver)
            assertEquals(ctx, e["laps"]!!.jsonPrimitive.int, r.laps)
            assertEquals(ctx, e["total_time_raw"]!!.jsonPrimitive.content, r.totalTimeRaw)
            assertEquals(ctx, e["gap_raw"]!!.jsonPrimitive.content, r.gapRaw)
            assertEquals(ctx, e["int_raw"]!!.jsonPrimitive.content, r.intRaw)
            assertEquals(ctx, e["lap_times_ms"]!!.jsonArray.map { it.jsonPrimitive.long }, r.lapTimesMs)
            assertEquals(ctx, e["penalty_flag_icon"]!!.jsonPrimitive.content == "true", r.penaltyFlag)
        }
        assertEquals(exp["penalties"]!!.jsonArray.size, sheet.penalties.size)
        assertEquals(exp["event"]!!.jsonPrimitive.content, sheet.event)
        assertEquals(exp["heat"]!!.jsonPrimitive.content, sheet.heat)
    }

    @Test fun qualyViaPdfBoxAndroid() = check("split +95 q1.pdf", "qualifying")
    @Test fun raceViaPdfBoxAndroid() = check("race 1 grupo +95.pdf", "race")
}
