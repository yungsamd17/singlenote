package com.yungsamd17.singlenote.util

/** Absolute note capacity, shared by the editor and background note actions. */
const val MAX_NOTE_LENGTH = 1000

fun firstNonBlankLine(text: String): String? =
    text.lineSequence().firstOrNull { it.isNotBlank() }

fun truncate(text: String, maxLength: Int): String =
    if (text.length <= maxLength) text else text.take(maxLength)

/**
 * The word under a double-tapped character offset, as an inclusive range.
 * Whitespace has no word, so the returned range is empty and the caller
 * leaves the selection alone. Punctuation next to a word selects that word.
 * Word characters follow the IME's idea of a word — letters and digits,
 * including non-ASCII scripts.
 */
fun wordRangeAt(text: String, offset: Int): IntRange {
    val at = offset.coerceIn(0, text.length)
    if (text.isEmpty()) return 0..-1
    // A tap on whitespace (including just past the end after whitespace)
    // selects nothing.
    if (at < text.length && text[at].isWhitespace()) return at..at - 1
    if (at == text.length && text[text.length - 1].isWhitespace()) return at..at - 1
    var start = at.coerceAtMost(text.length - 1)
    if (!text[start].isWordChar()) {
        if (start == 0) return at..at - 1
        start--
    }
    if (!text[start].isWordChar()) return at..at - 1
    while (start > 0 && text[start - 1].isWordChar()) start--
    var end = start
    while (end < text.length && text[end].isWordChar()) end++
    return start..end - 1
}

private fun Char.isWordChar(): Boolean = isLetterOrDigit() || this == '_'

/**
 * Decides what the editor may accept from an IME change.
 *
 * At the character limit an insertion must be rejected whole: truncating the
 * incoming text would drop its last character, so typing in the middle of a
 * full note silently replaced the final character with the new keystroke.
 * Deletions and same-length replacements stay allowed, and a paste from a
 * note below the limit keeps only the fitting prefix.
 *
 * Returns null when the change must be swallowed.
 */
fun acceptEditorInput(previous: String, incoming: String, maxLength: Int): String? =
    when {
        incoming.length <= maxLength -> incoming
        incoming.length <= previous.length -> incoming
        previous.length >= maxLength -> null
        else -> incoming.take(maxLength)
    }

/**
 * Prefix the editor inserts after a newline to continue a list, or null when
 * the line does not continue one.
 *
 * Bullet lines ("- item", optionally indented) continue with the same indent.
 * Numbered lines ("1. item", optionally indented) continue with the next
 * number, but only once the line has the number, dot, space and some content
 * after that space, so typing "1. " alone does not start a list yet. Keeping
 * the leading whitespace lets a numbered list nest inside a bullet list.
 */
fun listContinuationForNewline(text: String, cursor: Int): String? {
    val at = cursor.coerceIn(0, text.length)
    val lineStart = if (at == 0) 0 else text.lastIndexOf('\n', at - 1) + 1
    val line = text.substring(lineStart, at)
    val indent = line.takeWhile { it == ' ' || it == '\t' }
    val rest = line.substring(indent.length)
    when {
        rest.startsWith("- ") -> return "$indent- "
        rest.startsWith("-") -> return "$indent-"
    }
    val match = NUMBERED_LIST_LINE.matchEntire(rest) ?: return null
    val after = match.groupValues[2]
    if (after.none { !it.isWhitespace() }) return null
    val current = match.groupValues[1].toLongOrNull() ?: return null
    if (current == Long.MAX_VALUE) return null
    return "$indent${current + 1}. "
}

private val NUMBERED_LIST_LINE = Regex("""^(\d+)\. (.*)$""")

/** Android does not cap notification titles, so the app caps it itself. */
const val NOTIFICATION_TITLE_MAX_CHARS = 20

/**
 * Notification title built from the note: its first non-blank line, trimmed
 * to [maxChars] and marked with an ellipsis when it had to be cut.
 */
fun notificationTitle(text: String, maxChars: Int = NOTIFICATION_TITLE_MAX_CHARS): String {
    val line = firstNonBlankLine(text)?.trim().orEmpty()
    if (line.isEmpty()) return ""
    if (line.length <= maxChars) return line
    // The ellipsis is part of the budget, so the title never grows past it.
    return line.take((maxChars - 1).coerceAtLeast(1)).trimEnd() + "…"
}

/**
 * The note's text without its first non-blank line.
 *
 * When the notification title already shows that first line, the body picks
 * up at the second one, so the notification does not repeat itself.
 */
fun notificationBody(text: String): String {
    val lines = text.lines()
    val first = lines.indexOfFirst { it.isNotBlank() }
    if (first < 0) return ""
    return lines.drop(first + 1).joinToString("\n").trim()
}
