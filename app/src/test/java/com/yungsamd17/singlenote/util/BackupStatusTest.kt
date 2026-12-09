package com.yungsamd17.singlenote.util

import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure rules for the Backup screen status: derivation, time labels, folder labels — no Android. */
class BackupStatusTest {

    private val strings = BackupTimeStrings(
        never = "Never",
        today = "Today, %1\$s",
        yesterday = "Yesterday, %1\$s",
        daysAgo = "%1\$d days ago",
        tomorrow = "Tomorrow, %1\$s",
    )
    private val zone = ZoneId.of("UTC")
    private val locale = Locale.US

    // A Monday noon in UTC, so day boundaries are exact.
    private val now = 1_768_824_000_000L // 2026-01-19T12:00:00Z
    private val day = 86_400_000L

    @Test
    fun lastAnyIsNullWhenNeitherBackupRan() {
        val timestamps = BackupTimestamps(null, null)

        assertNull(timestamps.lastAnyAt)
        assertFalse(timestamps.lastAnyWasScheduled)
    }

    @Test
    fun lastAnyPicksTheNewerTimestampAndItsKind() {
        assertEquals(200L, BackupTimestamps(200L, 100L).lastAnyAt)
        assertFalse(BackupTimestamps(200L, 100L).lastAnyWasScheduled)

        assertEquals(200L, BackupTimestamps(100L, 200L).lastAnyAt)
        assertTrue(BackupTimestamps(100L, 200L).lastAnyWasScheduled)
    }

    @Test
    fun aTieCountsAsScheduledAndOneSidedRunsCount() {
        assertTrue(BackupTimestamps(100L, 100L).lastAnyWasScheduled)
        assertTrue(BackupTimestamps(null, 100L).lastAnyWasScheduled)
        assertFalse(BackupTimestamps(100L, null).lastAnyWasScheduled)
    }

    @Test
    fun neverBackedUpFormatsAsNever() {
        assertEquals("Never", formatBackupTime(null, now, strings, locale, zone))
    }

    @Test
    fun nextRunTimeLooksAheadInsteadOfSayingToday() {
        // `now` is a Monday noon; the daily next run lands tomorrow.
        assertEquals("Today, 15:00", formatNextBackupTime(now + 3 * 3_600_000L, now, strings, locale, zone))
        assertEquals("Tomorrow, 12:00", formatNextBackupTime(now + day, now, strings, locale, zone))
        assertEquals("Thu, 12:00", formatNextBackupTime(now + 3 * day, now, strings, locale, zone))
        assertEquals("26 Jan 2026", formatNextBackupTime(now + 7 * day, now, strings, locale, zone))
        assertEquals("Never", formatNextBackupTime(null, now, strings, locale, zone))
        // A run that is already due reads as today, not as a past date.
        assertEquals("Today, 12:00", formatNextBackupTime(now - day, now, strings, locale, zone))
    }

    @Test
    fun todayAndYesterdayUseTheTime() {
        assertEquals("Today, 12:00", formatBackupTime(now, now, strings, locale, zone))
        // Two and a half hours earlier the same day.
        assertEquals("Today, 09:30", formatBackupTime(now - 9_000_000L, now, strings, locale, zone))
        assertEquals("Yesterday, 12:00", formatBackupTime(now - day, now, strings, locale, zone))
    }

    @Test
    fun scheduledTimeMigratesFromTheOldKey() {
        // The new key wins when both are present.
        assertEquals(200L, migrateScheduledBackupTime(200L, 100L))
        // Installs from before the split only wrote the legacy key.
        assertEquals(100L, migrateScheduledBackupTime(null, 100L))
        assertEquals(null, migrateScheduledBackupTime(null, null))
        // A stored zero means "never": the new key falls back to the old
        // one, and a zero legacy value is no backup at all.
        assertEquals(100L, migrateScheduledBackupTime(0L, 100L))
        assertEquals(null, migrateScheduledBackupTime(null, 0L))
        assertEquals(null, migrateScheduledBackupTime(0L, null))
    }

    @Test
    fun twoToSixDaysAgoCountTheDays() {
        assertEquals("2 days ago", formatBackupTime(now - 2 * day, now, strings, locale, zone))
        assertEquals("6 days ago", formatBackupTime(now - 6 * day, now, strings, locale, zone))
    }

    @Test
    fun sevenDaysAndOlderShowTheDate() {
        assertEquals("12 Jan 2026", formatBackupTime(now - 7 * day, now, strings, locale, zone))
        assertEquals("20 Dec 2025", formatBackupTime(now - 30 * day, now, strings, locale, zone))
    }

    @Test
    fun aFutureTimestampReadsAsToday() {
        assertEquals("Today, 12:00", formatBackupTime(now + day, now, strings, locale, zone))
    }

    @Test
    fun staleNeedsTheScheduleOnAndAnOldOrMissingBackup() {
        assertTrue(isBackupStale(null, scheduledEnabled = true, now))
        assertTrue(isBackupStale(now - 8 * day, scheduledEnabled = true, now))
        assertFalse(isBackupStale(now - 7 * day, scheduledEnabled = true, now))
        assertFalse(isBackupStale(now - 6 * day, scheduledEnabled = true, now))
        assertFalse(isBackupStale(null, scheduledEnabled = false, now))
        assertFalse(isBackupStale(now - 30 * day, scheduledEnabled = false, now))
    }

    @Test
    fun folderLabelShowsParentAndFolder() {
        assertEquals(
            "Download/files",
            formatFolderLabel("content://com.android.externalstorage.documents/tree/primary%3ADownload%2Ffiles"),
        )
        assertEquals("Download/files", formatFolderLabel("primary:Download/files"))
    }

    @Test
    fun folderLabelShowsOnlyTheFolderAtTheStorageRoot() {
        assertEquals(
            "Download",
            formatFolderLabel("content://com.android.externalstorage.documents/tree/primary%3ADownload"),
        )
        assertEquals("Download", formatFolderLabel("primary:Download"))
    }

    @Test
    fun folderLabelShowsOnlyTheLastTwoLevelsWhenNestedDeeper() {
        assertEquals("C/D", formatFolderLabel("primary:A/B/C/D"))
        // Percent-encoded bytes are UTF-8, not Latin-1: `á` is two bytes.
        assertEquals(
            "Download/Zálohy",
            formatFolderLabel("primary:Download/Z%C3%A1lohy"),
        )
    }

    @Test
    fun folderLabelFallsBackWhenThePathCannotBeResolved() {
        assertNull(formatFolderLabel(null))
        assertNull(formatFolderLabel(""))
        assertNull(formatFolderLabel("primary:"))
        assertNull(formatFolderLabel("not a uri"))
        // A single opaque segment from another provider is not a folder name.
        assertNull(formatFolderLabel("com.example.provider:12345"))
        // …but a real path from that provider still resolves.
        assertEquals("Photos/2026", formatFolderLabel("com.example.provider:Photos/2026"))
    }
}
