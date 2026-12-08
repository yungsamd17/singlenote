package com.yungsamd17.singlenote.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yungsamd17.singlenote.backup.AutoBackupManager
import com.yungsamd17.singlenote.data.BackupStore
import com.yungsamd17.singlenote.data.Note
import com.yungsamd17.singlenote.util.AUTO_BACKUP_DAILY
import com.yungsamd17.singlenote.util.AUTO_UNIT_DAYS
import com.yungsamd17.singlenote.util.BackupPayload
import com.yungsamd17.singlenote.util.BackupSelection
import com.yungsamd17.singlenote.util.BackupSnapshot
import com.yungsamd17.singlenote.util.BackupTimestamps
import com.yungsamd17.singlenote.util.ImportFilterResult
import com.yungsamd17.singlenote.util.RestoreResult
import com.yungsamd17.singlenote.util.RestoreSelection
import com.yungsamd17.singlenote.util.buildArchiveJson
import com.yungsamd17.singlenote.util.buildArchiveText
import com.yungsamd17.singlenote.util.buildBackupJson
import com.yungsamd17.singlenote.util.filterDuplicateNotes
import com.yungsamd17.singlenote.util.parseBackupFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Counts shown on the Backup screen so the toggles say what is there. */
data class BackupPreview(
    val activeNote: Boolean = false,
    val archivedCount: Int = 0,
    val settingsCount: Int = 0,
    val widgetCount: Int = 0,
    // False until the real counts arrive: the restore dialog must not hide
    // its note choices because of the initial all-zero placeholder.
    val loaded: Boolean = false,
)

/** State of the scheduled backups shown on the Backup screen. */
data class AutoBackupState(
    val enabled: Boolean = false,
    val folderUri: String? = null,
    val folderLabel: String? = null,
    val frequency: String = AUTO_BACKUP_DAILY,
    val customValue: Int = 1,
    val customUnit: String = AUTO_UNIT_DAYS,
    val lastManualAt: Long? = null,
    val lastScheduledAt: Long? = null,
    val nextRunAt: Long? = null,
    val loaded: Boolean = false,
) {
    /**
     * The newer backup, of either kind. Derived here, never stored, so
     * the card and the rows can never disagree about which was last.
     */
    val lastAnyAt: Long?
        get() = BackupTimestamps(lastManualAt, lastScheduledAt).lastAnyAt

    /** True when the newest backup came from the schedule. */
    val lastAnyWasScheduled: Boolean
        get() = BackupTimestamps(lastManualAt, lastScheduledAt).lastAnyWasScheduled
}

class BackupViewModel(
    private val store: BackupStore,
    private val autoBackup: AutoBackupManager? = null,
) : ViewModel() {

    /** Serialized backup kept across the SAF picker without a Bundle. */
    var pendingExport: String? = null

    /** Whether [pendingExport] is a full backup: only its success counts as a manual backup. */
    var pendingExportIsBackup: Boolean = false

    private val _preview = MutableStateFlow(BackupPreview())
    val preview: StateFlow<BackupPreview> = _preview.asStateFlow()

    private val _auto = MutableStateFlow(AutoBackupState())
    val auto: StateFlow<AutoBackupState> = _auto.asStateFlow()

    init {
        // Load the counts now, not when the screen opens: this ViewModel
        // is created at app launch (MainActivity holds it), so by the
        // time the user opens Backup & restore the toggles already show
        // their real state instead of flipping after the first frame.
        refresh()
        if (autoBackup != null) {
            viewModelScope.launch {
                // combine() only has typed overloads up to five flows, so
                // the two timestamps join the same way the old lastAt did.
                combine(
                    autoBackup.folder,
                    autoBackup.enabled,
                    autoBackup.frequency,
                    autoBackup.customValue,
                    autoBackup.customUnit,
                ) { folder, enabled, frequency, value, unit ->
                    AutoBackupState(
                        enabled = enabled,
                        folderUri = folder,
                        folderLabel = autoBackup.folderLabel(folder?.let(Uri::parse)),
                        frequency = frequency,
                        customValue = value,
                        customUnit = unit,
                        nextRunAt = _auto.value.nextRunAt,
                        loaded = true,
                    )
                }.combine(autoBackup.lastManualAt) { state, manualAt ->
                    state.copy(lastManualAt = manualAt)
                }.combine(autoBackup.lastScheduledAt) { state, scheduledAt ->
                    state.copy(lastScheduledAt = scheduledAt)
                }.collect { _auto.value = it }
            }
        }
    }

    /**
     * (Re)loads the counts: once at launch from init, and again whenever
     * the screen opens, so the counts stay fresh while notes change
     * elsewhere in the app.
     */
    fun refresh() {
        viewModelScope.launch {
            val snapshot = collect()
            _preview.value = BackupPreview(
                activeNote = snapshot.active?.content?.isNotBlank() == true,
                archivedCount = snapshot.archived.size,
                settingsCount = snapshot.settings.size,
                widgetCount = snapshot.widgetStyles.keys.count { it == "remembered" || it.toIntOrNull() != null },
                loaded = true,
            )
            loadNextRun()
        }
    }

    /**
     * Records a manual backup whose file write already succeeded. The
     * screen calls this only after the SAF export reports success, so a
     * failed or cancelled export never updates the timestamp.
     */
    fun recordManualBackup() {
        viewModelScope.launch { autoBackup?.recordManualBackup() }
    }

    /** Asks WorkManager when the next scheduled run is due, if any. */
    private suspend fun loadNextRun() {
        val next = runCatching { autoBackup?.nextRunAt() }.getOrNull()
        if (next != _auto.value.nextRunAt) {
            _auto.value = _auto.value.copy(nextRunAt = next)
        }
    }

    private suspend fun collect(): BackupSnapshot =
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
        )

    /** Serializes the selected categories while the system save picker is open. */
    suspend fun createBackup(selection: BackupSelection): String =
        buildBackupJson(collect(), selection)

    /**
     * Notes-only export: the active note first, then the archive, in both
     * formats. A blank active note is not a note yet, so it stays out —
     * otherwise an empty export would gain a blank entry.
     */
    suspend fun createNotesExport(json: Boolean): String {
        val active = store.activeNote()?.takeIf { it.content.isNotBlank() }
        val notes = listOfNotNull(active) + store.archivedNotes()
        return if (json) buildArchiveJson(notes) else buildArchiveText(notes)
    }

    /**
     * Imports a full backup or a legacy archive. Notes are deduplicated before
     * they are written; a legacy archive can only add notes — it never deletes
     * the main note, even when "Replace" was selected.
     */
    suspend fun restore(raw: String, selection: RestoreSelection): RestoreResult {
        // A pending editor save would otherwise land on top of the restored note.
        store.flushPendingNote()
        return when (val payload = parseBackupFile(raw)) {
            is BackupPayload.Full -> restoreFull(payload.snapshot, selection)
            is BackupPayload.Notes -> importNotes(payload.notes, payload.plainText, selection.notes)
        }
    }

    private suspend fun restoreFull(snapshot: BackupSnapshot, selection: RestoreSelection): RestoreResult {
        var result = RestoreResult()
        if (selection.notes && (snapshot.hasActiveNote || snapshot.hasArchivedNotes)) {
            result = if (selection.replaceNotes) {
                // Replace only what the file actually contains: a backup with
                // just the active note must not wipe the archive, and vice versa.
                val active = if (snapshot.hasActiveNote) snapshot.active else store.activeNote()
                val archived = if (snapshot.hasArchivedNotes) snapshot.archived else store.archivedNotes()
                store.replaceNotes(active, archived)
                RestoreResult(
                    activeRestored = snapshot.hasActiveNote && snapshot.active != null,
                    archivedAdded = if (snapshot.hasArchivedNotes) snapshot.archived.size else 0,
                )
            } else {
                val existing = store.archivedNotes()
                val filtered =
                    if (snapshot.hasArchivedNotes) filterDuplicateNotes(snapshot.archived, existing)
                    else ImportFilterResult(emptyList(), 0)
                val active =
                    snapshot.active?.takeIf {
                        snapshot.hasActiveNote && store.activeNote()?.content.isNullOrBlank()
                    }
                active?.let { store.restoreActive(it) }
                if (filtered.accepted.isNotEmpty()) store.importArchived(filtered.accepted)
                RestoreResult(
                    activeRestored = active != null,
                    archivedAdded = filtered.accepted.size,
                    archivedSkipped = filtered.skipped,
                )
            }
        }
        if (selection.appSettings && snapshot.hasSettings) {
            store.applySettings(snapshot.settings)
            store.applyLanguage(snapshot.languageTag)
            result = result.copy(settingsRestored = true)
        }
        if (selection.widgetSettings && snapshot.hasWidgets) {
            store.applyWidgetStyles(snapshot.widgetStyles)
            result = result.copy(widgetStylesRestored = true)
        }
        store.refreshSurfaces()
        refresh()
        return result
    }

    private suspend fun importNotes(
        notes: List<Note>,
        plainText: Boolean,
        enabled: Boolean,
    ): RestoreResult {
        if (!enabled) return RestoreResult()
        // A JSON export carries the active note too: it is the entry
        // without an archive time, and it goes back to the main view, but
        // only when the main view is empty — the same rule a full restore
        // uses. A plain-text export has no such marker, so every block
        // lands in the archive as before; its content is still preserved.
        // Only the first such entry is the active note; any further ones
        // are archived like the rest instead of being dropped.
        val activeIndex = notes.indexOfFirst { it.archivedAt == null }
        val active = activeIndex.takeIf { it >= 0 }?.let { notes[it] }
        val archived = notes.filterIndexed { index, _ -> index != activeIndex }
        val filtered = filterDuplicateNotes(archived, store.archivedNotes(), matchContentOnly = plainText)
        val restoredActive = active?.takeIf { store.activeNote()?.content.isNullOrBlank() }
        restoredActive?.let { store.restoreActive(it) }
        if (filtered.accepted.isNotEmpty()) store.importArchived(filtered.accepted)
        store.refreshSurfaces()
        refresh()
        return RestoreResult(
            activeRestored = restoredActive != null,
            archivedAdded = filtered.accepted.size,
            archivedSkipped = filtered.skipped,
        )
    }

    /** Persists a persisted SAF tree URI (or clears it) and reschedules work. */
    fun setAutoFolder(uri: String?) {
        viewModelScope.launch {
            autoBackup?.setFolder(uri)
            loadNextRun()
        }
    }

    fun setAutoFrequency(frequency: String) {
        viewModelScope.launch {
            autoBackup?.setFrequency(frequency)
            loadNextRun()
        }
    }

    fun setAutoEnabled(enabled: Boolean) {
        viewModelScope.launch {
            autoBackup?.setEnabled(enabled)
            loadNextRun()
        }
    }

    fun setAutoSchedule(frequency: String, customValue: Int, customUnit: String) {
        viewModelScope.launch {
            autoBackup?.setSchedule(frequency, customValue, customUnit)
            loadNextRun()
        }
    }

    companion object {
        fun factory(store: BackupStore, autoBackup: AutoBackupManager? = null) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    BackupViewModel(store, autoBackup) as T
            }
    }
}
