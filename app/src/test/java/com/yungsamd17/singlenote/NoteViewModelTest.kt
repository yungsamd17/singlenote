package com.yungsamd17.singlenote

import com.yungsamd17.singlenote.data.Note
import com.yungsamd17.singlenote.data.NotePreferences.Companion.ACCENT_DEFAULT
import com.yungsamd17.singlenote.data.NotePreferences.Companion.FONT_DEFAULT
import com.yungsamd17.singlenote.data.NotePreferences.Companion.SIZE_LARGE
import com.yungsamd17.singlenote.data.NotePreferences.Companion.SIZE_MEDIUM
import com.yungsamd17.singlenote.data.NotePreferences.Companion.SIZE_SMALL
import com.yungsamd17.singlenote.data.NotePreferences.Companion.THEME_SYSTEM
import com.yungsamd17.singlenote.data.NoteStore
import com.yungsamd17.singlenote.ui.NoteViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NoteViewModelTest {

    private class FakeNoteStore : NoteStore {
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
        override val activeNote = MutableStateFlow<Note?>(null)
        override val pinned = MutableStateFlow(false)
        override val notificationsEnabled = MutableStateFlow(true)
        override val lockscreenVisible = MutableStateFlow(false)
        override val hideOnLockscreen = MutableStateFlow(false)
        override val notificationTitleFirstLine = MutableStateFlow(false)
        override val updateChecksEnabled = MutableStateFlow(true)
        override val themeMode = MutableStateFlow(THEME_SYSTEM)
        override val fontFamily = MutableStateFlow(FONT_DEFAULT)
        override val lineSpacing = MutableStateFlow("default")
        override val textSize = MutableStateFlow(SIZE_MEDIUM)
        override val accentColor = MutableStateFlow(ACCENT_DEFAULT)

        var savedContent: String? = null
        var saveHook: (suspend (String) -> Unit)? = null
        val saveLog = mutableListOf<String>()
        var archiveRequested = false
        var deleteRequested = false

        override suspend fun getActive(): Note? = activeNote.value

        override suspend fun saveActive(content: String) {
            saveLog += "start:$content"
            saveHook?.invoke(content)
            savedContent = content
            // Mirrors NoteRepository: the stored row keeps its id and only
            // its content changes, so the active note flow re-emits the same
            // row. That is what an outside writer (the notification's inline
            // reply) does too.
            val existing = activeNote.value
            when {
                existing == null && content.isBlank() -> Unit
                existing == null ->
                    activeNote.value = Note(id = 1, content = content, createdAt = 0, updatedAt = 0)
                existing.content != content ->
                    activeNote.value = existing.copy(content = content, updatedAt = existing.updatedAt + 1)
                else -> Unit
            }
            saveLog += "end:$content"
        }

        override suspend fun archiveActive() {
            archiveRequested = true
            activeNote.value = null
            // Mirrors NoteRepository: archiving unpins the note.
            pinned.value = false
        }

        override suspend fun deleteActive() {
            deleteRequested = true
            activeNote.value = null
            // Mirrors NoteRepository: deleting unpins the note.
            pinned.value = false
        }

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


        override suspend fun setUpdateChecksEnabled(value: Boolean) {
            updateChecksEnabled.value = value
        }

        override suspend fun setThemeMode(value: String) {}
        override suspend fun setFontFamily(value: String) {}
        override suspend fun setLineSpacing(value: String) {}
        override suspend fun setTextSize(value: String) {}
        override suspend fun setAccentColor(value: String) {}
    }

    @Before
    fun setUp() {
        // Each test installs Main backed by its own runTest scheduler.
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.installMain() {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
    }

    @Test
    fun typing_savesAfterDebounce() = runTest {
        installMain()
        val store = FakeNoteStore()
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.onTextChange("hello")
        advanceTimeBy(100)
        assertEquals(null, store.savedContent)

        advanceTimeBy(600)
        advanceUntilIdle()
        assertEquals("hello", store.savedContent)
    }

    @Test
    fun rapidTyping_debouncesToSingleSaveOfLatestText() = runTest {
        installMain()
        val store = FakeNoteStore()
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.onTextChange("a")
        advanceTimeBy(200)
        vm.onTextChange("ab")
        advanceTimeBy(200)
        vm.onTextChange("abc")
        advanceUntilIdle()

        assertEquals("abc", store.savedContent)
    }

    @Test
    fun archive_persistsThenClearsEditor() = runTest {
        installMain()
        val store = FakeNoteStore()
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.onTextChange("to do")
        advanceUntilIdle()
        vm.archiveCurrent()
        advanceUntilIdle()

        assertTrue(store.archiveRequested)
        assertEquals("", vm.text.value)
    }

    @Test
    fun quickCapture_archivesTheNoteInsteadOfDeletingIt() = runTest {
        installMain()
        val store = FakeNoteStore()
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.onTextChange("to do")
        advanceUntilIdle()
        vm.quickCapture()
        advanceUntilIdle()

        // The note must survive: it lands in the archive, not in the bin.
        assertTrue(store.archiveRequested)
        assertFalse(store.deleteRequested)
        assertEquals("", vm.text.value)
    }

    @Test
    fun quickCapture_dropsAnEmptyNoteInsteadOfArchivingIt() = runTest {
        installMain()
        val store = FakeNoteStore()
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.quickCapture()
        advanceUntilIdle()

        // Nothing worth keeping: the empty row goes, the archive stays clean.
        assertFalse(store.archiveRequested)
        assertTrue(store.deleteRequested)
        assertEquals("", vm.text.value)
    }

    @Test
    fun quickCaptureWithSharedText_archivesTheOldNoteAndSavesTheSharedOne() = runTest {
        installMain()
        val store = FakeNoteStore()
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.onTextChange("old note")
        advanceUntilIdle()
        vm.quickCapture("https://example.com/article")
        advanceUntilIdle()

        // Same quick-capture semantics, but the new note already holds the
        // text handed over by the system share sheet.
        assertTrue(store.archiveRequested)
        assertFalse(store.deleteRequested)
        assertEquals("https://example.com/article", store.savedContent)
        assertEquals("https://example.com/article", vm.text.value)
    }

    @Test
    fun sharedTextCanReplaceTheNoteWithoutArchivingIt() = runTest {
        installMain()
        val store = FakeNoteStore()
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.onTextChange("old note")
        advanceUntilIdle()
        vm.replaceActiveText("shared text")
        advanceUntilIdle()

        assertFalse(store.archiveRequested)
        assertEquals("shared text", vm.text.value)
        assertEquals("shared text", store.savedContent)
    }

    @Test
    fun sharedTextIsAppendedOnANewLineAndRejectedWhenFull() = runTest {
        installMain()
        val store = FakeNoteStore()
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.onTextChange("first")
        advanceUntilIdle()
        assertEquals(true, vm.appendActiveText("second", 20))
        advanceUntilIdle()
        assertEquals("first\nsecond", vm.text.value)
        assertEquals("first\nsecond", store.savedContent)

        assertEquals(false, vm.appendActiveText("third", 11))
        assertEquals("first\nsecond", vm.text.value)
    }

    @Test
    fun anOutsideEditOfTheSameNoteReachesTheEditor() = runTest {
        installMain()
        val store = FakeNoteStore()
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.onTextChange("hello")
        advanceUntilIdle()
        assertEquals("hello", vm.text.value)

        // The notification's inline reply writes to the same row: the id
        // stays, only the content grows. The editor has to show it, even
        // though the app was in the background when it arrived.
        store.activeNote.value =
            Note(id = 1, content = "hello\nworld", createdAt = 0, updatedAt = 1)
        advanceUntilIdle()

        assertEquals("hello\nworld", vm.text.value)
    }

    @Test
    fun anOutsideEditKeepsTheKeystrokesThatAreNotSavedYet() = runTest {
        installMain()
        val store = FakeNoteStore()
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.onTextChange("hello")
        advanceUntilIdle()
        // A word is half typed and the debounce has not landed yet.
        vm.onTextChange("hello wor")
        // The reply arrives first: it must not swallow the pending word.
        store.activeNote.value =
            Note(id = 1, content = "hello\nworld", createdAt = 0, updatedAt = 1)
        advanceUntilIdle()

        assertEquals("hello wor\nworld", vm.text.value)
        assertEquals("hello wor\nworld", store.savedContent)
    }

    @Test
    fun aStaleSnapshotOfTheNoteDoesNotReplaceTheEditor() = runTest {
        installMain()
        val store = FakeNoteStore()
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.onTextChange("hello")
        advanceUntilIdle()
        // The user keeps typing while the database flow still holds an
        // older snapshot of the row.
        vm.onTextChange("hello wor")
        // The stale row arrives late: it must not wipe what is on screen.
        store.activeNote.value =
            Note(id = 1, content = "hello", createdAt = 0, updatedAt = 0)
        advanceUntilIdle()

        assertEquals("hello wor", vm.text.value)
    }

    @Test
    fun quickCapture_keepsThePinnedNotePinned() = runTest {
        installMain()
        val store = FakeNoteStore()
        store.pinned.value = true
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.onTextChange("to do")
        advanceUntilIdle()
        vm.quickCapture()
        advanceUntilIdle()

        // The new note takes over the pin: the notification stays alive.
        assertTrue(store.archiveRequested)
        assertTrue(store.pinned.value)
    }

    @Test
    fun theQuickActionArchiveKeepsThePinnedNotePinned() = runTest {
        installMain()
        val store = FakeNoteStore()
        store.pinned.value = true
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.onTextChange("to do")
        advanceUntilIdle()
        // The widget and the quick-settings tile archive the note and start
        // a new one: the pin moves to the new note.
        vm.archiveCurrent(keepPinned = true)
        advanceUntilIdle()

        assertTrue(store.archiveRequested)
        assertTrue(store.pinned.value)
    }

    @Test
    fun delete_clearsEditorWithoutResaving() = runTest {        installMain()
        val store = FakeNoteStore()
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.onTextChange("to do")
        advanceUntilIdle()
        vm.deleteCurrent()
        advanceUntilIdle()

        assertTrue(store.deleteRequested)
        assertEquals("", vm.text.value)
    }

    @Test
    fun delete_unpinsNote() = runTest {
        installMain()
        val store = FakeNoteStore()
        store.pinned.value = true
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.deleteCurrent()
        advanceUntilIdle()

        assertTrue(store.deleteRequested)
        assertFalse(store.pinned.value)
    }

    @Test
    fun archive_unpinsNote() = runTest {
        installMain()
        val store = FakeNoteStore()
        store.pinned.value = true
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        vm.archiveCurrent()
        advanceUntilIdle()

        assertTrue(store.archiveRequested)
        assertFalse(store.pinned.value)
    }

    @Test
    fun clearingText_unpinsNoteWithoutRepinning() = runTest {
        installMain()
        val store = FakeNoteStore()
        store.pinned.value = true
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        // Typing never unpins a non-blank note.
        vm.onTextChange("hello")
        advanceUntilIdle()
        assertTrue(store.pinned.value)

        // Clearing it manually unpins, same as archive/delete.
        vm.onTextChange("")
        advanceUntilIdle()
        assertFalse(store.pinned.value)

        // And typing again does not pin it back automatically.
        vm.onTextChange("new note")
        advanceUntilIdle()
        assertFalse(store.pinned.value)
    }

    @Test
    fun adoptingBlankNote_unpinsNote() = runTest {
        installMain()
        val store = FakeNoteStore()
        store.pinned.value = true
        store.activeNote.value = Note(id = 3, content = "", createdAt = 0, updatedAt = 0)
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        assertEquals("", vm.text.value)
        assertFalse(store.pinned.value)
    }

    @Test
    fun typing_truncatesToAbsoluteMax() = runTest {
        installMain()
        val store = FakeNoteStore()
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        // ViewModel is the absolute backstop only; per-size limits live in
        // the editor. A medium default must not cut input a small font allows.
        vm.onTextChange("a".repeat(NoteViewModel.MAX_LENGTH_SMALL + 50))

        assertEquals(NoteViewModel.MAX_LENGTH_SMALL, vm.text.value.length)
    }

    @Test
    fun typing_preservesSmallFontNoteUnderMediumDefault() = runTest {
        installMain()
        val store = FakeNoteStore()
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        val smallFontNote = "a".repeat(NoteViewModel.MAX_LENGTH_MEDIUM + 100)
        vm.onTextChange(smallFontNote)

        assertEquals(smallFontNote, vm.text.value)
    }

    @Test
    fun limits_smallerFontFitsMore() {
        assertTrue(NoteViewModel.MAX_LENGTH_SMALL > NoteViewModel.MAX_LENGTH_MEDIUM)
        assertTrue(NoteViewModel.MAX_LENGTH_MEDIUM > NoteViewModel.MAX_LENGTH_LARGE)
        assertTrue(NoteViewModel.MAX_LINES_SMALL > NoteViewModel.MAX_LINES_MEDIUM)
        assertTrue(NoteViewModel.MAX_LINES_MEDIUM > NoteViewModel.MAX_LINES_LARGE)
        assertEquals(10, NoteViewModel.maxLinesForTextSize(SIZE_SMALL))
        assertEquals(7, NoteViewModel.maxLinesForTextSize(SIZE_MEDIUM))
        assertEquals(5, NoteViewModel.maxLinesForTextSize(SIZE_LARGE))
        assertEquals(
            NoteViewModel.MAX_LENGTH_MEDIUM,
            NoteViewModel.maxLengthForTextSize(SIZE_MEDIUM)
        )
    }

    @Test
    fun init_adoptsExistingActiveNote() = runTest {
        installMain()
        val store = FakeNoteStore()
        store.activeNote.value = Note(id = 7, content = "existing", createdAt = 0, updatedAt = 0)
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        assertEquals("existing", vm.text.value)
    }

    @Test
    fun init_adoptsLongSmallFontNoteWhole() = runTest {
        installMain()
        val store = FakeNoteStore()
        // Saved under small font: longer than medium/large allow. Relaunch
        // must adopt it whole regardless of the current text-size setting.
        val longNote = "b".repeat(NoteViewModel.MAX_LENGTH_MEDIUM + 200)
        store.activeNote.value = Note(id = 8, content = longNote, createdAt = 0, updatedAt = 0)
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        assertEquals(longNote, vm.text.value)
    }

    @Test
    fun externalArchive_clearsResumedEditor() = runTest {
        installMain()
        val store = FakeNoteStore()
        store.activeNote.value = Note(id = 11, content = "pinned note", createdAt = 0, updatedAt = 0)
        val vm = NoteViewModel(store)
        advanceUntilIdle()
        assertEquals("pinned note", vm.text.value)

        // Simulates the notification Archive button: the database changes
        // without the ViewModel involved, while the screen stays resumed.
        store.activeNote.value = null
        advanceUntilIdle()

        assertEquals("", vm.text.value)
    }

    @Test
    fun externalRestore_replacesResumedEditor() = runTest {
        installMain()
        val store = FakeNoteStore()
        store.activeNote.value = Note(id = 12, content = "old", createdAt = 0, updatedAt = 0)
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        store.activeNote.value = Note(id = 13, content = "restored", createdAt = 0, updatedAt = 0)
        advanceUntilIdle()

        assertEquals("restored", vm.text.value)
    }

    @Test
    fun ownSaveEmission_keepsEditorUntouched() = runTest {
        installMain()
        val store = FakeNoteStore()
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        // The save re-emits the same note id: adopt() must ignore it so
        // typing state (and any pending save) is never disturbed.
        vm.onTextChange("hello")
        advanceUntilIdle()

        assertEquals("hello", vm.text.value)
        assertEquals("hello", store.savedContent)
    }

    @Test
    fun undoWaitsForAnInFlightWriteBeforeRestoringTheNote() = runTest {
        installMain()
        for (kind in listOf("archive", "delete")) {
            val store = FakeNoteStore()
            val vm = NoteViewModel(store)
            advanceUntilIdle()

            vm.onTextChange("keep")
            advanceUntilIdle()
            if (kind == "archive") vm.archiveCurrent() else vm.deleteCurrent()
            advanceUntilIdle()
            assertEquals("keep", vm.pendingUndo.value?.content)
            store.saveLog.clear()

            val started = CompletableDeferred<Unit>()
            val gate = CompletableDeferred<Unit>()
            store.saveHook = { content ->
                if (content == "typing") {
                    started.complete(Unit)
                    withContext(NonCancellable) { gate.await() }
                }
            }
            vm.onTextChange("typing")
            vm.flushSave()
            runCurrent()
            assertTrue(started.isCompleted)

            vm.undoPending()
            runCurrent()
            // The flush still holds the persist lock, so the undo has not
            // overtaken it yet.
            assertEquals(listOf("start:typing"), store.saveLog)

            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals("keep", store.savedContent)
            assertEquals(
                listOf("start:typing", "end:typing", "start:keep", "end:keep"),
                store.saveLog,
            )
        }
    }

    @Test
    fun init_setsReadyWithNoteAdopted() = runTest {
        installMain()
        val store = FakeNoteStore()
        store.activeNote.value = Note(id = 9, content = "ready", createdAt = 0, updatedAt = 0)
        val vm = NoteViewModel(store)
        advanceUntilIdle()

        assertTrue(vm.ready.value)
        assertEquals("ready", vm.text.value)
    }
}
