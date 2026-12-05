package com.yungsamd17.singlenote

import com.yungsamd17.singlenote.data.Note
import com.yungsamd17.singlenote.data.NoteDao
import com.yungsamd17.singlenote.data.NotePreferences.Companion.ACCENT_DEFAULT
import com.yungsamd17.singlenote.data.NotePreferences.Companion.FONT_DEFAULT
import com.yungsamd17.singlenote.data.NotePreferences.Companion.SIZE_MEDIUM
import com.yungsamd17.singlenote.data.NotePreferences.Companion.THEME_SYSTEM
import com.yungsamd17.singlenote.data.NoteRepository
import com.yungsamd17.singlenote.data.PreferencesStore
import com.yungsamd17.singlenote.ui.NoteViewModel
import com.yungsamd17.singlenote.ui.ArchiveViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Covers NoteRepository write paths, swap/replace semantics and broadcast
 * throttling with an in-memory fake DAO, a fake prefs store and a recording
 * broadcast — no Room, DataStore or framework needed.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NoteRepositoryTest {

    private class FakeDao : NoteDao() {
        private val notes = mutableMapOf<Long, Note>()
        private var nextId = 1L
        private val all = MutableStateFlow<List<Note>>(emptyList())

        private fun emit() {
            all.value = notes.values.sortedByDescending { it.updatedAt }
        }

        fun activeCount(): Int = notes.values.count { it.state == Note.STATE_ACTIVE }

        suspend fun insertArchived(content: String): Long =
            insert(Note(content = content, createdAt = 0, updatedAt = 0, state = Note.STATE_ARCHIVED))

        override fun observeActive(): Flow<Note?> =
            all.map { list -> list.firstOrNull { it.state == Note.STATE_ACTIVE } }

        override suspend fun getActive(): Note? =
            notes.values.filter { it.state == Note.STATE_ACTIVE }.maxByOrNull { it.updatedAt }

        override fun observeArchived(): Flow<List<Note>> =
            all.map { list -> list.filter { it.state == Note.STATE_ARCHIVED } }

        override suspend fun getById(id: Long): Note? = notes[id]

        override suspend fun insert(note: Note): Long {
            val id = if (note.id == 0L) nextId++ else note.id.also { nextId = maxOf(nextId, it + 1) }
            notes[id] = note.copy(id = id)
            emit()
            return id
        }

        override suspend fun update(note: Note) {
            notes[note.id] = note
            emit()
        }

        override suspend fun archive(id: Long) {
            notes[id]?.let { notes[id] = it.copy(state = Note.STATE_ARCHIVED, activeSlot = null, editedAt = if (it.archivedAt == null) null else it.editedAt, archivedAt = System.currentTimeMillis()); emit() }
        }

        override suspend fun restore(id: Long) {
            notes[id]?.let { notes[id] = it.copy(state = Note.STATE_ACTIVE, activeSlot = Note.ACTIVE_SLOT); emit() }
        }

        override suspend fun deleteById(id: Long) {
            notes.remove(id)
            emit()
        }

        override suspend fun deleteArchived() {
            notes.entries.removeAll { it.value.state == Note.STATE_ARCHIVED }
            emit()
        }
    }

    private class FakePrefs : PreferencesStore {
        override val appIcon = MutableStateFlow("default")
        override suspend fun setAppIcon(value: String) { appIcon.value = value }
        override val appFont = MutableStateFlow("system")
        override suspend fun setAppFont(value: String) { appFont.value = value }
        override val amoled = MutableStateFlow(false)
        override suspend fun setAmoled(value: Boolean) { amoled.value = value }
        override val monochrome = MutableStateFlow(false)
        override suspend fun setMonochrome(value: Boolean) { monochrome.value = value }
        override val dynamicColors = MutableStateFlow(false)
        override suspend fun setDynamicColors(value: Boolean) { dynamicColors.value = value }
        override val pinned = MutableStateFlow(false)
        override val notificationsEnabled = MutableStateFlow(true)
        override val lockscreenVisible = MutableStateFlow(false)
        override val hideOnLockscreen = MutableStateFlow(false)
        override val notificationTitleFirstLine = MutableStateFlow(false)
        override val notificationEditAction = MutableStateFlow("off")
        override val updateChecksEnabled = MutableStateFlow(true)
        override val themeMode = MutableStateFlow(THEME_SYSTEM)
        override val fontFamily = MutableStateFlow(FONT_DEFAULT)
        override val lineSpacing = MutableStateFlow("default")
        override val textSize = MutableStateFlow(SIZE_MEDIUM)
        override val accentColor = MutableStateFlow(ACCENT_DEFAULT)

        override suspend fun setPinned(value: Boolean) {
            pinned.value = value
        }

        override suspend fun setNotificationsEnabled(value: Boolean) {
            notificationsEnabled.value = value
        }

        override suspend fun setLockscreenVisible(value: Boolean) {
            lockscreenVisible.value = value
        }

        override suspend fun setHideOnLockscreen(value: Boolean) {
            hideOnLockscreen.value = value
        }

        override suspend fun setNotificationTitleFirstLine(value: Boolean) {
            notificationTitleFirstLine.value = value
        }

        override suspend fun setNotificationEditAction(value: String) {
            notificationEditAction.value = value
        }

        override suspend fun setUpdateChecksEnabled(value: Boolean) {
            updateChecksEnabled.value = value
        }

        override suspend fun setThemeMode(value: String) {
            themeMode.value = value
        }

        override suspend fun setFontFamily(value: String) {
            fontFamily.value = value
        }

        override suspend fun setLineSpacing(value: String) {
            lineSpacing.value = value
        }

        override suspend fun setTextSize(value: String) {
            textSize.value = value
        }

        override suspend fun setAccentColor(value: String) {
            accentColor.value = value
        }
    }

    @Test
    fun editingAndArchivingMaintainSeparateTimestamps() = runTest {
        val dao = FakeDao()
        dao.saveActiveContent("first", 100L)
        val original = dao.getActive()!!
        assertNull(original.editedAt)
        dao.saveActiveContent("first revised", 150L)
        assertNull(dao.getActive()?.editedAt)
        dao.archiveActiveNote()
        val archived = dao.getById(original.id)!!
        assertNull(archived.editedAt)
        assertTrue(archived.archivedAt != null)
        dao.restoreIfNoActive(original.id)
        assertNull(dao.getActive()?.editedAt)
        dao.saveActiveContent("second", 200L)
        assertEquals(200L, dao.getActive()?.editedAt)
    }

    @Test
    fun firstArchiveClearsErroneousLegacyEditTimestamp() = runTest {
        val dao = FakeDao()
        val id = dao.insert(Note(content = "old preview", createdAt = 1, updatedAt = 2, editedAt = 2))
        dao.archiveActiveNote()
        assertNull(dao.getById(id)?.editedAt)
        assertTrue(dao.getById(id)?.archivedAt != null)
    }

    @Test
    fun delayedArchivedDeletionCannotRemoveAMainNoteRecoveredByUndo() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        val repo = NoteRepository(dao, FakePrefs(), notifyScope = backgroundScope)
        repo.saveActive("original main")
        val original = repo.getActive()!!
        val incoming = dao.insertArchived("incoming")
        val undo = repo.restoreWithUndo(incoming, replace = false)!!
        assertTrue(repo.undoRestore(undo))
        repo.deleteArchived(original.id)
        assertEquals(original, repo.getActive()?.copy(archivedAt = original.archivedAt))
        assertTrue(repo.getActive()?.archivedAt != null)
        assertEquals(1, dao.activeCount())
    }

    @Test
    fun swapUndo_restoresBothOriginalRowsAndKeepsOtherArchivedNotes() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        val repo = NoteRepository(dao, FakePrefs(), notifyScope = backgroundScope)
        repo.saveActive("original main")
        val original = repo.getActive()!!
        val incoming = dao.insertArchived("incoming")
        val unrelated = dao.insertArchived("unrelated")
        val undo = repo.restoreWithUndo(incoming, replace = false)!!
        assertEquals(incoming, repo.getActive()?.id)
        assertTrue(repo.undoRestore(undo))
        assertEquals(original, repo.getActive()?.copy(archivedAt = original.archivedAt))
        assertTrue(repo.getActive()?.archivedAt != null)
        assertEquals(Note.STATE_ARCHIVED, dao.getById(incoming)?.state)
        assertEquals("incoming", dao.getById(incoming)?.content)
        assertEquals("unrelated", dao.getById(unrelated)?.content)
        assertEquals(1, dao.activeCount())
    }

    @Test
    fun replaceUndo_recoversDeletedRowWithOriginalIdAndMetadata() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        var broadcasts = 0
        val repo = NoteRepository(dao, FakePrefs(), { broadcasts++ }, notifyScope = backgroundScope)
        repo.saveActive("original main")
        advanceUntilIdle()
        val original = repo.getActive()!!
        val incoming = dao.insertArchived("incoming")
        broadcasts = 0
        val undo = repo.restoreWithUndo(incoming, replace = true)!!
        assertNull(dao.getById(original.id))
        assertTrue(repo.undoRestore(undo))
        advanceUntilIdle()
        assertEquals(original, repo.getActive())
        assertEquals(Note.STATE_ARCHIVED, dao.getById(incoming)?.state)
        assertEquals(1, dao.activeCount())
        assertEquals(2, broadcasts)
        assertFalse(repo.undoRestore(undo))
    }

    @Test
    fun restoreUndo_refusesToOverwriteANewerActiveNote() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        val repo = NoteRepository(dao, FakePrefs(), notifyScope = backgroundScope)
        repo.saveActive("original main")
        val incoming = dao.insertArchived("incoming")
        val undo = repo.restoreWithUndo(incoming, replace = true)!!
        repo.archiveActive()
        repo.saveActive("newer note")
        val newer = repo.getActive()
        assertFalse(repo.undoRestore(undo))
        assertEquals(newer, repo.getActive())
        assertEquals(1, dao.activeCount())
    }

    @Test
    fun reversibleRestore_withMissingArchivedRowLeavesMainAlone() = runTest {
        val dao = FakeDao()
        val repo = NoteRepository(dao, FakePrefs(), notifyScope = backgroundScope)
        repo.saveActive("original main")
        val original = repo.getActive()
        assertNull(repo.restoreWithUndo(999L, replace = true))
        assertNull(repo.restoreWithUndo(original!!.id, replace = false))
        assertEquals(original, repo.getActive())
    }

    @Test
    fun replaceUndo_fromMainFlushesIncomingEditsWithoutOverwritingRecoveredNote() = runTest(UnconfinedTestDispatcher()) {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val dao = FakeDao()
            val repo = NoteRepository(dao, FakePrefs(), notifyScope = backgroundScope)
            repo.saveActive("original main")
            val original = repo.getActive()!!
            val incoming = dao.insertArchived("incoming")
            val noteVm = NoteViewModel(repo)
            val archiveVm = ArchiveViewModel(repo)
            archiveVm.replace(dao.getById(incoming)!!)
            advanceUntilIdle()
            noteVm.onArchiveRestored(archiveVm.takeRestoreUndo())
            advanceUntilIdle()
            assertEquals(NoteViewModel.UndoKind.REPLACE, noteVm.pendingUndo.value?.kind)
            noteVm.onTextChange("edited incoming")
            noteVm.undoPending()
            advanceUntilIdle()
            assertEquals(original, repo.getActive())
            assertEquals("original main", noteVm.text.value)
            assertEquals("edited incoming", dao.getById(incoming)?.content)
            assertEquals(Note.STATE_ARCHIVED, dao.getById(incoming)?.state)
            assertNull(noteVm.pendingUndo.value)
            advanceTimeBy(1_000L)
            advanceUntilIdle()
            assertEquals(original, repo.getActive())
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun dynamicColorChangesRefreshWidgetFollowers() =
        runTest(UnconfinedTestDispatcher()) {
            val prefs = FakePrefs()
            var broadcasts = 0
            val repo =
                NoteRepository(FakeDao(), prefs, { broadcasts++ }, notifyScope = backgroundScope)
            repo.setDynamicColors(true)
            advanceUntilIdle()
            assertTrue(prefs.dynamicColors.value)
            assertEquals(1, broadcasts)
            repo.setDynamicColors(false)
            advanceUntilIdle()
            assertFalse(prefs.dynamicColors.value)
            assertEquals(2, broadcasts)
        }

    @Test
    fun monochromeChangesRefreshWidgetFollowers() =
        runTest(UnconfinedTestDispatcher()) {
            val prefs = FakePrefs()
            var broadcasts = 0
            val repo =
                NoteRepository(FakeDao(), prefs, { broadcasts++ }, notifyScope = backgroundScope)
            repo.setMonochrome(true)
            advanceUntilIdle()
            assertTrue(prefs.monochrome.value)
            assertTrue(repo.monochrome.first())
            assertEquals(1, broadcasts)
            repo.setMonochrome(false)
            advanceUntilIdle()
            assertFalse(prefs.monochrome.value)
            assertEquals(2, broadcasts)
        }

    @Test
    fun appearancePreferences_surviveRepositoryRecreationWithoutChangingExistingSettings() =
        runTest {
            val prefs = FakePrefs()
            val dao = FakeDao()
            val repo = NoteRepository(dao, prefs, notifyScope = backgroundScope)
            repo.saveActive("Keep my note")
            repo.setDynamicColors(true)
            repo.setAmoled(true)
            repo.setMonochrome(true)
            repo.setAppFont("flex")
            repo.setAppIcon("accent")
            val restored = NoteRepository(dao, prefs, notifyScope = backgroundScope)
            assertTrue(restored.dynamicColors.first())
            assertTrue(restored.amoled.first())
            assertTrue(restored.monochrome.first())
            assertEquals("flex", restored.appFont.first())
            assertEquals("accent", restored.appIcon.first())
            assertEquals(ACCENT_DEFAULT, restored.accentColor.first())
            assertEquals(FONT_DEFAULT, restored.fontFamily.first())
            assertEquals(SIZE_MEDIUM, restored.textSize.first())
            assertEquals("Keep my note", restored.getActive()?.content)
            restored.setDynamicColors(false)
            assertFalse(restored.dynamicColors.first())
            assertEquals(ACCENT_DEFAULT, restored.accentColor.first())
        }

    @Test
    fun saveActive_insertsNewNoteAndBroadcasts() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        var broadcasts = 0
        val repo = NoteRepository(dao, FakePrefs(), { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        repo.saveActive("hello")
        advanceUntilIdle()

        assertEquals("hello", dao.getActive()?.content)
        assertEquals(1, broadcasts)
    }

    @Test
    fun saveActive_blankWithNoNote_isNoOp() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        var broadcasts = 0
        val repo = NoteRepository(dao, FakePrefs(), { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        repo.saveActive("   ")
        advanceUntilIdle()

        assertNull(dao.getActive())
        assertEquals(0, broadcasts)
    }

    @Test
    fun saveActive_sameContent_skipsWriteAndBroadcast() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        var broadcasts = 0
        var now = 10_000L
        val repo = NoteRepository(dao, FakePrefs(), { broadcasts++ }, { now }, backgroundScope, 0L)

        repo.saveActive("hi")
        advanceUntilIdle()
        assertEquals(1, broadcasts)
        val firstUpdatedAt = dao.getActive()?.updatedAt

        // A flush arriving after the text already persisted (e.g. ON_STOP
        // right after the debounce fired) must not touch the row nor annoy
        // the widget.
        now = 11_000L
        repo.saveActive("hi")
        advanceUntilIdle()

        assertEquals(1, broadcasts)
        assertEquals(firstUpdatedAt, dao.getActive()?.updatedAt)
    }

    @Test
    fun saveActive_updatesExistingNoteWithoutDuplicating() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        val repo = NoteRepository(dao, FakePrefs(), {}, { 10_000L }, backgroundScope, 0L)

        repo.saveActive("a")
        repo.saveActive("b")
        advanceUntilIdle()

        assertEquals("b", dao.getActive()?.content)
        assertEquals(1, dao.activeCount())
    }

    @Test
    fun archiveActive_archivesAndUnpins() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        val prefs = FakePrefs().apply { pinned.value = true }
        var broadcasts = 0
        val repo = NoteRepository(dao, prefs, { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        repo.saveActive("to archive")
        advanceUntilIdle()
        repo.archiveActive()
        advanceUntilIdle()

        assertNull(dao.getActive())
        assertFalse(prefs.pinned.value)
        assertTrue(broadcasts >= 1)
    }

    @Test
    fun archiveActive_noActiveNote_isNoOp() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        var broadcasts = 0
        val repo = NoteRepository(dao, FakePrefs(), { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        repo.archiveActive()
        advanceUntilIdle()

        assertEquals(0, broadcasts)
    }

    @Test
    fun deleteActive_deletesAndUnpins() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        val prefs = FakePrefs().apply { pinned.value = true }
        var broadcasts = 0
        val repo = NoteRepository(dao, prefs, { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        repo.saveActive("to delete")
        advanceUntilIdle()
        repo.deleteActive()
        advanceUntilIdle()

        assertNull(dao.getActive())
        assertFalse(prefs.pinned.value)
        assertTrue(broadcasts >= 1)
    }

    @Test
    fun restore_succeedsWhenNoActiveNote() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        val archivedId = dao.insertArchived("old")
        var broadcasts = 0
        val repo = NoteRepository(dao, FakePrefs(), { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        assertTrue(repo.restore(archivedId))
        advanceUntilIdle()

        assertEquals("old", dao.getActive()?.content)
        assertEquals(1, broadcasts)
    }

    @Test
    fun restore_failsWhenActiveNoteExists() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        val archivedId = dao.insertArchived("old")
        var broadcasts = 0
        val repo = NoteRepository(dao, FakePrefs(), { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        repo.saveActive("current")
        advanceUntilIdle()
        broadcasts = 0

        assertFalse(repo.restore(archivedId))
        advanceUntilIdle()

        assertEquals("current", dao.getActive()?.content)
        assertEquals(0, broadcasts)
    }

    @Test
    fun swapWithActive_swapsStates() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        var broadcasts = 0
        val repo = NoteRepository(dao, FakePrefs(), { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        repo.saveActive("active")
        val archivedId = dao.insertArchived("archived")
        advanceUntilIdle()
        broadcasts = 0

        repo.swapWithActive(archivedId)
        advanceUntilIdle()

        assertEquals("archived", dao.getActive()?.content)
        assertEquals(Note.STATE_ARCHIVED, dao.getById(1L)?.state)
        assertEquals(1, broadcasts)
    }

    @Test
    fun swapWithActive_noOpForUnknownOrActiveId() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        var broadcasts = 0
        val repo = NoteRepository(dao, FakePrefs(), { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        repo.saveActive("active")
        advanceUntilIdle()
        broadcasts = 0

        repo.swapWithActive(999L)
        repo.swapWithActive(1L)
        advanceUntilIdle()

        assertEquals("active", dao.getActive()?.content)
        assertEquals(0, broadcasts)
    }

    @Test
    fun replaceActive_replacesActiveWithArchived() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        var broadcasts = 0
        val repo = NoteRepository(dao, FakePrefs(), { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        repo.saveActive("active")
        val archivedId = dao.insertArchived("archived")
        val activeId = dao.getActive()?.id
        advanceUntilIdle()
        broadcasts = 0

        repo.replaceActive(archivedId)
        advanceUntilIdle()

        assertEquals("archived", dao.getActive()?.content)
        assertNull(dao.getById(activeId!!))
        assertEquals(1, broadcasts)
    }

    @Test
    fun replaceActive_noOpForNonArchived() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        var broadcasts = 0
        val repo = NoteRepository(dao, FakePrefs(), { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        repo.saveActive("active")
        advanceUntilIdle()
        broadcasts = 0

        repo.replaceActive(1L)
        repo.replaceActive(999L)
        advanceUntilIdle()

        assertEquals("active", dao.getActive()?.content)
        assertEquals(0, broadcasts)
    }

    @Test
    fun clearArchived_removesArchivedAndBroadcasts() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        var broadcasts = 0
        val repo = NoteRepository(dao, FakePrefs(), { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        dao.insertArchived("a")
        dao.insertArchived("b")
        repo.clearArchived()
        advanceUntilIdle()

        assertEquals(1, broadcasts)
    }

    @Test
    fun changingAccent_notifiesWidgetsWithoutChangingNote() = runTest(UnconfinedTestDispatcher()) {
        val prefs = FakePrefs()
        var broadcasts = 0
        val repo = NoteRepository(FakeDao(), prefs, { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        repo.setAccentColor("blue")
        advanceUntilIdle()

        assertEquals("blue", prefs.accentColor.value)
        assertEquals(1, broadcasts)
    }

    @Test
    fun saves_coalesceToLeadingPlusTrailing() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        val seen = mutableListOf<String>()
        var now = 10_000L
        val repo = NoteRepository(
            dao, FakePrefs(),
            { seen += dao.getActive()?.content.orEmpty() },
            { now },
            backgroundScope,
            3000L
        )

        // Leading: first save in a quiet window notifies at once. Unconfined
        // runs the launch eagerly: StandardTestDispatcher + advanceUntilIdle
        // never resumes this background launch (seen stays []), so virtual
        // time can't be used here — the trailing delay below uses real time.
        repo.saveActive("a")
        advanceUntilIdle()
        assertEquals(listOf("a"), seen)

        // Two more saves inside the window collapse into one trailing
        // broadcast instead of two full Glance rebuilds. No advance here:
        // the trailing delay is pending real time, so seen must still be
        // just the leading broadcast.
        now = 10_100L
        repo.saveActive("b")
        now = 10_200L
        repo.saveActive("c")
        assertEquals(listOf("a"), seen)

        // Trailing fires ~2.8s (3000 - 200) after the leading one in real
        // time; wait past it, then collect.
        delay(3100L)
        advanceUntilIdle()
        assertEquals(listOf("a", "c"), seen)
        assertEquals("c", dao.getActive()?.content)
    }

    @Test
    fun concurrentSaves_keepSingleActiveRow() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        val repo = NoteRepository(dao, FakePrefs(), {}, { 10_000L }, backgroundScope, 0L)

        launch { repo.saveActive("a") }
        launch { repo.saveActive("b") }
        advanceUntilIdle()

        assertEquals(1, dao.activeCount())
    }

    @Test
    fun hasActiveNote_followsTheActiveRow() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        val repo = NoteRepository(dao, FakePrefs(), notifyScope = backgroundScope)

        assertFalse(repo.hasActiveNote())

        repo.saveActive("hello")
        advanceUntilIdle()

        assertTrue(repo.hasActiveNote())
    }

    @Test
    fun importArchived_addsTheNotesAndBroadcasts() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        var broadcasts = 0
        val repo = NoteRepository(dao, FakePrefs(), { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        repo.importArchived(listOf(Note(content = "imported", createdAt = 1, updatedAt = 2)))
        advanceUntilIdle()

        assertEquals(1, broadcasts)
        assertEquals("imported", dao.getById(1L)?.content)
        assertEquals(Note.STATE_ARCHIVED, dao.getById(1L)?.state)
    }

    @Test
    fun importArchived_withNoNotesDoesNotBroadcast() = runTest(UnconfinedTestDispatcher()) {
        var broadcasts = 0
        val repo = NoteRepository(FakeDao(), FakePrefs(), { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        repo.importArchived(emptyList())
        advanceUntilIdle()

        assertEquals(0, broadcasts)
    }

    @Test
    fun turningNotificationsOffUnpinsTheNote() = runTest(UnconfinedTestDispatcher()) {
        val prefs = FakePrefs().apply { pinned.value = true }
        val repo = NoteRepository(FakeDao(), prefs, {}, { 10_000L }, backgroundScope, 0L)

        repo.setNotificationsEnabled(false)
        advanceUntilIdle()

        assertFalse(prefs.notificationsEnabled.value)
        assertFalse(prefs.pinned.value)
    }

    @Test
    fun theNotificationTitlePreferenceReachesTheStore() = runTest(UnconfinedTestDispatcher()) {
        val prefs = FakePrefs()
        val repo = NoteRepository(FakeDao(), prefs, {}, { 10_000L }, backgroundScope, 0L)

        repo.setNotificationTitleFirstLine(true)
        advanceUntilIdle()

        assertTrue(prefs.notificationTitleFirstLine.value)
    }

    @Test
    fun theUpdateCheckPreferenceReachesTheStore() = runTest(UnconfinedTestDispatcher()) {
        val prefs = FakePrefs()
        val repo = NoteRepository(FakeDao(), prefs, {}, { 10_000L }, backgroundScope, 0L)

        repo.setUpdateChecksEnabled(false)
        advanceUntilIdle()

        assertFalse(prefs.updateChecksEnabled.value)
    }

    @Test
    fun fontChangesBroadcastSoWidgetsRefresh() = runTest(UnconfinedTestDispatcher()) {
        var broadcasts = 0
        val repo = NoteRepository(FakeDao(), FakePrefs(), { broadcasts++ }, { 10_000L }, backgroundScope, 0L)

        repo.setFontFamily("mono")
        repo.setAppFont("inter")
        advanceUntilIdle()

        assertEquals(2, broadcasts)
    }

    @Test
    fun replaceAllNotes_swapsBothSetsAndBroadcastsOnce() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        var broadcasts = 0
        val repo = NoteRepository(dao, FakePrefs(), { broadcasts++ }, { 10_000L }, backgroundScope, 0L)
        repo.saveActive("old")
        repo.importArchived(listOf(Note(content = "old archived", createdAt = 1, updatedAt = 1, state = Note.STATE_ARCHIVED)))
        advanceUntilIdle()
        broadcasts = 0

        repo.replaceAllNotes(
            Note(content = "new", createdAt = 2, updatedAt = 2),
            listOf(Note(content = "new archived", createdAt = 2, updatedAt = 2, state = Note.STATE_ARCHIVED)),
        )
        advanceUntilIdle()

        assertEquals("new", dao.getActive()?.content)
        assertEquals(listOf("new archived"), dao.observeArchived().first().map { it.content })
        assertEquals(1, dao.activeCount())
        assertEquals(1, broadcasts)
    }

    @Test
    fun restoreActiveFromBackup_keepsASingleActiveRow() = runTest(UnconfinedTestDispatcher()) {
        val dao = FakeDao()
        val repo = NoteRepository(dao, FakePrefs(), {}, { 10_000L }, backgroundScope, 0L)
        repo.saveActive("in progress")
        advanceUntilIdle()

        repo.restoreActiveFromBackup(Note(content = "restored", createdAt = 2, updatedAt = 2))

        assertEquals("restored", dao.getActive()?.content)
        assertEquals(1, dao.activeCount())
    }
}
