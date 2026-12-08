package com.yungsamd17.singlenote.util

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupMessagesTest {

    private val exportStrings =
        ExportMessageStrings(
            backupSaved = "Backup saved",
            backupSaveFailed = "Could not save backup",
            notesExported = "Notes exported",
            notesExportFailed = "Could not export notes",
        )

    private val restoreStrings =
        RestoreMessageStrings(
            restored = "Restored %1\$d notes; skipped %2\$d.",
            imported = "Imported %1\$d notes; skipped %2\$d.",
            restoredOne = "Restored 1 note.",
            importedOne = "Imported 1 note.",
            activeRestored = "Active note restored",
            activeImported = "Active note imported",
            settingsRestored = "Settings restored",
            widgetSaved = "Widget look saved",
            settingsWidgetsRestored = "Settings and widget settings restored",
            nothingRestored = "Nothing was restored",
            nothingImported = "No new notes to import",
            restoreFailed = "Could not restore this backup",
            importFailed = "Could not import these notes",
        )

    @Test
    fun exportMessageNamesTheThingThatWasSaved() {
        assertEquals("Backup saved", exportResultMessage(true, true, exportStrings))
        assertEquals("Could not save backup", exportResultMessage(true, false, exportStrings))
        assertEquals("Notes exported", exportResultMessage(false, true, exportStrings))
        assertEquals("Could not export notes", exportResultMessage(false, false, exportStrings))
    }

    @Test
    fun restoreFailureNamesTheKindOfRestore() {
        assertEquals(
            "Could not restore this backup",
            restoreResultMessage(false, null, restoreStrings),
        )
        assertEquals(
            "Could not import these notes",
            restoreResultMessage(true, null, restoreStrings),
        )
    }

    @Test
    fun notesImportCountsSayImportedNotRestored() {
        val result = RestoreResult(archivedAdded = 3, archivedSkipped = 1)
        assertEquals(
            "Imported 3 notes; skipped 1.",
            restoreResultMessage(true, result, restoreStrings),
        )
        assertEquals(
            "Restored 3 notes; skipped 1.",
            restoreResultMessage(false, result, restoreStrings),
        )
    }

    @Test
    fun activeOnlyRestoreNamesTheActiveNote() {
        assertEquals(
            "Active note restored",
            restoreResultMessage(false, RestoreResult(activeRestored = true), restoreStrings),
        )
        assertEquals(
            "Active note imported",
            restoreResultMessage(true, RestoreResult(activeRestored = true), restoreStrings),
        )
    }

    @Test
    fun oneNoteReadsAsOneNoteNotOneNotes() {
        val oneRestored = RestoreResult(archivedAdded = 1)
        assertEquals("Restored 1 note.", restoreResultMessage(false, oneRestored, restoreStrings))
        assertEquals("Imported 1 note.", restoreResultMessage(true, oneRestored, restoreStrings))
    }

    @Test
    fun notesImportWithNothingNewSaysSo() {
        assertEquals(
            "No new notes to import",
            restoreResultMessage(true, RestoreResult(), restoreStrings),
        )
    }

    @Test
    fun fullRestoreNamesWhatElseCameBackWhenNoNotesChanged() {
        assertEquals(
            "Settings restored",
            restoreResultMessage(false, RestoreResult(settingsRestored = true), restoreStrings),
        )
        assertEquals(
            "Widget look saved",
            restoreResultMessage(false, RestoreResult(widgetStylesRestored = true), restoreStrings),
        )
        assertEquals(
            "Settings and widget settings restored",
            restoreResultMessage(
                false,
                RestoreResult(settingsRestored = true, widgetStylesRestored = true),
                restoreStrings,
            ),
        )
        assertEquals(
            "Nothing was restored",
            restoreResultMessage(false, RestoreResult(), restoreStrings),
        )
    }

    @Test
    fun fullRestoreWithNotesLeadsWithTheNotes() {
        val result =
            RestoreResult(
                archivedAdded = 2,
                settingsRestored = true,
                widgetStylesRestored = true,
            )
        assertEquals(
            "Restored 2 notes; skipped 0.",
            restoreResultMessage(false, result, restoreStrings),
        )
    }
}
