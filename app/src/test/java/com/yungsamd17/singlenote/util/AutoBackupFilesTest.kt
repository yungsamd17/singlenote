package com.yungsamd17.singlenote.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure rules for scheduled-backup file names and pruning — no Android. */
class AutoBackupFilesTest {

    @Test
    fun namesAreSortableAndRecognized() {
        val first = autoBackupFileName(1_700_000_000_000L)
        val later = autoBackupFileName(1_700_000_001_000L)

        assertTrue(isAutoBackupFileName(first))
        assertTrue(isAutoBackupFileName(later))
        assertTrue(first < later)
        assertEquals(
            "singlenote-scheduled-2023-11-14-221320-000.json",
            autoBackupFileName(1_700_000_000_000L),
        )
    }

    @Test
    fun manualNamesSayManualAndCarryTheDateAndTime() {
        val first = manualBackupFileName(1_700_000_000_000L)
        val later = manualBackupFileName(1_700_000_001_000L)

        assertEquals("singlenote-manual-2023-11-14-221320-000.json", first)
        assertTrue(first < later)
        // A manual backup is never pruned as a scheduled one.
        assertFalse(isAutoBackupFileName(first))
    }

    @Test
    fun notesExportNamesSayNotesAndCarryTheDateAndTime() {
        val first = notesExportFileName(1_700_000_000_000L, json = true)
        val later = notesExportFileName(1_700_000_001_000L, json = true)

        assertEquals("singlenote-notes-2023-11-14-221320-000.json", first)
        assertEquals("singlenote-notes-2023-11-14-221320-000.txt", notesExportFileName(1_700_000_000_000L, json = false))
        assertTrue(first < later)
        // A notes export is not a scheduled backup, so it is never pruned.
        assertFalse(isAutoBackupFileName(first))
    }

    @Test
    fun legacyAutoNamesAreStillRecognizedAndPrunedByDate() {
        val legacy = "singlenote-auto-2023-11-14-221320-000.json"
        val newer = autoBackupFileName(1_700_000_001_000L)

        assertTrue(isAutoBackupFileName(legacy))
        // The sort uses the stamp, not the prefix, so the newer
        // scheduled file is kept and the older legacy one is pruned.
        assertEquals(listOf(legacy), autoBackupNamesToDelete(listOf(newer, legacy), keep = 1))
        // ...and a newer legacy file outranks an older scheduled one.
        assertEquals(
            listOf(newer),
            autoBackupNamesToDelete(listOf(newer, "singlenote-auto-2023-11-14-221330-000.json"), keep = 1),
        )
    }

    @Test
    fun manualExportsAreNeverMistakenForScheduledBackups() {
        assertFalse(isAutoBackupFileName("singlenote-backup.json"))
        assertFalse(isAutoBackupFileName("singlenote-manual-2023-11-14-221320-000.json"))
        assertFalse(isAutoBackupFileName("singlenote-scheduled-2023-11-14.json"))
        assertFalse(isAutoBackupFileName("singlenote-auto-2023-11-14.json"))
        assertFalse(isAutoBackupFileName("singlenote-scheduled-2023-11-14-223200-000.json.bak"))
        assertFalse(isAutoBackupFileName("singlenote-scheduled-2023-11-14-223200-000.json (1)"))
    }

    @Test
    fun pruningKeepsOnlyTheNewestScheduledBackups() {
        val names = (0 until 10).map { autoBackupFileName(1_700_000_000_000L + it * 1000L) }
        val extra = "singlenote-backup.json"

        assertEquals(names.take(3).toSet(), autoBackupNamesToDelete(names + extra, keep = 7).toSet())
        assertEquals(emptyList<String>(), autoBackupNamesToDelete(names.take(7)))
    }

    @Test
    fun frequenciesMapToWorkIntervals() {
        assertNull(autoBackupIntervalMinutes(AUTO_BACKUP_OFF))
        assertNull(autoBackupIntervalMinutes("unknown"))
        assertEquals(1440L, autoBackupIntervalMinutes(AUTO_BACKUP_DAILY))
        assertEquals(10080L, autoBackupIntervalMinutes(AUTO_BACKUP_WEEKLY))
        assertEquals(43200L, autoBackupIntervalMinutes(AUTO_BACKUP_MONTHLY))
    }

    @Test
    fun customIntervalsUseTheChosenUnit() = run {
        assertEquals(60L, autoBackupIntervalMinutes(AUTO_BACKUP_CUSTOM, 1, AUTO_UNIT_HOURS))
        assertEquals(720L, autoBackupIntervalMinutes(AUTO_BACKUP_CUSTOM, 12, AUTO_UNIT_HOURS))
        assertEquals(1440L, autoBackupIntervalMinutes(AUTO_BACKUP_CUSTOM, 1, AUTO_UNIT_DAYS))
        assertEquals(20160L, autoBackupIntervalMinutes(AUTO_BACKUP_CUSTOM, 2, AUTO_UNIT_WEEKS))
        assertEquals(43200L, autoBackupIntervalMinutes(AUTO_BACKUP_CUSTOM, 1, AUTO_UNIT_MONTHS))
        assertEquals(
            60L,
            autoBackupIntervalMinutes(AUTO_BACKUP_CUSTOM, 0, AUTO_UNIT_HOURS),
        )
        assertNull(autoBackupIntervalMinutes(AUTO_BACKUP_OFF))
    }
}
