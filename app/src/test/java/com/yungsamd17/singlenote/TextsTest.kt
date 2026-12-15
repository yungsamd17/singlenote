package com.yungsamd17.singlenote

import com.yungsamd17.singlenote.util.acceptEditorInput
import com.yungsamd17.singlenote.util.firstNonBlankLine
import com.yungsamd17.singlenote.util.listContinuationForNewline
import com.yungsamd17.singlenote.util.notificationBody
import com.yungsamd17.singlenote.util.notificationTitle
import com.yungsamd17.singlenote.util.truncate
import com.yungsamd17.singlenote.util.wordRangeAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextsTest {

    @Test
    fun firstNonBlankLine_returnsFirstLine() {
        assertEquals("hello", firstNonBlankLine("hello\nworld"))
    }

    @Test
    fun firstNonBlankLine_skipsLeadingBlanks() {
        assertEquals("world", firstNonBlankLine("\n \nworld"))
    }

    @Test
    fun firstNonBlankLine_nullWhenBlank() {
        assertNull(firstNonBlankLine("\n\n  "))
        assertNull(firstNonBlankLine(""))
    }

    @Test
    fun truncate_keepsShortText() {
        assertEquals("abc", truncate("abc", 5))
        assertEquals("abcde", truncate("abcde", 5))
    }

    @Test
    fun truncate_cutsLongText() {
        assertEquals("abc", truncate("abcdef", 3))
    }

    @Test
    fun acceptEditorInput_rejectsAnInsertionAtTheLimit() {
        val previous = "abcde"
        // Typing in the middle must not consume the character at the end.
        assertNull(acceptEditorInput(previous, "abXcde", 5))
        assertEquals("abXcde", acceptEditorInput(previous, "abXcde", 6))
    }

    @Test
    fun acceptEditorInput_keepsDeletionsAndReplacements() {
        assertEquals("abde", acceptEditorInput("abcde", "abde", 5))
        assertEquals("abXde", acceptEditorInput("abcde", "abXde", 5))
    }

    @Test
    fun acceptEditorInput_truncatesOnlyPastesBelowTheLimit() {
        assertEquals("abcd", acceptEditorInput("a", "abcdef", 4))
        assertNull(acceptEditorInput("abcd", "abcdef", 4))
    }

    @Test
    fun acceptEditorInput_allowsDeletingBackTowardTheLimit() {
        assertEquals("abcd", acceptEditorInput("abcdef", "abcd", 4))
    }

    @Test
    fun wordRangeAt_selectsTheWholeWordForDoubleTap() {
        assertEquals(0..4, wordRangeAt("hello world", 2))
        assertEquals(6..10, wordRangeAt("hello world", 8))
        assertEquals(6..10, wordRangeAt("hello world", 11))
    }

    @Test
    fun wordRangeAt_ignoresWhitespaceAndOutOfBoundsOffsets() {
        assertTrue(wordRangeAt("hello world", 5).isEmpty())
        assertTrue(wordRangeAt("", 0).isEmpty())
        assertEquals(0..1, wordRangeAt("hi.", 2))
    }

    @Test
    fun listContinuation_continuesBulletsAndPreservesIndent() {
        assertEquals("- ", listContinuationForNewline("- item", 6))
        assertEquals("  - ", listContinuationForNewline("  - item", 8))
        assertEquals("-", listContinuationForNewline("-", 1))
    }

    @Test
    fun listContinuation_incrementsNumberedItemsWithContent() {
        assertEquals("2. ", listContinuationForNewline("1. beginning", 12))
        assertEquals("10. ", listContinuationForNewline("9. ninth", 8))
        assertEquals("  2. ", listContinuationForNewline("  1. nested", 10))
        assertEquals("  2. ", listContinuationForNewline("- bullet\n  1. nested", 19))
    }

    @Test
    fun listContinuation_waitsForSpaceAndContentAfterNumber() {
        assertNull(listContinuationForNewline("1", 1))
        assertNull(listContinuationForNewline("1.", 2))
        assertNull(listContinuationForNewline("1. ", 3))
        assertNull(listContinuationForNewline("1.   ", 5))
        assertEquals("2. ", listContinuationForNewline("1. a", 4))
    }

    @Test
    fun listContinuation_ignoresOtherLines() {
        assertNull(listContinuationForNewline("plain text", 10))
        assertNull(listContinuationForNewline("1.a", 3))
        assertNull(listContinuationForNewline("", 0))
    }

    @Test
    fun notificationTitle_usesFirstLine() {
        assertEquals("hello", notificationTitle("hello\nworld"))
        assertEquals("world", notificationTitle("\n \nworld"))
    }

    @Test
    fun notificationTitle_keepsShortLines() {
        assertEquals("hello", notificationTitle("hello"))
    }

    @Test
    fun notificationTitle_cutsLongLinesWithEllipsis() {
        val title = notificationTitle("0123456789012345678901234567890")
        assertEquals(20, title.length)
        assertTrue(title.endsWith("…"))
        assertEquals("0123456789012345678…", title)
    }

    @Test
    fun notificationTitle_blankNoteHasNoTitle() {
        assertEquals("", notificationTitle(""))
        assertEquals("", notificationTitle("\n  \n"))
    }

    @Test
    fun notificationBody_startsAtTheSecondLine() {
        assertEquals("world", notificationBody("hello\nworld"))
        assertEquals("world", notificationBody("\n \nhello\nworld"))
    }

    @Test
    fun notificationBody_keepsTheRemainingLines() {
        assertEquals("world\nagain", notificationBody("hello\nworld\nagain"))
    }

    @Test
    fun notificationBody_isEmptyForSingleLineNotes() {
        assertEquals("", notificationBody("hello"))
        assertEquals("", notificationBody(""))
    }
}
