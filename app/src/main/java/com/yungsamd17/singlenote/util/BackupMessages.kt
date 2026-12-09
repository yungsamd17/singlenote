package com.yungsamd17.singlenote.util

/**
 * Which snackbar to show after a backup or restore, chosen in one place so
 * every state says what actually happened: a notes export is not a backup,
 * a notes import is not a full restore, and a failed write never claims
 * success. The strings are resolved by the caller (they come from resources);
 * the selection itself is pure and unit-tested.
 */

/** Localized strings for the export result snackbar. */
data class ExportMessageStrings(
    /** Full backup written, e.g. "Backup saved". */
    val backupSaved: String,
    /** Full backup write failed, e.g. "Could not save backup". */
    val backupSaveFailed: String,
    /** Notes-only export written, e.g. "Notes exported". */
    val notesExported: String,
    /** Notes-only export failed, e.g. "Could not export notes". */
    val notesExportFailed: String,
)

/**
 * The export snackbar: a full backup says "backup", a notes-only export says
 * "notes", for both success and failure. [isBackup] is true only for a full
 * backup (see `pendingExportIsBackup`); a cancelled picker never reaches
 * here.
 */
fun exportResultMessage(isBackup: Boolean, ok: Boolean, strings: ExportMessageStrings): String =
    when {
        isBackup && ok -> strings.backupSaved
        isBackup -> strings.backupSaveFailed
        ok -> strings.notesExported
        else -> strings.notesExportFailed
    }

/** Localized strings for the restore/import result snackbar. */
data class RestoreMessageStrings(
    /** Full restore with notes, e.g. "Restored %1$d notes; skipped %2$d." */
    val restored: String,
    /** Notes import with notes, e.g. "Imported %1$d notes; skipped %2$d." */
    val imported: String,
    /** Full restore with exactly one note, e.g. "Restored 1 note." */
    val restoredOne: String,
    /** Notes import with exactly one note, e.g. "Imported 1 note." */
    val importedOne: String,
    /** Only the active note came back, e.g. "Active note restored". */
    val activeRestored: String,
    /** Only the active note came back, e.g. "Active note imported". */
    val activeImported: String,
    /** No notes, settings only, e.g. "Settings restored". */
    val settingsRestored: String,
    /** No notes, widget settings only, e.g. "Widget look saved". */
    val widgetSaved: String,
    /** No notes, settings and widget settings, e.g. "Settings and widget settings restored". */
    val settingsWidgetsRestored: String,
    /** Full restore changed nothing, e.g. "Nothing was restored". */
    val nothingRestored: String,
    /** Notes import changed nothing, e.g. "No new notes to import". */
    val nothingImported: String,
    /** Full restore failed or the file could not be read, e.g. "Could not restore this backup". */
    val restoreFailed: String,
    /** Notes import failed or the file could not be read, e.g. "Could not import these notes". */
    val importFailed: String,
)

/**
 * The restore/import snackbar for a [RestoreResult], or [result] == null when
 * the restore itself threw. A notes import says "imported"; a full restore
 * says "restored" and names what else came back with it (settings, widget
 * settings, or both) when no notes changed.
 */
fun restoreResultMessage(
    isNotesImport: Boolean,
    result: RestoreResult?,
    strings: RestoreMessageStrings,
): String {
    if (result == null) return if (isNotesImport) strings.importFailed else strings.restoreFailed
    val noNotes =
        result.archivedAdded == 0 && result.archivedSkipped == 0 && !result.activeRestored
    // Only the active note came back (a notes export with no archived
    // notes, or a backup holding just the active note): saying "0 notes"
    // would claim nothing happened, so name the active note instead.
    val activeOnly =
        result.activeRestored && result.archivedAdded == 0 && result.archivedSkipped == 0
    // Exactly one note and nothing skipped reads as "1 note", not "1 notes".
    val oneNote = result.archivedAdded == 1 && result.archivedSkipped == 0
    return when {
        isNotesImport && noNotes -> strings.nothingImported
        isNotesImport && activeOnly -> strings.activeImported
        isNotesImport && oneNote -> strings.importedOne
        isNotesImport -> strings.imported.format(result.archivedAdded, result.archivedSkipped)
        noNotes && result.settingsRestored && result.widgetStylesRestored -> strings.settingsWidgetsRestored
        noNotes && result.settingsRestored -> strings.settingsRestored
        noNotes && result.widgetStylesRestored -> strings.widgetSaved
        noNotes -> strings.nothingRestored
        activeOnly -> strings.activeRestored
        oneNote -> strings.restoredOne
        else -> strings.restored.format(result.archivedAdded, result.archivedSkipped)
    }
}
