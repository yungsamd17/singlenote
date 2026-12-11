package com.yungsamd17.singlenote.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.yungsamd17.singlenote.data.BackupRepository
import com.yungsamd17.singlenote.data.NotePreferences
import com.yungsamd17.singlenote.data.NoteRepository
import com.yungsamd17.singlenote.util.AUTO_BACKUP_KEEP
import com.yungsamd17.singlenote.util.BackupSnapshot
import com.yungsamd17.singlenote.util.autoBackupFileName
import com.yungsamd17.singlenote.util.autoBackupIntervalMinutes
import com.yungsamd17.singlenote.util.autoBackupNamesToDelete
import com.yungsamd17.singlenote.util.buildBackupJson
import com.yungsamd17.singlenote.util.formatFolderLabel
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Outcome of one scheduled backup attempt. */
sealed interface BackupOutcome {
    data class Success(val name: String) : BackupOutcome
    data class Skipped(val reason: String) : BackupOutcome
    data class Failed(val reason: String) : BackupOutcome
}

/**
 * Writes full backups into the folder the user picked with the system document
 * tree picker. The persisted URI permission survives reboots; no storage
 * permission is requested. All data stays on the device / in the provider the
 * user chose.
 */
class AutoBackupManager(
    private val context: Context,
    private val preferences: NotePreferences,
    notes: NoteRepository,
) {
    private val resolver = context.contentResolver
    private val store = BackupRepository(context, notes, preferences)

    val folder: Flow<String?> = preferences.autoBackupFolder
    val enabled: Flow<Boolean> = preferences.autoBackupEnabled
    val frequency: Flow<String> = preferences.autoBackupFrequency
    val lastManualAt: Flow<Long?> = preferences.manualBackupLastAt
    val lastScheduledAt: Flow<Long?> = preferences.scheduledBackupLastAt
    val customValue: Flow<Int> = preferences.autoBackupCustomValue
    val customUnit: Flow<String> = preferences.autoBackupCustomUnit

    suspend fun folderUri(): Uri? =
        preferences.autoBackupFolder.first()?.let { Uri.parse(it) }

    suspend fun frequency(): String = preferences.autoBackupFrequency.first()

    suspend fun setFolder(uri: String?) {
        preferences.setAutoBackupFolder(uri)
        reschedule()
    }

    suspend fun setFrequency(value: String) {
        preferences.setAutoBackupFrequency(value)
        reschedule()
    }

    suspend fun setEnabled(value: Boolean) {
        preferences.setAutoBackupEnabled(value)
        reschedule()
    }

    /** Writes frequency and custom interval together so one reschedule covers both. */
    suspend fun setSchedule(frequency: String, customValue: Int, customUnit: String) {
        preferences.setAutoBackupFrequency(frequency)
        preferences.setAutoBackupCustom(customValue, customUnit)
        reschedule()
    }

    private suspend fun reschedule() {
        val frequency = preferences.autoBackupFrequency.first()
        val enabled = preferences.autoBackupEnabled.first()
        val customValue = preferences.autoBackupCustomValue.first()
        val customUnit = preferences.autoBackupCustomUnit.first()
        configure(frequency, enabled, customValue, customUnit, force = true)
        preferences.setAutoBackupSchedule(scheduleKey(frequency, enabled, customValue, customUnit))
    }

    /**
     * Startup path: re-assert the schedule only when it actually changed.
     * WorkManager initializes on demand now, so an unconditional configure
     * would open its database on every launch and undo that.
     */
    suspend fun ensureScheduled() {
        val frequency = preferences.autoBackupFrequency.first()
        val enabled = preferences.autoBackupEnabled.first()
        val customValue = preferences.autoBackupCustomValue.first()
        val customUnit = preferences.autoBackupCustomUnit.first()
        val key = scheduleKey(frequency, enabled, customValue, customUnit)
        if (preferences.autoBackupSchedule.first() == key) return
        configure(frequency, enabled, customValue, customUnit)
        preferences.setAutoBackupSchedule(key)
    }

    private fun scheduleKey(
        frequency: String,
        enabled: Boolean,
        customValue: Int,
        customUnit: String,
    ): String = "$frequency|$enabled|$customValue|$customUnit"

    fun configure(
        frequency: String,
        enabled: Boolean,
        customValue: Int,
        customUnit: String,
        force: Boolean = false,
    ) = AutoBackupScheduler.configure(context, frequency, enabled, customValue, customUnit, force)

    /**
     * Display label for the chosen folder, or null when nothing is set.
     * The tree URI usually carries the folder and its parent
     * ("Download/files"); only when that path cannot be resolved does this
     * fall back to the folder's display name. A raw URI is never shown.
     */
    fun folderLabel(folder: Uri?): String? {
        folder ?: return null
        formatFolderLabel(folder.toString())?.let { return it }
        return try {
            val doc =
                DocumentsContract.buildDocumentUriUsingTree(
                    folder,
                    DocumentsContract.getTreeDocumentId(folder),
                )
            resolver.query(doc, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && index >= 0) cursor.getString(index) else null
            }
        } catch (_: SecurityException) {
            null
        }
    }

    /**
     * Records a manual backup that has already been written successfully.
     * Callers must only call this after the write succeeds; a failed or
     * cancelled export must never update the timestamp.
     */
    suspend fun recordManualBackup(now: Long = System.currentTimeMillis()) {
        preferences.setManualBackupLastAt(now)
    }

    /**
     * When the next scheduled backup is due, or null when it is not
     * available. WorkManager 2.7 does not expose the exact enqueued time
     * ([androidx.work.WorkInfo.nextScheduleTimeMillis] arrived in 2.9), so
     * the next run is the last scheduled run plus the chosen interval —
     * the cadence the periodic work repeats on. Before the first run
     * there is no anchor to count from, and a time already in the past
     * (schedule re-enabled after a long pause) is not a next run.
     */
    suspend fun nextRunAt(now: Long = System.currentTimeMillis()): Long? {
        if (!preferences.autoBackupEnabled.first()) return null
        val last = preferences.scheduledBackupLastAt.first() ?: return null
        val minutes =
            autoBackupIntervalMinutes(
                preferences.autoBackupFrequency.first(),
                preferences.autoBackupCustomValue.first(),
                preferences.autoBackupCustomUnit.first(),
            ) ?: return null
        return (last + TimeUnit.MINUTES.toMillis(minutes)).takeIf { it > now }
    }

    suspend fun perform(): BackupOutcome {
        val folder = folderUri()
            ?: return BackupOutcome.Skipped("no folder selected")
        val now = System.currentTimeMillis()
        val json = buildBackupJson(
            BackupSnapshot(
                active = store.activeNote(),
                archived = store.archivedNotes(),
                settings = store.settings(),
                widgetStyles = store.widgetStyles(),
                languageTag = store.languageTag(),
                hasActiveNote = true,
                hasArchivedNotes = true,
                hasSettings = true,
                hasWidgets = true,
            ),
            savedAt = now,
        )
        val name = autoBackupFileName(now)
        return try {
            val root =
                DocumentsContract.buildDocumentUriUsingTree(
                    folder,
                    DocumentsContract.getTreeDocumentId(folder),
                )
            val file =
                DocumentsContract.createDocument(resolver, root, "application/json", name)
                    ?: return BackupOutcome.Failed("folder is no longer writable")
            resolver.openOutputStream(file, "w")?.bufferedWriter(Charsets.UTF_8)?.use {
                it.write(json)
            } ?: return BackupOutcome.Failed("could not open the backup file")
            prune(folder)
            // Only a backup that was actually written updates the
            // timestamp; every failure path above returns first.
            preferences.setScheduledBackupLastAt(now)
            BackupOutcome.Success(name)
        } catch (_: SecurityException) {
            // The persisted permission was revoked (folder moved, app data
            // restored on another device). Ask for a new folder.
            BackupOutcome.Failed("folder access was revoked")
        } catch (_: IOException) {
            BackupOutcome.Failed("could not write the backup file")
        }
    }

    /** Deletes only files this feature created, never other files in the folder. */
    private fun prune(folder: Uri) {
        val children =
            DocumentsContract.buildChildDocumentsUriUsingTree(
                folder,
                DocumentsContract.getTreeDocumentId(folder),
            )
        val names = mutableMapOf<String, String>()
        resolver.query(
            children,
            arrayOf(
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val idIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            while (cursor.moveToNext()) {
                if (nameIndex < 0 || idIndex < 0) continue
                names[cursor.getString(nameIndex)] = cursor.getString(idIndex)
            }
        }
        autoBackupNamesToDelete(names.keys.toList(), AUTO_BACKUP_KEEP).forEach { name ->
            names[name]?.let { id ->
                try {
                    DocumentsContract.deleteDocument(
                        resolver,
                        DocumentsContract.buildDocumentUriUsingTree(folder, id),
                    )
                } catch (_: SecurityException) {
                    // One undeleted old file must not fail an otherwise good
                    // backup; the next run tries again.
                }
            }
        }
    }
}
