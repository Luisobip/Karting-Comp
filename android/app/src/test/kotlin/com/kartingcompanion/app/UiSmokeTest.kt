package com.kartingcompanion.app

import android.app.Application
import android.net.Uri
import androidx.core.view.drawToBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.kartingcompanion.app.data.CommentDraft
import com.kartingcompanion.app.data.CommentKind
import com.kartingcompanion.app.data.RaceDraft
import com.kartingcompanion.app.data.SessionDraft
import com.kartingcompanion.app.data.SessionType
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class UiSmokeTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val shots = File(System.getenv("KARTING_SHOT_DIR") ?: "build/screenshots").also { it.mkdirs() }
    private val sampleDir = File(System.getenv("KARTING_SAMPLE_DIR") ?: "/cursor/stores/self/uploads")

    private fun shot(name: String) {
        rule.waitForIdle()
        val bmp = rule.activity.window.decorView.drawToBitmap()
        FileOutputStream(File(shots, "$name.png")).use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun await(text: String) = rule.waitUntil(15_000) { rule.onAllNodes(hasText(text, substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

    private fun back() { rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; idle() }

    private fun idle() { rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle() }

    @Test
    fun fullFlow() {
        val container = (ApplicationProvider.getApplicationContext<Application>() as KartingApp).container
        rule.onNodeWithText("Championships").assertIsDisplayed()
        shot("01-home-empty")

        rule.onAllNodesWithText("New")[0].performClick()
        rule.onNodeWithText("Name *").performTextInput("SGS Winter Cup")
        rule.onNodeWithText("Season (optional)").performTextInput("2026")
        shot("02-new-championship")
        rule.onNodeWithText("Create championship").performClick()
        idle()
        await("Add race")
        shot("03-championship")

        rule.onNodeWithText("Add race", useUnmergedTree = true).performClick()
        await("Race format *")
        shot("04-wizard-step1-empty")
        rule.onNodeWithText("Next").assertIsNotEnabled()
        rule.onNodeWithText("Race format *").performTextInput("Superpole")
        rule.onNodeWithText("Category *").performTextInput("+95")
        rule.onNodeWithText("Group *").performTextInput("Heat D")
        shot("05-wizard-step1-filled")
        rule.onNodeWithText("Next").performClick()
        idle()
        shot("06-wizard-step2-sessions")
        rule.onNodeWithText("Session without PDF").performClick()
        idle()
        shot("07-wizard-step2-added")
        rule.onNodeWithText("Next").performClick()
        idle()
        rule.onNodeWithText("Comment").performTextInput("Contact in turn 3")
        rule.onNodeWithText("Add penalty").performScrollTo().performClick()
        idle()
        shot("08-wizard-step3-comments")
        rule.onNodeWithText("Next").performClick()
        idle()
        shot("09-wizard-review")
        rule.onNodeWithText("Save race").performClick()
        idle()
        await("Penalties, warnings and notes")
        shot("10-race-detail")

        assumeTrue("sample PDFs not available", File(sampleDir, "race 1 grupo +95.pdf").exists())
        runBlocking {
            val repo = container.repository
            val sessions = listOf("split +95 q1.pdf", "race 1 grupo +95.pdf").map { f ->
                val sheet = container.pdfImporter.parse(Uri.fromFile(File(sampleDir, f)))
                SessionDraft(
                    type = if (f.contains("q1")) SessionType.QUALIFYING else SessionType.RACE,
                    name = sheet.sessionName, date = sheet.date.orEmpty(), heat = sheet.heat.orEmpty(), fileName = f, sheet = sheet,
                )
            }
            repo.saveRace(
                RaceDraft(
                    championshipId = 1, name = "SGS 13 DICIEMBRE 2026", date = "2026-12-13", format = "Superpole", category = "+95", group = "Heat D",
                    sessions = sessions,
                    comments = listOf(CommentDraft(kind = CommentKind.WARNING, kart = 14, text = "Final warning for track limits")),
                )
            )
        }
        back(); await("Add race")
        back(); await("Last race")
        shot("11-home-with-data")
        rule.onNodeWithText("SGS Winter Cup").performClick()
        await("SGS 13 DICIEMBRE 2026")
        shot("12-championship-with-races")
        rule.onNodeWithText("Standings, drivers and karts").performClick()
        await("Standings")
        shot("13-season-standings")
        back(); await("Add race")
        rule.onNodeWithText("SGS 13 DICIEMBRE 2026").performClick()
        await("Penalties, warnings and notes")
        shot("14-race-detail-with-sessions")
        rule.onNodeWithText("Race 1 - Heat D").performClick()
        await("Results")
        shot("15-session-results")
        rule.onNodeWithText("David Rodriguez Prieto").performClick()
        idle()
        shot("16-session-results-expanded")
        back(); await("Penalties, warnings and notes")
        rule.onNodeWithContentDescription("Edit race").performClick()
        await("Race format *")
        rule.onNodeWithText("Next").performClick()
        await("Import PDF")
        shot("17-wizard-edit-sessions-with-pdfs")
        back(); back(); back(); back()
        await("Last race")
        rule.onNodeWithText("All sessions").performClick()
        await("Search sessions, drivers, races")
        shot("18-all-sessions")
        rule.onNodeWithText("Search sessions, drivers, races").performTextInput("aitor")
        idle()
        shot("19-all-sessions-search")
        rule.onNodeWithText("Account").performClick()
        idle()
        shot("20-account")
    }
}

