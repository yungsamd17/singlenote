package com.yungsamd17.singlenote

import com.yungsamd17.singlenote.data.ArchiveRestoreUndo
import com.yungsamd17.singlenote.data.ArchiveStore
import com.yungsamd17.singlenote.data.Note
import com.yungsamd17.singlenote.ui.ArchiveEvent
import com.yungsamd17.singlenote.ui.ArchiveViewModel
import com.yungsamd17.singlenote.ui.ImportResult
import com.yungsamd17.singlenote.ui.ArchiveGroup
import com.yungsamd17.singlenote.ui.archiveGroupFor
import com.yungsamd17.singlenote.ui.archiveSearchAvailable
import com.yungsamd17.singlenote.ui.archiveSortTimestamp
import com.yungsamd17.singlenote.ui.archivedCardPreview
import com.yungsamd17.singlenote.ui.filterArchivedNotes
import com.yungsamd17.singlenote.ui.groupedArchivedNotes
import com.yungsamd17.singlenote.ui.searchMatchRanges
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Covers ArchiveViewModel restore conflict, swap/replace and clear paths
 * against a fake [ArchiveStore].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ArchiveViewModelTest {

    private class FakeArchiveStore : ArchiveStore {
        override val archivedNotes = MutableStateFlow<List<Note>>(emptyList())
        var active: Note? = null
        var swappedWith: Long? = null
        var replacedWith: Long? = null
        var cleared = false
        var onDelete: (suspend (Long) -> Unit)? = null

        override suspend fun getActiveNote(): Note? = active

        override suspend fun restore(noteId: Long): Boolean {
            if (active != null) return false
            val note = archivedNotes.value.find { it.id == noteId } ?: return false
            active = note.copy(state = Note.STATE_ACTIVE, activeSlot = Note.ACTIVE_SLOT)
            archivedNotes.value = archivedNotes.value.filterNot { it.id == noteId }
            return true
        }

        override suspend fun deleteArchived(noteId: Long) {
            onDelete?.invoke(noteId)
            archivedNotes.value = archivedNotes.value.filterNot { it.id == noteId }
        }

        override suspend fun hasActiveNote(): Boolean = active != null

        override suspend fun swapWithActive(noteId: Long) {
            swappedWith = noteId
            val current = active ?: return
            val archived = archivedNotes.value.find { it.id == noteId } ?: return
            active = archived.copy(state = Note.STATE_ACTIVE, activeSlot = Note.ACTIVE_SLOT)
            archivedNotes.value = archivedNotes.value.map {
                if (it.id == noteId) current.copy(state = Note.STATE_ARCHIVED, activeSlot = null) else it
            }
        }

        override suspend fun replaceActive(noteId: Long) {
            replacedWith = noteId
            val archived = archivedNotes.value.find { it.id == noteId } ?: return
            active = archived.copy(state = Note.STATE_ACTIVE, activeSlot = Note.ACTIVE_SLOT)
            archivedNotes.value = archivedNotes.value.filterNot { it.id == noteId }
        }

        override suspend fun restoreWithUndo(noteId: Long, replace: Boolean): ArchiveRestoreUndo? {
            val previous = active ?: return null
            if (archivedNotes.value.none { it.id == noteId }) return null
            if (replace) replaceActive(noteId) else swapWithActive(noteId)
            return ArchiveRestoreUndo(noteId, previous, replace)
        }

        override suspend fun undoRestore(undo: ArchiveRestoreUndo): Boolean {
            val incoming = active?.takeIf { it.id == undo.restoredNoteId } ?: return false
            archivedNotes.value = archivedNotes.value.filterNot { it.id == undo.previousActive.id } +
                incoming.copy(state = Note.STATE_ARCHIVED, activeSlot = null)
            active = undo.previousActive
            return true
        }

        override suspend fun importArchived(notes: List<Note>) { notes.forEach { archivedNotes.value = archivedNotes.value + it } }

        override suspend fun clearArchived() {
            cleared = true
            archivedNotes.value = emptyList()
        }
    }

    /** A store whose first Room snapshot can be delayed, like a cold start. */
    private class DeferredArchiveStore : ArchiveStore {
        private val flow = MutableSharedFlow<List<Note>>()
        override val archivedNotes: Flow<List<Note>> = flow
        suspend fun emit(notes: List<Note>) = flow.emit(notes)
        override suspend fun getActiveNote(): Note? = null
        override suspend fun restore(noteId: Long): Boolean = false
        override suspend fun deleteArchived(noteId: Long) = Unit
        override suspend fun hasActiveNote(): Boolean = false
        override suspend fun swapWithActive(noteId: Long) = Unit
        override suspend fun replaceActive(noteId: Long) = Unit
        override suspend fun clearArchived() = Unit
        override suspend fun importArchived(notes: List<Note>) = Unit
        override suspend fun restoreWithUndo(noteId: Long, replace: Boolean): ArchiveRestoreUndo? = null
        override suspend fun undoRestore(undo: ArchiveRestoreUndo): Boolean = false
    }

    private fun archived(id: Long, content: String) =
        Note(id = id, content = content, createdAt = 0, updatedAt = 0, state = Note.STATE_ARCHIVED)

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.installMain() {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
    }

    private fun TestScope.collectEvents(vm: ArchiveViewModel): MutableList<ArchiveEvent> {
        val received = mutableListOf<ArchiveEvent>()
        backgroundScope.launch { vm.events.collect { received += it } }
        return received
    }

    @Test
    fun importArchivedSkipsDuplicatesAndReportsCounts() = runTest {
        installMain()
        val existing = archived(1, "same")
        val store = FakeArchiveStore().apply { archivedNotes.value = listOf(existing) }
        val vm = ArchiveViewModel(store)

        val result = vm.importArchived(listOf(existing.copy(id = 0L), archived(2, "fresh")))

        assertEquals(ImportResult(added = 1, skipped = 1), result)
        assertEquals(listOf(existing, archived(2, "fresh")), store.archivedNotes.value)
    }

    @Test
    fun textImportSkipsByContentEvenWhenTimestampsDiffer() = runTest {
        installMain()
        val existing = archived(1, "same").copy(createdAt = 5L)
        val store = FakeArchiveStore().apply { archivedNotes.value = listOf(existing) }
        val vm = ArchiveViewModel(store)

        val result = vm.importArchived(
            listOf(archived(0, "same").copy(createdAt = 99L)),
            matchContentOnly = true,
        )

        assertEquals(ImportResult(added = 0, skipped = 1), result)
        assertEquals(listOf(existing), store.archivedNotes.value)
    }

    @Test
    fun loadedIsFalseUntilRoomProducesItsFirstSnapshot() = runTest {
        installMain()
        val store = DeferredArchiveStore()
        val vm = ArchiveViewModel(store)
        val observed = mutableListOf<Boolean>()
        val noteLists = mutableListOf<List<Note>>()
        backgroundScope.launch { vm.loaded.collect { observed += it } }
        backgroundScope.launch { vm.notes.collect { noteLists += it } }
        runCurrent()
        assertEquals(listOf(false), observed)
        assertTrue(noteLists.single().isEmpty())

        store.emit(listOf(archived(1, "one")))
        runCurrent()
        assertEquals(listOf(false, true), observed)
        assertEquals(1, noteLists.last().size)
    }

    @Test
    fun deletingTwoNotesQuicklyKeepsBothHiddenAndDeletesBoth() = runTest {
        installMain()
        val first = archived(1, "first")
        val second = archived(2, "second")
        val store = FakeArchiveStore().apply { archivedNotes.value = listOf(first, second) }
        val vm = ArchiveViewModel(store)
        vm.deleteWithUndo(first)
        runCurrent()
        vm.deleteWithUndo(second)
        runCurrent()
        assertEquals(setOf(1L, 2L), vm.pendingDeleteIds.value)
        advanceTimeBy(ArchiveViewModel.UNDO_WINDOW_MS + 1)
        runCurrent()
        assertTrue(store.archivedNotes.value.isEmpty())
        assertTrue(vm.pendingDeleteIds.value.isEmpty())
    }

    @Test
    fun startingANewClearKeepsItsPendingSnapshotWhenTheOldJobIsCancelled() = runTest {
        installMain()
        val first = archived(1, "first")
        val second = archived(2, "second")
        val release = CompletableDeferred<Unit>()
        val store = FakeArchiveStore().apply {
            archivedNotes.value = listOf(first, second)
            onDelete = { id -> if (id == 1L) release.await() }
        }
        val vm = ArchiveViewModel(store)

        vm.clearWithUndo(listOf(first))
        advanceTimeBy(ArchiveViewModel.UNDO_WINDOW_MS + 1)
        runCurrent()
        // The first clear is now suspended inside deleteArchived; replacing it
        // must cancel that job without its cleanup wiping the new snapshot.
        vm.clearWithUndo(listOf(second))
        runCurrent()
        assertEquals(listOf(second), vm.pendingClear.value)

        release.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf(first), store.archivedNotes.value)
        assertNull(vm.pendingClear.value)
    }

    @Test
    fun undoLatestDeletionDoesNotCancelEarlierDeletion() = runTest {
        installMain()
        val first = archived(1, "first")
        val second = archived(2, "second")
        val store = FakeArchiveStore().apply { archivedNotes.value = listOf(first, second) }
        val vm = ArchiveViewModel(store)
        vm.deleteWithUndo(first)
        runCurrent()
        vm.deleteWithUndo(second)
        runCurrent()
        vm.undoDelete()
        assertEquals(setOf(1L), vm.pendingDeleteIds.value)
        advanceTimeBy(ArchiveViewModel.UNDO_WINDOW_MS + 1)
        runCurrent()
        assertEquals(listOf(second), store.archivedNotes.value)
    }

    @Test
    fun restore_withoutActiveNote_emitsRestored() = runTest {
        installMain()
        val store = FakeArchiveStore().apply {
            archivedNotes.value = listOf(archived(1, "old"))
        }
        val vm = ArchiveViewModel(store)
        val received = collectEvents(vm)

        vm.restore(archived(1, "old"))
        advanceUntilIdle()

        assertEquals(listOf(ArchiveEvent.Restored), received)
        assertEquals("old", store.active?.content)
        assertNull(vm.restoreConflict)
    }

    @Test
    fun restore_withActiveNote_setsConflictWithoutEvent() = runTest {
        installMain()
        val note = archived(1, "old")
        val store = FakeArchiveStore().apply {
            active = Note(id = 2, content = "current", createdAt = 0, updatedAt = 0)
            archivedNotes.value = listOf(note)
        }
        val vm = ArchiveViewModel(store)
        val received = collectEvents(vm)

        vm.restore(note)
        advanceUntilIdle()

        assertEquals(note, vm.restoreConflict)
        // The dialog snippets both notes, so the active one rides along.
        assertEquals("current", vm.restoreConflictActiveNote?.content)
        assertTrue(received.isEmpty())
        assertEquals("current", store.active?.content)
    }

    @Test
    fun swap_clearsConflictSwapsStatesAndEmitsRestored() = runTest(UnconfinedTestDispatcher()) {
        // Unconfined Main + background: two sequential ViewModel actions
        // (restore-conflict, then swap) lose the second Channel event under
        // StandardTestDispatcher even with early subscription — the second
        // advance never resumes the collector. Unconfined runs sends and
        // collects eagerly, so no advance juggling is needed (advances kept
        // as harmless no-ops for symmetry with the other tests).
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val note = archived(1, "old")
        val store = FakeArchiveStore().apply {
            active = Note(id = 2, content = "current", createdAt = 0, updatedAt = 0)
            archivedNotes.value = listOf(note)
        }
        val vm = ArchiveViewModel(store)
        // Subscribe before any action: subscribing late (after restore)
        // races the Channel event and flakes under StandardTestDispatcher.
        val received = collectEvents(vm)

        vm.restore(note)
        advanceUntilIdle()
        // Conflict path emits nothing.
        assertTrue(received.isEmpty())

        vm.swap(note)
        advanceUntilIdle()

        val undo = vm.takeRestoreUndo()
        assertEquals(2L, undo?.previousActive?.id)
        assertEquals(false, undo?.replaced)
        assertNull(vm.takeRestoreUndo())
        assertEquals(1L, store.swappedWith)
        assertEquals("old", store.active?.content)
        assertEquals(listOf(2L), store.archivedNotes.value.map { it.id })
        assertNull(vm.restoreConflict)
        assertEquals(listOf(ArchiveEvent.Restored), received)
    }

    @Test
    fun replace_clearsConflictReplacesActiveAndEmitsRestored() = runTest(UnconfinedTestDispatcher()) {
        // Same two-action Channel race as swap above: Unconfined dispatches
        // eagerly so the replace event can't be lost between advances.
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val note = archived(1, "old")
        val store = FakeArchiveStore().apply {
            active = Note(id = 2, content = "current", createdAt = 0, updatedAt = 0)
            archivedNotes.value = listOf(note)
        }
        val vm = ArchiveViewModel(store)
        // Subscribe before any action: subscribing late (after restore)
        // races the Channel event and flakes under StandardTestDispatcher.
        val received = collectEvents(vm)

        vm.restore(note)
        advanceUntilIdle()
        // Conflict path emits nothing.
        assertTrue(received.isEmpty())

        vm.replace(note)
        advanceUntilIdle()

        assertEquals(true, vm.takeRestoreUndo()?.replaced)
        assertNull(vm.takeRestoreUndo())
        assertEquals(1L, store.replacedWith)
        assertEquals("old", store.active?.content)
        assertTrue(store.archivedNotes.value.isEmpty())
        assertNull(vm.restoreConflict)
        assertEquals(listOf(ArchiveEvent.Restored), received)
    }

    @Test
    fun dismissRestoreConflict_clearsWithoutStoreCall() = runTest {
        installMain()
        val note = archived(1, "old")
        val store = FakeArchiveStore().apply {
            active = Note(id = 2, content = "current", createdAt = 0, updatedAt = 0)
            archivedNotes.value = listOf(note)
        }
        val vm = ArchiveViewModel(store)
        val received = collectEvents(vm)

        vm.restore(note)
        advanceUntilIdle()
        vm.dismissRestoreConflict()
        advanceUntilIdle()

        assertNull(vm.restoreConflict)
        assertNull(store.swappedWith)
        assertNull(store.replacedWith)
        assertTrue(received.isEmpty())
    }

    @Test
    fun delete_removesNoteWithoutEvent() = runTest {
        installMain()
        val note = archived(1, "old")
        val store = FakeArchiveStore().apply {
            archivedNotes.value = listOf(note)
        }
        val vm = ArchiveViewModel(store)
        val received = collectEvents(vm)

        vm.delete(note)
        advanceUntilIdle()

        assertTrue(store.archivedNotes.value.isEmpty())
        assertTrue(received.isEmpty())
    }

    @Test
    fun clearArchive_clearsAndEmitsCleared() = runTest {
        installMain()
        val store = FakeArchiveStore().apply {
            archivedNotes.value = listOf(archived(1, "a"), archived(2, "b"))
        }
        val vm = ArchiveViewModel(store)
        val received = collectEvents(vm)

        vm.clearArchive()
        advanceUntilIdle()

        assertTrue(store.cleared)
        assertTrue(store.archivedNotes.value.isEmpty())
        assertEquals(listOf(ArchiveEvent.Cleared), received)
    }

    // ------------------------------------------------------------- search ---

    @Test
    fun setQuery_updatesTheRawQueryImmediately() = runTest {
        installMain()
        val vm = ArchiveViewModel(FakeArchiveStore())

        vm.setQuery("rent")

        assertEquals("rent", vm.query.value)
        vm.setQuery("")
        assertEquals("", vm.query.value)
    }

    @Test
    fun searchQuery_publishesOnlyAfterTheDebounceWindow() = runTest {
        installMain()
        val vm = ArchiveViewModel(FakeArchiveStore())
        val seen = mutableListOf<String>()
        backgroundScope.launch { vm.searchQuery.collect { seen += it } }
        runCurrent()

        vm.setQuery("a")
        advanceTimeBy(ArchiveViewModel.SEARCH_DEBOUNCE_MS - 10)
        runCurrent()
        assertTrue("still debouncing, saw $seen", seen.none { it == "a" })

        advanceTimeBy(20)
        runCurrent()
        assertEquals("a", seen.last())
    }

    @Test
    fun searchQuery_keepsOnlyTheLastValueOfAFastBurst() = runTest {
        installMain()
        val vm = ArchiveViewModel(FakeArchiveStore())
        val seen = mutableListOf<String>()
        backgroundScope.launch { vm.searchQuery.collect { seen += it } }
        runCurrent()

        vm.setQuery("a")
        advanceTimeBy(50)
        runCurrent()
        vm.setQuery("ab")
        advanceTimeBy(50)
        runCurrent()
        vm.setQuery("abc")
        advanceTimeBy(ArchiveViewModel.SEARCH_DEBOUNCE_MS + 1)
        runCurrent()

        // The initial value, then one publish for the whole burst.
        assertEquals(listOf("", "abc"), seen)
    }

    @Test
    fun filterArchivedNotes_matchesCaseInsensitivelyAndTrimsTheQuery() {
        val notes = listOf(
            archived(1, "Buy Milk"),
            archived(2, "call the plumber"),
            archived(3, "milk and eggs"),
        )

        assertEquals(
            listOf(1L, 3L),
            filterArchivedNotes(notes, "  MILK ").map { it.id },
        )
    }

    @Test
    fun filterArchivedNotes_blankQueryReturnsTheListUnchanged() {
        val notes = listOf(archived(1, "one"), archived(2, "two"))

        assertEquals(notes, filterArchivedNotes(notes, ""))
        assertEquals(notes, filterArchivedNotes(notes, "   "))
    }

    @Test
    fun filterArchivedNotes_keepsTheInputOrderWhenNothingMatches() {
        val notes = listOf(archived(1, "alpha"), archived(2, "beta"))

        assertEquals(emptyList<Note>(), filterArchivedNotes(notes, "gamma"))
    }

    @Test
    fun filterArchivedNotes_matchesWithoutDiacritics() {
        val notes = listOf(
            archived(1, "Meet at the Café"),
            archived(2, "resume tips"),
            archived(3, "plain"),
        )

        assertEquals(listOf(1L), filterArchivedNotes(notes, "cafe").map { it.id })
        assertEquals(listOf(1L), filterArchivedNotes(notes, "CAFÉ").map { it.id })
        assertEquals(listOf(2L), filterArchivedNotes(notes, "résumé").map { it.id })
    }

    @Test
    fun searchMatchRanges_mapBackToTheOriginalText() {
        // "cafe" matches "Café": four original characters, accent included.
        assertEquals(listOf(12..15), searchMatchRanges("Meet at the Café", "cafe"))
        assertEquals(listOf(0..3, 5..8), searchMatchRanges("milk Milk", "MILK"))
        // "strasse" matches "Straße", ß expanding to the "ss" pair.
        assertEquals(listOf(6..11), searchMatchRanges("große Straße", "strasse"))
        assertEquals(emptyList<IntRange>(), searchMatchRanges("nothing here", "absent"))
        assertEquals(emptyList<IntRange>(), searchMatchRanges("anything", "  "))
    }

    @Test
    fun archiveGroups_splitByCalendarDay() {
        val day = 86_400_000L
        // Anchor at local noon so the offsets stay on the intended days in
        // any timezone the test runner uses.
        val zone = java.time.ZoneId.systemDefault()
        val noon = java.time.LocalDate.of(2026, 6, 15).atTime(12, 0)
            .atZone(zone).toInstant().toEpochMilli()

        assertEquals(ArchiveGroup.TODAY, archiveGroupFor(noon, noon))
        assertEquals(ArchiveGroup.TODAY, archiveGroupFor(noon + day, noon))
        assertEquals(ArchiveGroup.YESTERDAY, archiveGroupFor(noon - day, noon))
        assertEquals(ArchiveGroup.THIS_WEEK, archiveGroupFor(noon - 2 * day, noon))
        assertEquals(ArchiveGroup.THIS_WEEK, archiveGroupFor(noon - 6 * day, noon))
        assertEquals(ArchiveGroup.EARLIER, archiveGroupFor(noon - 7 * day, noon))
        assertEquals(ArchiveGroup.EARLIER, archiveGroupFor(noon - 90 * day, noon))
    }

    @Test
    fun groupedArchivedNotes_keepsTheSortedOrderAndOmitsEmptyGroups() {
        val day = 86_400_000L
        val zone = java.time.ZoneId.systemDefault()
        val noon = java.time.LocalDate.of(2026, 6, 15).atTime(12, 0)
            .atZone(zone).toInstant().toEpochMilli()
        fun at(id: Long, daysAgo: Long) =
            archived(id, "note $id").copy(updatedAt = noon - daysAgo * day, archivedAt = noon - daysAgo * day)

        val grouped = groupedArchivedNotes(
            listOf(at(1, 0), at(2, 0), at(3, 30), at(4, 1)),
            timestampOf = { it.archivedAt ?: it.updatedAt },
            now = noon,
        )

        assertEquals(
            listOf(ArchiveGroup.TODAY, ArchiveGroup.EARLIER, ArchiveGroup.YESTERDAY),
            grouped.map { it.first },
        )
        assertEquals(listOf(1L, 2L), grouped[0].second.map { it.id })
        assertEquals(listOf(3L), grouped[1].second.map { it.id })

        // Oldest-first stays oldest-first: Earlier leads instead of Today.
        val ascending = groupedArchivedNotes(
            listOf(at(3, 30), at(1, 0)),
            timestampOf = { it.archivedAt ?: it.updatedAt },
            now = noon,
        )
        assertEquals(listOf(ArchiveGroup.EARLIER, ArchiveGroup.TODAY), ascending.map { it.first })

        assertEquals(
            noon - 5 * day,
            archiveSortTimestamp(archived(1, "x").copy(editedAt = noon - 5 * day, archivedAt = noon, updatedAt = noon), "changed"),
        )
        assertEquals(
            noon,
            archiveSortTimestamp(archived(1, "x").copy(editedAt = noon - 5 * day, archivedAt = noon, updatedAt = noon), "archived"),
        )
    }

    @Test
    fun archivedCardPreview_splitsTheFirstLineFromTheBody() {
        assertEquals(
            com.yungsamd17.singlenote.ui.ArchivedCardPreview("Buy milk", "and eggs\nbefore noon"),
            archivedCardPreview("\n\nBuy milk\nand eggs\nbefore noon\n"),
        )
        assertEquals(
            com.yungsamd17.singlenote.ui.ArchivedCardPreview("only line", ""),
            archivedCardPreview("only line"),
        )
        assertEquals(
            com.yungsamd17.singlenote.ui.ArchivedCardPreview("", ""),
            archivedCardPreview("  \n\n "),
        )
    }

    @Test
    fun theSearchButtonOnlyAppearsWithMoreThanOneNote() {
        // With no note or a single note there is nothing to filter, so the app
        // bar leaves the search action out.
        assertFalse(archiveSearchAvailable(0))
        assertFalse(archiveSearchAvailable(1))
        assertTrue(archiveSearchAvailable(2))
        assertTrue(archiveSearchAvailable(25))
    }
}
