package com.yungsamd17.singlenote.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yungsamd17.singlenote.data.Note
import com.yungsamd17.singlenote.data.ArchiveRestoreUndo
import com.yungsamd17.singlenote.data.NotePreferences.Companion.FONT_DEFAULT
import com.yungsamd17.singlenote.data.NotePreferences.Companion.SIZE_LARGE
import com.yungsamd17.singlenote.data.NotePreferences.Companion.SIZE_MEDIUM
import com.yungsamd17.singlenote.data.NotePreferences.Companion.SIZE_SMALL
import com.yungsamd17.singlenote.data.ArchiveStore
import com.yungsamd17.singlenote.data.NoteStore
import com.yungsamd17.singlenote.data.StartupNoteCache
import com.yungsamd17.singlenote.util.Diagnostics
import com.yungsamd17.singlenote.util.MAX_NOTE_LENGTH
import com.yungsamd17.singlenote.util.startupTrace
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class NoteViewModel(private val store: NoteStore) : ViewModel() {

    private val _text = MutableStateFlow("")
    val text: StateFlow<String> = _text.asStateFlow()

    // Pending destructive action awaiting its Undo window: held here (not in
    // the composable) so the snackbar can be re-shown after rotation and the
    // restore still fires. Cleared on Undo, timeout, or dismissal.
    enum class UndoKind { ARCHIVE, DELETE, SWAP, REPLACE }
    data class PendingUndo(
        val kind: UndoKind,
        val noteId: Long?,
        val content: String,
        val wasPinned: Boolean,
        val createdAtMs: Long,
        val archiveRestore: ArchiveRestoreUndo? = null,
    )
    private val _pendingUndo = MutableStateFlow<PendingUndo?>(null)
    val pendingUndo: StateFlow<PendingUndo?> = _pendingUndo.asStateFlow()

    // False until the stored note plus the display prefs have all emitted
    // their disk truth. The editor waits for it so its first frame already
    // uses the real text size, font and content — the card never resizes
    // or restyles past the launch background.
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    val pinned: StateFlow<Boolean> = store.pinned
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val notificationsEnabled: StateFlow<Boolean> = store.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val fontFamily: StateFlow<String> = store.fontFamily
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FONT_DEFAULT)

    val appFont: StateFlow<String> = store.appFont
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "system")

    val lineSpacing: StateFlow<String> = store.lineSpacing
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "default")

    val textSize: StateFlow<String> = store.textSize
        .stateIn(viewModelScope, SharingStarted.Eagerly, SIZE_MEDIUM)

    fun togglePinned() {
        viewModelScope.launch {
            if (!pinned.value && !notificationsEnabled.value) {
                store.setNotificationsEnabled(true)
                // Fresh opt-in: the lockscreen part defaults on with the
                // permission grant (still one tap off in Settings).
                store.setLockscreenVisible(true)
            }
            store.setPinned(!pinned.value)
        }
    }

    private var currentNoteId: Long? = null
    private var saveJob: Job? = null
    // The content the stored row held at the last sync point: either what
    // this ViewModel wrote itself or what it adopted from another writer.
    // Room re-emits the same row whenever anything in the table changes, so
    // this marker tells our own echo (and a stale re-emission) apart from a
    // real edit made elsewhere, such as the notification's inline reply.
    private var lastKnownContent: String = ""
    // The timestamp of the row we handled last. Room's flow can hand over
    // an older snapshot after a newer one when the editor is busy, and that
    // stale row must never overwrite what is on screen.
    private var lastUpdatedAt: Long = 0L
    // True while a quick action (the notification, the tile, the widget)
    // puts a new note in the place of a pinned one. The new note takes the
    // pin, so the blank editor must not unpin it the way an emptied note
    // does.
    private var keepPinnedForNextNote = false
    // Serializes persist against archive/delete: a flush racing an archive
    // must not interleave, and archive/delete join (rather than orphan) the
    // pending write by holding the same mutex.
    private val persistMutex = Mutex()

    init {
        viewModelScope.launch {
            val noteLoaded = CompletableDeferred<Unit>()
            var firstNote = true
            // The warm-up already read the stored note before composition:
            // adopting it here saves the editor a second query round trip.
            // Consumed once per process; the flow below stays the truth.
            if (StartupNoteCache.isLoaded()) {
                val cached = StartupNoteCache.get()
                StartupNoteCache.reset()
                adopt(cached)
                firstNote = false
                startupTrace.mark("note:first")
                noteLoaded.complete(Unit)
            }
            // Continuous truth: notification actions and the archive screen
            // change the database without this ViewModel involved. Adopting
            // every emission keeps a resumed editor in sync (an archived or
            // deleted note clears it at once). Own saves re-emit the same
            // note id, which adopt() ignores, so typing is never disturbed.
            launch {
                store.activeNote.collect { note ->
                    adopt(note)
                    if (firstNote) {
                        firstNote = false
                        // The user-visible end of the first read: the startup
                        // timings in Diagnostics hang off this mark.
                        startupTrace.mark("note:first")
                        noteLoaded.complete(Unit)
                    }
                }
            }
            // DataStore/Room first emissions are the stored truth (the
            // StateFlow defaults above are only a pre-load stand-in). One
            // collector for all three: three separate first() reads would
            // each subscribe to the same DataStore flow.
            combine(store.textSize, store.fontFamily, store.lineSpacing) { _, _, _ -> Unit }.first()
            startupTrace.mark("editor:prefs")
            // Never hand the editor an empty field before the stored note is
            // adopted: a save, archive or delete in that window would write
            // the empty text over the real note and lose it.
            noteLoaded.await()
            _ready.value = true
            startupTrace.mark("editor:ready")
            Diagnostics.event(
                "startup",
                "editor ready ${startupTrace.duration("app:create", "editor:ready") ?: "?"}ms " +
                    "(note ${startupTrace.duration("db:open", "note:first") ?: "?"}ms, " +
                    "prefs ${startupTrace.duration("note:first", "editor:prefs") ?: "?"}ms)",
            )
        }
    }

    fun onTextChange(value: String) {
        // Absolute character backstop only. Per-size limits are enforced by
        // the editor for new keystrokes; capping here to the current size
        // would truncate loaded notes while the text-size preference is
        // still resolving (default medium vs stored small) and destroy data.
        // Loaded content is always adopted whole — see adopt().
        val capped = value.take(MAX_LENGTH_SMALL)
        if (capped == _text.value) return
        _text.value = capped
        if (capped.isBlank()) unpinIfPinned()
        scheduleSave()
    }

    /**
     * Share-sheet choice: replace the note on screen with the shared text.
     * The note keeps its id (and its pin, if any), so this is an edit of the
     * same note rather than a new one.
     */
    fun replaceActiveText(text: String) {
        if (text.isBlank()) return
        saveJob?.cancel()
        onTextChange(text)
        flushSave()
    }

    /**
     * Share-sheet or notification Edit choice: append the text on a new line.
     * Returns false when the note is full, so the caller can show the limit
     * hint instead of silently adding text past the budget.
     */
    fun appendActiveText(text: String, maxLength: Int): Boolean {
        if (text.isBlank()) return true
        val current = _text.value
        val updated = if (current.isBlank()) text else "$current\n$text"
        if (updated.length > maxLength) return false
        saveJob?.cancel()
        onTextChange(updated)
        flushSave()
        return true
    }

    fun refreshFromDatabase() {
        viewModelScope.launch {
            adopt(store.getActive())
        }
    }

    /**
     * Persist the editor text now. Returns the persist job so callers that
     * must operate on the saved text (archive, shade actions) can [Job.join]
     * it — or use [flushSaveAndAwait] — instead of assuming it landed.
     * Fire-and-forget callers (ON_STOP, focus loss) just ignore the job.
     */
    fun flushSave(): Job {
        saveJob?.cancel()
        val job = viewModelScope.launch {
            persistMutex.withLock { persist() }
        }
        saveJob = job
        return job
    }

    suspend fun flushSaveAndAwait() {
        flushSave().join()
    }

    /**
     * Archives the note on screen. A quick action (the notification, the
     * quick-settings tile, the widget) passes [keepPinned]: the new note
     * takes over the pin of the note it replaces, so the pinned
     * notification never goes dark.
     */
    fun archiveCurrent(keepPinned: Boolean = false): Job {
        saveJob?.cancel()
        return viewModelScope.launch { archiveNow(keepPinned) }
    }

    /**
     * Quick capture from the notification shade: the note on screen is
     * **archived, never deleted**, so nothing the user wrote is thrown away,
     * and the editor starts empty with the cursor in it.
     *
     * An empty note has nothing worth keeping, so its empty row is dropped
     * instead of filling the archive with a blank entry.
     *
     * A pinned note stays pinned: the new note takes its place.
     */
    fun quickCapture(sharedText: String? = null): Job {
        saveJob?.cancel()
        return viewModelScope.launch {
            if (_text.value.isNotBlank()) archiveNow(keepPinned = true) else clearEmptyNote()
            // The system share sheet hands us the selected text once. Put it
            // straight into the new note and persist it before the editor can
            // debounce or be navigated away from.
            if (!sharedText.isNullOrBlank()) {
                onTextChange(sharedText)
                flushSaveAndAwait()
            }
        }
    }

    private suspend fun archiveNow(keepPinned: Boolean = false) {
        val snapshot = _text.value
        val snapshotId = currentNoteId
        val wasPinned = try { store.pinned.first() } catch (_: Exception) { false }
        // The note is replaced by a new one: a pinned note stays pinned, the
        // new note takes over the notification.
        val keepPin = keepPinned && wasPinned
        keepPinnedForNextNote = keepPin
        // Persist-then-archive under one lock: the shade-Archive path
        // and this FAB share the store, so the archive must see the
        // flushed text, never the still-debouncing keystrokes.
        persistMutex.withLock {
            persist()
            store.archiveActive()
        }
        // The archive unpins the note it moved (the next note starts fresh).
        // Put the pin back for a quick action.
        if (keepPin) {
            try { store.setPinned(true) } catch (_: Exception) { }
        }
        currentNoteId = null
        _text.value = ""
        if (snapshot.isNotBlank()) {
            _pendingUndo.value = PendingUndo(
                UndoKind.ARCHIVE, snapshotId, snapshot, wasPinned,
                System.currentTimeMillis()
            )
        }
    }

    private suspend fun clearEmptyNote() {
        val wasPinned = try { store.pinned.first() } catch (_: Exception) { false }
        keepPinnedForNextNote = wasPinned
        persistMutex.withLock { store.deleteActive() }
        if (wasPinned) {
            try { store.setPinned(true) } catch (_: Exception) { }
        }
        currentNoteId = null
        _text.value = ""
    }

    fun deleteCurrent() {
        saveJob?.cancel()
        viewModelScope.launch {
            val snapshot = _text.value
            val wasPinned = try { store.pinned.first() } catch (_: Exception) { false }
            // Hold the mutex (without re-saving) so an in-flight flush
            // can't resurrect the note after the delete lands.
            persistMutex.withLock { store.deleteActive() }
            currentNoteId = null
            _text.value = ""
            if (snapshot.isNotBlank()) {
                _pendingUndo.value = PendingUndo(
                    UndoKind.DELETE, null, snapshot, wasPinned,
                    System.currentTimeMillis()
                )
            }
        }
    }

    /** Adopt the restored row before offering Undo, cancelling stale editor writes. */
    fun onArchiveRestored(undo: ArchiveRestoreUndo?) {
        _pendingUndo.value = null
        saveJob?.cancel()
        viewModelScope.launch {
            persistMutex.withLock {
                val active = store.getActive()
                adopt(active)
                if (undo != null && active?.id == undo.restoredNoteId) {
                    _pendingUndo.value = PendingUndo(
                        if (undo.replaced) UndoKind.REPLACE else UndoKind.SWAP,
                        active.id, active.content, false, undo.createdAtMs, undo
                    )
                }
            }
        }
    }

    fun undoPending() {
        val pending = _pendingUndo.value ?: return
        _pendingUndo.value = null
        saveJob?.cancel()
        viewModelScope.launch {
            when (pending.kind) {
                UndoKind.ARCHIVE -> {
                    persistMutex.withLock {
                        // Production store implements both: move the archived
                        // row back instead of duplicating it. Fakes/tests
                        // fall back to re-saving the cached text.
                        val archiveStore = store as? ArchiveStore
                        val restored = if (archiveStore != null && pending.noteId != null) {
                            try { archiveStore.restore(pending.noteId) } catch (_: Exception) { false }
                        } else false
                        if (!restored) {
                            store.saveActive(pending.content)
                            currentNoteId = store.getActive()?.id
                            _text.value = pending.content
                        } else {
                            // Optimistic: show the text at once; the DB flow
                            // re-adopts the same content a moment later.
                            currentNoteId = pending.noteId
                            _text.value = pending.content
                            refreshFromDatabase()
                        }
                        if (pending.wasPinned) {
                            try { store.setPinned(true) } catch (_: Exception) { }
                        }
                    }
                }
                UndoKind.SWAP, UndoKind.REPLACE -> {
                    val undo = pending.archiveRestore ?: return@launch
                    val archiveStore = store as? ArchiveStore ?: return@launch
                    persistMutex.withLock {
                        // A newer active note must never be replaced by a stale Undo.
                        if (store.getActive()?.id != undo.restoredNoteId) return@withLock
                        persist()
                        if (archiveStore.undoRestore(undo)) adopt(store.getActive())
                    }
                }
                UndoKind.DELETE -> {
                    persistMutex.withLock {
                        store.saveActive(pending.content)
                        currentNoteId = store.getActive()?.id
                        _text.value = pending.content
                        if (pending.wasPinned) {
                            try { store.setPinned(true) } catch (_: Exception) { }
                        }
                    }
                }
            }
        }
    }

    fun consumePendingUndo() {
        _pendingUndo.value = null
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(SAVE_DEBOUNCE_MS)
            persistMutex.withLock { persist() }
        }
    }

    private suspend fun persist() {
        val content = _text.value
        // Mark the write before it lands: the Room flow can emit the new row
        // while this call is still returning, and the marker has to be in
        // place before that emission is handled.
        lastKnownContent = content
        store.saveActive(content)
    }

    /**
     * Takes over the stored note.
     *
     * The row can change under us: the notification's inline reply writes to
     * the database while the app sits in the background, and the archive
     * screen can restore a note while this ViewModel is alive. A row that
     * changed its content without changing its id is an outside edit and has
     * to reach the editor - the old "same id means nothing changed" rule
     * silently dropped those edits, so the notification showed the addition
     * while the app kept showing the old text.
     */
    private fun adopt(note: Note?) {
        val content = note?.content.orEmpty()
        val id = note?.id
        val updatedAt = note?.updatedAt ?: 0L
        if (id == null) {
            // The row is gone: the note was archived or deleted. When this
            // ViewModel did it, the editor was already cleared and the
            // repository already dropped the pin, so there is nothing left
            // to adopt - and touching the pin here would race an outside
            // writer that puts a new note (and its pin) in place.
            if (currentNoteId == null) return
            // Another writer removed the note: the editor follows.
            saveJob?.cancel()
            currentNoteId = null
            lastKnownContent = content
            lastUpdatedAt = updatedAt
            _text.value = content
            return
        }
        if (id == currentNoteId) {
            // An older snapshot of our own write: the flow delivered it
            // after a newer row. It must not replace what is on screen.
            if (updatedAt < lastUpdatedAt) return
            // The row still holds what we last wrote or read: our own echo,
            // or a re-emission of the same row after an unrelated change.
            if (content == lastKnownContent) {
                lastUpdatedAt = updatedAt
                return
            }
            // Already on screen: only the marker has to move.
            if (content == _text.value) {
                lastKnownContent = content
                lastUpdatedAt = updatedAt
                return
            }
            // Somebody else changed the note under us. Keystrokes that are
            // still unsaved are kept and the other writer's addition is
            // carried over, so a reply is never dropped by a half-typed word.
            val base = lastKnownContent
            val local = _text.value
            val merged = if (base.isNotEmpty() && content.startsWith(base) && local.startsWith(base)) {
                local + content.substring(base.length)
            } else content
            saveJob?.cancel()
            lastKnownContent = content
            lastUpdatedAt = updatedAt
            _text.value = merged
            // The merged text is not what the other writer stored, so it has
            // to be written back.
            if (merged != content) scheduleSave()
            return
        }
        // A different row: the note was archived, replaced, restored, or a
        // new one was created (the notification's New note reply).
        saveJob?.cancel()
        currentNoteId = id
        lastKnownContent = content
        lastUpdatedAt = updatedAt
        // Never truncate here: a note saved under a smaller font holds more
        // characters than a larger font allows, and must survive relaunch
        // unchanged regardless of the current text-size setting.
        _text.value = content
        if (content.isBlank()) {
            if (keepPinnedForNextNote) {
                // A quick action put a new note in the place of the pinned
                // one: the new note takes the pin, so the notification comes
                // back as soon as there is something to show.
                keepPinnedForNextNote = false
            } else {
                // The row is still there but empty: the note was emptied, so
                // the pin goes with it. A row that vanished was archived or
                // deleted, and both of those already drop the pin in the
                // repository - touching it here would race an outside
                // writer that puts a new note, and its pin, in place.
                unpinIfPinned()
            }
        } else {
            keepPinnedForNextNote = false
        }
    }

    // Clearing the main note manually unpins it, same as archiving or
    // deleting: a blank note shows no notification, and the next note must
    // not inherit the pinned state. Nothing ever re-pins automatically —
    // only the pin button sets pinned to true (see togglePinned).
    private fun unpinIfPinned() {
        viewModelScope.launch {
            if (store.pinned.first()) store.setPinned(false)
        }
    }

    companion object {
        private const val SAVE_DEBOUNCE_MS = 500L

        // Undo window: matches the snackbar's Short duration. A bar that
        // never resolves (e.g. cancelled by navigating away) goes stale
        // instead of resurrecting on return.
        const val UNDO_WINDOW_MS = 4_000L

        // Note capacity per text size, enforced in the editor for new
        // input: a character cap (maxLength) plus an exact visual-line
        // guard — so the note holds as many characters as visibly fit its
        // fixed card. Smaller font fits more. The ViewModel backstop above
        // stays at the absolute max so stored notes are never truncated.
        const val MAX_LENGTH_SMALL = MAX_NOTE_LENGTH
        const val MAX_LENGTH_MEDIUM = 600
        const val MAX_LENGTH_LARGE = 400

        const val MAX_LINES_SMALL = 10
        const val MAX_LINES_MEDIUM = 7
        const val MAX_LINES_LARGE = 5

        fun maxLengthForTextSize(key: String): Int = when (key) {
            SIZE_SMALL -> MAX_LENGTH_SMALL
            SIZE_LARGE -> MAX_LENGTH_LARGE
            else -> MAX_LENGTH_MEDIUM
        }

        fun maxLinesForTextSize(key: String): Int = when (key) {
            SIZE_SMALL -> MAX_LINES_SMALL
            SIZE_LARGE -> MAX_LINES_LARGE
            else -> MAX_LINES_MEDIUM
        }

        fun factory(store: NoteStore) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                NoteViewModel(store) as T
        }
    }
}
