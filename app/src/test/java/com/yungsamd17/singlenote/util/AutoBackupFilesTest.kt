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
            "singlenote-auto-2023-11-14-221320-000.json",
            autoBackupFileName(1_700_000_000_000L),
        )
    }

    @Test
    fun manualExportsAreNeverMistakenForScheduledBackups() {
        assertFalse(isAutoBackupFileName("singlenote-backup.json"))
        assertFalse(isAutoBackupFileName("singlenote-auto-2023-11-14.json"))
        assertFalse(isAutoBackupFileName("singlenote-auto-2023-11-14-223200-000.json.bak"))
        assertFalse(isAutoBackupFileName("singlenote-auto-2023-11-14-223200-000.json (1)"))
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
