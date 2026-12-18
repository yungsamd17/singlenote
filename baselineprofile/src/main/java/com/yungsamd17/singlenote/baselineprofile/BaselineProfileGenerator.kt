package com.yungsamd17.singlenote.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates the app's Baseline Profile by walking the startup paths that
 * matter most: a cold launch into the editor, the archive and settings.
 *
 * Run on an emulator (CI does) with `:app:generateBaselineProfile`; the
 * AndroidX baseline profile plugin merges the per-test output into one
 * `baseline-prof.txt`. Keep the steps anchored on stable semantics (content
 * descriptions from strings.xml, English default locale) and avoid timing
 * assumptions so a run cannot go flaky.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    /** Cold launch, splash and first frame of the editor. */
    @Test
    fun coldStartup() = baselineProfileRule.collect(PACKAGE_NAME) {
        pressHome()
        startActivityAndWait()
        completeOnboardingIfShown()
        device.wait(Until.hasObject(By.desc(OPEN_ARCHIVE)), 10_000)
    }

    /** From the editor into the archive and back. */
    @Test
    fun openArchive() = baselineProfileRule.collect(PACKAGE_NAME) {
        pressHome()
        startActivityAndWait()
        completeOnboardingIfShown()
        device.findObject(By.desc(OPEN_ARCHIVE))?.click()
        device.wait(Until.hasObject(By.desc(BACK)), 10_000)
        pressBack()
        device.wait(Until.hasObject(By.desc(OPEN_ARCHIVE)), 10_000)
    }

    /** From the editor's overflow menu into settings. */
    @Test
    fun openSettings() = baselineProfileRule.collect(PACKAGE_NAME) {
        pressHome()
        startActivityAndWait()
        completeOnboardingIfShown()
        device.findObject(By.desc(MORE_OPTIONS))?.click()
        device.wait(Until.findObject(By.text(SETTINGS)), 10_000)?.click()
        device.wait(Until.hasObject(By.desc(BACK)), 10_000)
    }

    /**
     * A fresh install starts on the intro. It is shown once, so later
     * iterations (and tests) already land in the editor: only tap Skip when
     * the intro is really there.
     */
    private fun MacrobenchmarkScope.completeOnboardingIfShown() {
        // Already in the editor: the intro is only ever shown once.
        if (device.hasObject(By.desc(OPEN_ARCHIVE))) return
        val skip = device.wait(Until.findObject(By.text(SKIP)), 5_000) ?: return
        // Page one is untappable until its splash reveal lands; wait for the
        // animation to settle before tapping (CI disables animations anyway).
        device.waitForIdle()
        skip.click()
        device.wait(Until.hasObject(By.desc(OPEN_ARCHIVE)), 10_000)
    }

    private companion object {
        const val PACKAGE_NAME = "com.yungsamd17.singlenote"

        // Content descriptions and labels from app/src/main/res/values/strings.xml.
        const val OPEN_ARCHIVE = "Open archive"
        const val MORE_OPTIONS = "More options"
        const val SETTINGS = "Settings"
        const val BACK = "Back"
        const val SKIP = "Skip"
    }
}
