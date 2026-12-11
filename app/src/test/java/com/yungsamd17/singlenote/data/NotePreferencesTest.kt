package com.yungsamd17.singlenote.data

import androidx.test.core.app.ApplicationProvider
import com.yungsamd17.singlenote.util.AUTO_BACKUP_WEEKLY
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Covers the DataStore-backed preferences: every value survives a write and
 * comes back on the next read.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotePreferencesTest {

    @Before
    fun setUp() {
        // Every test gets its own data directory: start from a fresh
        // preferences instance instead of one a previous test left behind.
        NotePreferences.resetForTests()
    }

    private val preferences: NotePreferences
        get() = NotePreferences.get(ApplicationProvider.getApplicationContext())

    @Test
    fun themeAndFontAndSizeRoundTrip() = runBlocking {
        val prefs = preferences

        prefs.setThemeMode(NotePreferences.THEME_DARK)
        prefs.setFontFamily(NotePreferences.FONT_SERIF)
        prefs.setTextSize(NotePreferences.SIZE_LARGE)

        assertEquals(NotePreferences.THEME_DARK, prefs.themeMode.first())
        assertEquals(NotePreferences.FONT_SERIF, prefs.fontFamily.first())
        assertEquals(NotePreferences.SIZE_LARGE, prefs.textSize.first())
    }

    @Test
    fun accentAndSwitchesRoundTrip() = runBlocking {
        val prefs = preferences

        prefs.setAccentColor(NotePreferences.ACCENT_TEAL)
        prefs.setDynamicColors(true)
        prefs.setAmoled(true)
        prefs.setMonochrome(true)

        assertEquals(NotePreferences.ACCENT_TEAL, prefs.accentColor.first())
        assertEquals(true, prefs.dynamicColors.first())
        assertEquals(true, prefs.amoled.first())
        assertEquals(true, prefs.monochrome.first())
    }

    @Test
    fun noteStylePreferencesRoundTrip() = runBlocking {
        val prefs = preferences
        prefs.setFontFamily(NotePreferences.FONT_APP)
        prefs.setLineSpacing(NotePreferences.LINE_SPACING_COMFORTABLE)

        assertEquals(NotePreferences.FONT_APP, prefs.fontFamily.first())
        assertEquals(NotePreferences.LINE_SPACING_COMFORTABLE, prefs.lineSpacing.first())
    }

    @Test
    fun appFontAndIconRoundTrip() = runBlocking {
        val prefs = preferences

        prefs.setAppFont("mono")
        prefs.setAppIcon("dynamic")

        assertEquals("mono", prefs.appFont.first())
        assertEquals("dynamic", prefs.appIcon.first())
    }

    @Test
    fun notificationPreferencesRoundTrip() = runBlocking {
        val prefs = preferences

        prefs.setPinned(true)
        prefs.setNotificationsEnabled(false)
        prefs.setLockscreenVisible(false)
        prefs.setHideOnLockscreen(true)
        prefs.setNotificationTitleFirstLine(true)
        prefs.setUpdateChecksEnabled(false)

        assertEquals(true, prefs.pinned.first())
        assertEquals(false, prefs.notificationsEnabled.first())
        assertEquals(false, prefs.lockscreenVisible.first())
        assertEquals(true, prefs.hideOnLockscreen.first())
        assertEquals(true, prefs.notificationTitleFirstLine.first())
        assertEquals(false, prefs.updateChecksEnabled.first())
    }


    @Test
    fun archiveSortAndOrderRoundTrip() = runBlocking {
        val prefs = preferences

        prefs.setArchiveSort("title")
        prefs.setArchiveOrder("ascending")

        assertEquals("title", prefs.archiveSort.first())
        assertEquals("ascending", prefs.archiveOrder.first())
    }

    @Test
    fun snapshotAndRestoreRoundTripEveryStoredPreference() = runBlocking {
        val prefs = preferences
        prefs.setThemeMode(NotePreferences.THEME_DARK)
        prefs.setPinned(true)
        prefs.setArchiveSort("title")

        val snapshot = prefs.snapshot()
        assertEquals(NotePreferences.THEME_DARK, snapshot["theme_mode"])
        assertEquals(true, snapshot["pin_current_note"])
        assertEquals("title", snapshot["archive_sort"])

        prefs.restore(mapOf("theme_mode" to NotePreferences.THEME_LIGHT, "amoled" to true))

        assertEquals(NotePreferences.THEME_LIGHT, prefs.themeMode.first())
        assertEquals(true, prefs.amoled.first())
        // Restore replaces the store: a preference absent from the backup
        // goes back to its default instead of lingering on the device.
        assertEquals(false, prefs.pinned.first())
    }

    @Test
    fun automaticBackupSettingsSurviveARestore() = runBlocking {
        val prefs = preferences
        val folder = "content://com.example.provider/tree/root"

        prefs.setAutoBackupFolder(folder)
        prefs.setAutoBackupFrequency(AUTO_BACKUP_WEEKLY)
        prefs.setAutoBackupEnabled(true)
        prefs.setAutoBackupCustom(12, "hours")
        prefs.setAutoBackupLastAt(1234L)
        prefs.setOnboardingCompleted(true)

        prefs.restore(mapOf("theme_mode" to NotePreferences.THEME_LIGHT))

        assertEquals(folder, prefs.autoBackupFolder.first())
        assertEquals(AUTO_BACKUP_WEEKLY, prefs.autoBackupFrequency.first())
        assertEquals(true, prefs.autoBackupEnabled.first())
        assertEquals(12, prefs.autoBackupCustomValue.first())
        assertEquals("hours", prefs.autoBackupCustomUnit.first())
        assertEquals(1234L, prefs.autoBackupLastAt.first())
        // The intro is install state, not a transferable setting.
        assertEquals(true, prefs.onboardingCompleted.first())

        prefs.setAutoBackupFolder(null)
        assertEquals(null, prefs.autoBackupFolder.first())
    }

    @Test
    fun legacyFrequencyEnablesScheduledBackups() = runBlocking {
        val prefs = preferences
        prefs.setAutoBackupFrequency(AUTO_BACKUP_WEEKLY)
        assertEquals(true, prefs.autoBackupEnabled.first())

        prefs.setAutoBackupEnabled(false)
        assertEquals(false, prefs.autoBackupEnabled.first())
        assertEquals(AUTO_BACKUP_WEEKLY, prefs.autoBackupFrequency.first())
    }

    @Test
    fun onboardingStartsUnfinishedAndStaysFinished() = runBlocking {
        val prefs = preferences

        // A fresh install opens on the intro; Skip or Done persists the flag.
        assertEquals(false, prefs.onboardingCompleted.first())
        prefs.setOnboardingCompleted(true)
        assertEquals(true, prefs.onboardingCompleted.first())
    }

    @Test
    fun startupAppearanceCarriesTheOnboardingFlag() = runBlocking {
        val prefs = preferences

        // The first screen is decided from this one snapshot, so the flag
        // must ride along with the theme instead of a second read. Reset it
        // first: another test in this class may already have finished it.
        prefs.setOnboardingCompleted(false)
        assertEquals(false, prefs.startupAppearance.first().onboardingCompleted)
        prefs.setOnboardingCompleted(true)
        assertEquals(true, prefs.startupAppearance.first().onboardingCompleted)
    }

    @Test
    fun systemAccentResolvesToTheDefaultAccent() {
        assertEquals(
            NotePreferences.ACCENT_DEFAULT,
            NotePreferences.resolveAccentColor(NotePreferences.ACCENT_SYSTEM),
        )
        assertEquals(
            NotePreferences.ACCENT_DEFAULT,
            NotePreferences.resolveAccentColor(null),
        )
        assertEquals(
            NotePreferences.ACCENT_BLUE,
            NotePreferences.resolveAccentColor(NotePreferences.ACCENT_BLUE),
        )
    }

    @Test
    fun manualAndScheduledBackupTimestampsRoundTrip() = runBlocking {
        val prefs = preferences

        // No initial-value assertions: the DataStore file is shared
        // across the tests in this class, so another test may have
        // written these keys already. The migration from the old key
        // is covered by the pure BackupStatusTest instead.
        prefs.setManualBackupLastAt(111L)
        prefs.setScheduledBackupLastAt(222L)

        assertEquals(111L, prefs.manualBackupLastAt.first())
        assertEquals(222L, prefs.scheduledBackupLastAt.first())
        // The legacy key stays in sync with the scheduled time.
        assertEquals(222L, prefs.autoBackupLastAt.first())
    }

    @Test
    fun backupTimestampsSurviveARestore() = runBlocking {
        val prefs = preferences

        prefs.setManualBackupLastAt(111L)
        prefs.setScheduledBackupLastAt(222L)

        prefs.restore(mapOf("theme_mode" to NotePreferences.THEME_LIGHT))

        assertEquals(111L, prefs.manualBackupLastAt.first())
        assertEquals(222L, prefs.scheduledBackupLastAt.first())
    }

    @Test
    fun dynamicColorsFollowTheLegacySystemAccent() {
        assertEquals(true, NotePreferences.resolveDynamicColors(null, NotePreferences.ACCENT_SYSTEM))
        assertEquals(false, NotePreferences.resolveDynamicColors(null, NotePreferences.ACCENT_DEFAULT))
        assertEquals(true, NotePreferences.resolveDynamicColors(true, NotePreferences.ACCENT_DEFAULT))
        // Android below 12 has no wallpaper colors to pick from.
        assertEquals(
            false,
            NotePreferences.resolveDynamicColors(true, NotePreferences.ACCENT_SYSTEM, supported = false),
        )
    }
}
