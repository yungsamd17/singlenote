package com.yungsamd17.singlenote

import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yungsamd17.singlenote.data.NotePreferences
import com.yungsamd17.singlenote.ui.LARGE_SCREEN_MIN_WIDTH_DP
import com.yungsamd17.singlenote.ui.isExpandedScreenWidth
import com.yungsamd17.singlenote.ui.isLargeScreenWidth
import com.yungsamd17.singlenote.util.firstLaunchSplash
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement

/**
 * Layout checks that follow the current window: phones keep the compact
 * editor/archive/settings flow, and a 600 dp+ window shows the large-screen
 * panes. The same class runs on the CI phone emulator and on a tablet AVD.
 */
@RunWith(AndroidJUnit4::class)
class LargeScreenLayoutTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val seedPreferences = TestRule { base, _ ->
        object : Statement() {
            override fun evaluate() {
                runBlocking {
                    NotePreferences.get(context).apply {
                        setOnboardingCompleted(true)
                        setUpdateChecksEnabled(false)
                    }
                }
                firstLaunchSplash.decide(false)
                base.evaluate()
            }
        }
    }

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(seedPreferences).around(composeRule)

    private val editorHint = context.getString(R.string.hint_write_one_thing)
    private val archiveLabel = context.getString(R.string.cd_open_archive)
    private val settingsLabel = context.getString(R.string.menu_settings)
    private val moreLabel = context.getString(R.string.more_options)
    private val archiveTitle = context.getString(R.string.archive_title)
    private val settingsTitle = context.getString(R.string.settings_title)
    private val doneLabel = context.getString(R.string.action_done)

    private fun waitForEditor() {
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithContentDescription(editorHint).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun finishEditingIfNeeded() {
        if (composeRule.onAllNodesWithText(doneLabel).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText(doneLabel).performClick()
            composeRule.waitForIdle()
        }
    }

    private fun windowWidthDp(): Int =
        composeRule.activity.resources.configuration.screenWidthDp

    @Test(timeout = 180_000)
    fun editorArchiveAndSettingsMatchTheWindowWidth() {
        waitForEditor()
        composeRule.onNodeWithTag("editor_content").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(editorHint).assertIsDisplayed()

        val noteText = "Large screen ${System.currentTimeMillis()}"
        composeRule.onNodeWithContentDescription(editorHint).performTextReplacement(noteText)
        composeRule.waitForIdle()
        finishEditingIfNeeded()

        val width = windowWidthDp()
        if (isLargeScreenWidth(width)) {
            composeRule.onNodeWithTag("editor_content").assertIsDisplayed()
        }

        composeRule.onNodeWithContentDescription(archiveLabel).performClick()
        composeRule.onNodeWithText(archiveTitle).assertIsDisplayed()
        if (isLargeScreenWidth(width)) {
            composeRule.onNodeWithTag("archive_list_pane").assertIsDisplayed()
            composeRule.onNodeWithTag("archive_detail_pane").assertIsDisplayed()
        } else {
            assertTrue(composeRule.onAllNodesWithTag("archive_detail_pane").fetchSemanticsNodes().isEmpty())
        }

        composeRule.activityRuleBack()
        composeRule.onNodeWithContentDescription(editorHint).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(moreLabel).performClick()
        composeRule.onNodeWithText(settingsLabel).performClick()
        composeRule.onNodeWithText(settingsTitle).assertIsDisplayed()
        if (isExpandedScreenWidth(width)) {
            composeRule.onNodeWithTag("settings_list_pane").assertIsDisplayed()
            composeRule.onNodeWithTag("settings_detail_pane").assertIsDisplayed()
        } else {
            assertTrue(composeRule.onAllNodesWithTag("settings_list_pane").fetchSemanticsNodes().isEmpty())
        }
    }

    @Test(timeout = 180_000)
    fun rotationKeepsTheNoteBeingEditedOnLargeScreens() {
        waitForEditor()
        val width = windowWidthDp()
        val noteText = "Rotation ${System.currentTimeMillis()}"
        composeRule.onNodeWithContentDescription(editorHint).performTextReplacement(noteText)
        composeRule.waitForIdle()
        finishEditingIfNeeded()

        if (!isLargeScreenWidth(width) &&
            composeRule.activity.resources.configuration.smallestScreenWidthDp < LARGE_SCREEN_MIN_WIDTH_DP
        ) {
            // Phones stay portrait-locked; rotation is not part of that layout.
            composeRule.onNodeWithContentDescription(editorHint).assertIsDisplayed()
            return
        }

        val activity = composeRule.activity
        val next =
            if (activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            } else {
                ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }
        composeRule.runOnUiThread { activity.requestedOrientation = next }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(editorHint).assertIsDisplayed()
        composeRule.onNodeWithTag("editor_content").assertIsDisplayed()
    }
}

private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, MainActivity>.activityRuleBack() {
    runOnUiThread { activity.onBackPressedDispatcher.onBackPressed() }
    waitForIdle()
}
