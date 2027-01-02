package com.yungsamd17.singlenote

import android.content.Context
import android.util.Log
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yungsamd17.singlenote.data.NotePreferences
import com.yungsamd17.singlenote.util.firstLaunchSplash
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement

/**
 * End-to-end archive flow on the real UI: write a note, archive it, restore it
 * from the archive, then archive again, delete it and undo the delete.
 *
 * The note text is unique per run, so a leftover note from an earlier run on
 * the same device never matches (fresh installs start empty anyway).
 */
@RunWith(AndroidJUnit4::class)
class ArchiveFlowTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    /**
     * Seeds the settings the flow should not depend on before the activity
     * launches: skip the first-launch intro and the launch update check (which
     * could otherwise put an update dialog over the editor). Chained outside
     * the compose rule because that rule launches MainActivity as it is applied.
     */
    private val seedPreferences = TestRule { base, _ ->
        object : Statement() {
            override fun evaluate() {
                runBlocking {
                    NotePreferences.get(context).apply {
                        setOnboardingCompleted(true)
                        setUpdateChecksEnabled(false)
                    }
                }
                // The launch splash holds until the first composition decides
                // how it exits; under Espresso's looper idling that hold can
                // starve the frame that would decide it. This test drives the
                // editor, not the splash, so decide now.
                firstLaunchSplash.decide(false)
                base.evaluate()
            }
        }
    }

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(seedPreferences).around(composeRule)

    private val editorHint = context.getString(R.string.hint_write_one_thing)
    private val archiveLabel = context.getString(R.string.cd_archive)
    private val openArchiveLabel = context.getString(R.string.cd_open_archive)
    private val doneLabel = context.getString(R.string.action_done)
    private val undoLabel = context.getString(R.string.action_undo)
    private val restoreLabel = context.getString(R.string.action_restore)
    private val deleteLabel = context.getString(R.string.action_delete)
    private val archiveTitle = context.getString(R.string.archive_title)

    @Test(timeout = 240_000)
    fun writeArchiveRestoreDeleteAndUndo() {
        val noteText = "Archive flow ${System.currentTimeMillis()}"

        step("launched")
        waitUntilExists { composeRule.onAllNodesWithContentDescription(editorHint) }
        step("editor visible")
        composeRule.onNodeWithContentDescription(editorHint).performTextReplacement(noteText)
        composeRule.waitForIdle()
        step("text written")

        // Typing may have opened the keyboard, which swaps the action bar for
        // Done; leaving editing brings the archive button back.
        if (composeRule.onAllNodesWithText(doneLabel).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText(doneLabel).performClick()
        }
        waitUntilExists { composeRule.onAllNodesWithContentDescription(archiveLabel) }
        step("archive button visible")

        // Archive, open the archive and wait for the card to arrive from Room.
        composeRule.onNodeWithContentDescription(archiveLabel).performClick()
        step("archived")
        openArchive()
        waitUntilExists { composeRule.onAllNodesWithText(noteText, substring = true) }
        step("archive card visible")

        // Restore through the read-only preview sheet.
        composeRule.onNodeWithText(noteText, substring = true).performClick()
        composeRule.waitForIdle()
        step("preview open")
        composeRule.onNodeWithText(restoreLabel).performClick()
        waitUntilGone { composeRule.onAllNodesWithText(archiveTitle) }
        composeRule.waitForIdle()
        waitUntilExists { composeRule.onAllNodesWithText(noteText, substring = true) }
        composeRule.onNodeWithContentDescription(editorHint).assertTextContains(noteText)
        step("restored")

        // Archive it again, delete it from the archive and undo the delete.
        composeRule.onNodeWithContentDescription(archiveLabel).performClick()
        openArchive()
        waitUntilExists { composeRule.onAllNodesWithText(noteText, substring = true) }
        composeRule.onNodeWithText(noteText, substring = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(deleteLabel).performClick()
        waitUntilExists { composeRule.onAllNodesWithText(undoLabel) }
        step("delete snackbar visible")
        composeRule.onNodeWithText(undoLabel).performClick()
        composeRule.onNodeWithText(noteText, substring = true).assertIsDisplayed()
        step("undo done")
    }

    @Test(timeout = 240_000)
    fun swipeDeleteAndUndoFromArchiveRow() {
        val noteText = "Archive swipe ${System.currentTimeMillis()}"

        step("swipe test launched")
        waitUntilExists { composeRule.onAllNodesWithContentDescription(editorHint) }
        composeRule.onNodeWithContentDescription(editorHint).performTextReplacement(noteText)
        composeRule.waitForIdle()
        step("swipe note written")
        if (composeRule.onAllNodesWithText(doneLabel).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText(doneLabel).performClick()
        }
        waitUntilExists { composeRule.onAllNodesWithContentDescription(archiveLabel) }
        composeRule.onNodeWithContentDescription(archiveLabel).performClick()
        step("swipe note archived")
        openArchive()
        waitUntilExists { composeRule.onAllNodesWithText(noteText, substring = true) }
        step("swipe card visible")

        composeRule.onNodeWithText(noteText, substring = true).performTouchInput { swipeLeft() }
        waitUntilExists { composeRule.onAllNodesWithText(undoLabel) }
        step("swipe delete snackbar visible")
        composeRule.onNodeWithText(undoLabel).performClick()
        composeRule.onNodeWithText(noteText, substring = true).assertIsDisplayed()
        step("swipe undo done")
    }

    private fun step(name: String) {
        Log.i("ArchiveFlowTest", name)
    }

    private fun openArchive() {
        composeRule.onNodeWithContentDescription(openArchiveLabel).performClick()
        waitUntilExists { composeRule.onAllNodesWithText(archiveTitle) }
        composeRule.waitForIdle()
    }

    private fun waitUntilExists(
        timeoutMillis: Long = 5_000,
        nodes: () -> SemanticsNodeInteractionCollection,
    ) {
        composeRule.waitUntil(timeoutMillis) { nodes().fetchSemanticsNodes().isNotEmpty() }
    }

    private fun waitUntilGone(
        timeoutMillis: Long = 5_000,
        nodes: () -> SemanticsNodeInteractionCollection,
    ) {
        composeRule.waitUntil(timeoutMillis) { nodes().fetchSemanticsNodes().isEmpty() }
    }
}
