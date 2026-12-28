package com.yungsamd17.singlenote.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yungsamd17.singlenote.data.ArchiveRestoreUndo
import com.yungsamd17.singlenote.data.ArchiveStore
import com.yungsamd17.singlenote.data.Note
import com.yungsamd17.singlenote.util.filterDuplicateNotes
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.coroutines.coroutineContext

sealed interface ArchiveEvent {
    data object Restored : ArchiveEvent
    data object Cleared : ArchiveEvent
}

/** Counts from the last import, including notes skipped as duplicates. */
data class ImportResult(val added: Int, val skipped: Int)

class ArchiveViewModel(private val archiveStore: ArchiveStore) : ViewModel() {

    val notes: StateFlow<List<Note>> = archiveStore.archivedNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * True once Room has produced its first snapshot. Until then the initial
     * empty list in [notes] is not a real empty archive — most visibly on a
     * cold start through the Archive launcher shortcut, where the screen is
     * the first thing the user sees.
     */
    val loaded: StateFlow<Boolean> = archiveStore.archivedNotes
        .map { true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _events = Channel<ArchiveEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /**
     * Raw text of the archive search field. Kept here (not in the screen) so
     * it survives rotation and process recreation of the composable.
     */
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    /**
     * Debounced copy of [query] used to filter the list. The archive already
     * lives in memory, so filtering is cheap — the debounce only avoids
     * re-sorting and recomposing the list on every keystroke of a long word.
     */
    val searchQuery: StateFlow<String> = _query
        .debounce(SEARCH_DEBOUNCE_MS)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    fun setQuery(value: String) {
        _query.value = value
    }

    var restoreConflict by mutableStateOf<Note?>(null)
        private set

    /** The active note behind [restoreConflict], loaded so the dialog can snippet it. */
    var restoreConflictActiveNote by mutableStateOf<Note?>(null)
        private set

    private var restoredUndo: ArchiveRestoreUndo? = null

    fun takeRestoreUndo(): ArchiveRestoreUndo? = restoredUndo.also { restoredUndo = null }

    fun restore(note: Note) {
        viewModelScope.launch {
            if (archiveStore.restore(note.id)) {
                restoredUndo = null
                _events.send(ArchiveEvent.Restored)
            } else if (archiveStore.hasActiveNote()) {
                // Load the active note first so the dialog never paints a
                // snippet placeholder for a frame before replacing it.
                restoreConflictActiveNote = archiveStore.getActiveNote()
                restoreConflict = note
            }
        }
    }

    fun swap(note: Note) {
        viewModelScope.launch {
            restoredUndo = archiveStore.restoreWithUndo(note.id, replace = false) ?: return@launch
            restoreConflict = null
            restoreConflictActiveNote = null
            _events.send(ArchiveEvent.Restored)
        }
    }

    fun replace(note: Note) {
        viewModelScope.launch {
            restoredUndo = archiveStore.restoreWithUndo(note.id, replace = true) ?: return@launch
            restoreConflict = null
            restoreConflictActiveNote = null
            _events.send(ArchiveEvent.Restored)
        }
    }

    fun dismissRestoreConflict() {
        restoreConflict = null
        restoreConflictActiveNote = null
    }

    fun delete(note: Note) {
        viewModelScope.launch { archiveStore.deleteArchived(note.id) }
    }

    /**
     * Skips notes already stored (and duplicates inside the file) before
     * writing. Text backups have no timestamps, so they match on content only.
     */
    suspend fun importArchived(notes: List<Note>, matchContentOnly: Boolean = false): ImportResult {
        val filtered = filterDuplicateNotes(notes, archiveStore.archivedNotes.first(), matchContentOnly)
        archiveStore.importArchived(filtered.accepted)
        return ImportResult(filtered.accepted.size, filtered.skipped)
    }

    fun clearArchive() {
        viewModelScope.launch {
            archiveStore.clearArchived()
            _events.send(ArchiveEvent.Cleared)
        }
    }

    // Undo-aware variants: the destructive write is delayed by the Undo
    // window. State lives here so rotation re-shows the bar instead of
    // losing the chance. Deleting only the captured ids avoids removing
    // notes archived during the window.
    private val _pendingDelete = MutableStateFlow<Note?>(null)
    val pendingDelete: StateFlow<Note?> = _pendingDelete.asStateFlow()
    private val _pendingDeleteIds = MutableStateFlow<Set<Long>>(emptySet())
    val pendingDeleteIds: StateFlow<Set<Long>> = _pendingDeleteIds.asStateFlow()
    private val deleteJobs = mutableMapOf<Long, Job>()

    private val _pendingClear = MutableStateFlow<List<Note>?>(null)
    val pendingClear: StateFlow<List<Note>?> = _pendingClear.asStateFlow()
    private var clearJob: Job? = null

    fun deleteWithUndo(note: Note) {
        if (note.id in _pendingDeleteIds.value) return
        _pendingDeleteIds.value = _pendingDeleteIds.value + note.id
        _pendingDelete.value = note
        deleteJobs[note.id] = viewModelScope.launch {
            delay(UNDO_WINDOW_MS)
            try {
                archiveStore.deleteArchived(note.id)
                // Keep the row hidden until the database flow reflects the deletion.
                archiveStore.archivedNotes.first { notes -> notes.none { it.id == note.id } }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) { }
            _pendingDeleteIds.value = _pendingDeleteIds.value - note.id
            if (_pendingDelete.value?.id == note.id) _pendingDelete.value = null
            deleteJobs.remove(note.id)
        }
    }

    fun undoDelete() {
        val note = _pendingDelete.value ?: return
        deleteJobs.remove(note.id)?.cancel()
        _pendingDeleteIds.value = _pendingDeleteIds.value - note.id
        _pendingDelete.value = null
    }

    fun clearWithUndo(snapshot: List<Note>) {
        if (snapshot.isEmpty()) return
        clearJob?.cancel()
        _pendingClear.value = snapshot.toList()
        val job = viewModelScope.launch {
            delay(UNDO_WINDOW_MS)
            snapshot.forEach { note ->
                try {
                    archiveStore.deleteArchived(note.id)
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) { }
            }
            // A newer clear (or an Undo) owns the pending state now; the
            // cancelled earlier job must not wipe it.
            if (clearJob === coroutineContext[Job]) {
                _pendingClear.value = null
                clearJob = null
            }
        }
        clearJob = job
    }

    fun undoClear() {
        clearJob?.cancel()
        clearJob = null
        _pendingClear.value = null
    }

    companion object {
        // Matches SnackbarDuration.Short so the bar and the commit stay aligned.
        const val UNDO_WINDOW_MS = 4_000L

        // Long enough to swallow a burst of keystrokes, short enough that the
        // filtered list still feels live.
        const val SEARCH_DEBOUNCE_MS = 150L

        fun factory(archiveStore: ArchiveStore) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ArchiveViewModel(archiveStore) as T
        }
    }
}

/**
 * Case-insensitive, diacritic-insensitive substring match over the note text.
 *
 * Search runs over the archive the screen already holds instead of querying
 * Room: the list is small, it is already loaded for sorting, and this keeps
 * the schema and the DAO untouched. A blank query returns the list unchanged.
 */
internal fun filterArchivedNotes(notes: List<Note>, query: String): List<Note> {
    if (query.trim().isEmpty()) return notes
    return notes.filter { searchMatchRanges(it.content, query).isNotEmpty() }
}

/**
 * Folds [text] for search: lower-cased with accents removed, so "cafe"
 * matches "Café" and "RESUME" matches "résumé". Letters that do not decompose
 * (ß, æ, ø…) fold to their usual ASCII spelling.
 */
internal fun normalizeForSearch(text: String): String {
    val out = StringBuilder(text.length)
    text.forEachIndexed { _, ch -> appendNormalized(out, null, 0, ch) }
    return out.toString()
}

private fun appendNormalized(out: StringBuilder, indexMap: MutableList<Int>?, originalIndex: Int, ch: Char) {
    val lowered = ch.toString().lowercase(Locale.ROOT)
    val expanded = when (lowered) {
        "ß" -> "ss"
        "æ" -> "ae"
        "œ" -> "oe"
        "ø" -> "o"
        "đ" -> "d"
        "ł" -> "l"
        "þ" -> "th"
        else -> lowered
    }
    for (folded in Normalizer.normalize(expanded, Normalizer.Form.NFD)) {
        // Combining marks are the accents NFD split off: dropping them is
        // what makes the comparison diacritic-insensitive.
        if (folded.category == CharCategory.NON_SPACING_MARK) continue
        out.append(folded)
        indexMap?.add(originalIndex)
    }
}

/**
 * Inclusive ranges in the ORIGINAL [text] where [query] matches under the
 * same folding as [filterArchivedNotes], for highlighting. A range can be
 * wider than the query ("ss" matching "ß") or narrower ("cafe" matching
 * "Café" keeps all four original characters). Empty for a blank query or
 * when nothing matches.
 */
internal fun searchMatchRanges(text: String, query: String): List<IntRange> {
    val needle = normalizeForSearch(query.trim())
    if (needle.isEmpty() || text.isEmpty()) return emptyList()
    val haystack = StringBuilder(text.length)
    val indexMap = mutableListOf<Int>()
    text.forEachIndexed { index, ch -> appendNormalized(haystack, indexMap, index, ch) }
    val folded = haystack.toString()

    val ranges = mutableListOf<IntRange>()
    var from = 0
    while (true) {
        val at = folded.indexOf(needle, from)
        if (at < 0) break
        val start = indexMap[at]
        val end = indexMap[at + needle.length - 1]
        val range = start..end
        // Expansions such as ß -> ss can map two matches onto the same
        // original character; merge anything touching the previous range.
        val last = ranges.lastOrNull()
        if (last != null && range.first <= last.last + 1) {
            ranges[ranges.lastIndex] = last.first..maxOf(last.last, range.last)
        } else {
            ranges.add(range)
        }
        from = at + needle.length
    }
    return ranges
}

/** The timestamp a note sorts and groups by under [sortKey]. */
internal fun archiveSortTimestamp(note: Note, sortKey: String): Long =
    if (sortKey == "archived") {
        note.archivedAt ?: note.updatedAt
    } else {
        note.editedAt ?: note.archivedAt ?: note.updatedAt
    }

enum class ArchiveGroup { TODAY, YESTERDAY, THIS_WEEK, EARLIER }

/**
 * Which date section [timestamp] falls in relative to [now], by calendar
 * day: today, yesterday, the rest of the last seven calendar days, or
 * anything older. Future timestamps count as today.
 */
internal fun archiveGroupFor(timestamp: Long, now: Long): ArchiveGroup {
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val date = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
    val daysAgo = ChronoUnit.DAYS.between(date, today)
    return when {
        daysAgo <= 0L -> ArchiveGroup.TODAY
        daysAgo == 1L -> ArchiveGroup.YESTERDAY
        daysAgo <= 6L -> ArchiveGroup.THIS_WEEK
        else -> ArchiveGroup.EARLIER
    }
}

/**
 * Buckets [notes] into date sections in the order the sections first appear
 * in the (already sorted) list, so grouping never reorders the notes: with
 * "Newest first" Today leads, with "Oldest first" Earlier leads.
 */
internal fun groupedArchivedNotes(
    notes: List<Note>,
    timestampOf: (Note) -> Long,
    now: Long,
): List<Pair<ArchiveGroup, List<Note>>> {
    val buckets = linkedMapOf<ArchiveGroup, MutableList<Note>>()
    for (note in notes) {
        buckets.getOrPut(archiveGroupFor(timestampOf(note), now)) { mutableListOf() }.add(note)
    }
    return buckets.entries.map { (group, groupNotes) -> group to groupNotes.toList() }
}

internal data class ArchivedCardPreview(val firstLine: String, val body: String)

/**
 * Splits [content] into its first non-blank line and everything after it
 * (trimmed). The card shows the first line as its title and up to three
 * lines of the body; the preview sheet shows the full text.
 */
internal fun archivedCardPreview(content: String): ArchivedCardPreview {
    val lines = content.lines()
    val first = lines.indexOfFirst { it.isNotBlank() }
    if (first < 0) return ArchivedCardPreview(firstLine = "", body = "")
    return ArchivedCardPreview(
        firstLine = lines[first].trim(),
        body = lines.drop(first + 1).joinToString("\n").trim(),
    )
}
