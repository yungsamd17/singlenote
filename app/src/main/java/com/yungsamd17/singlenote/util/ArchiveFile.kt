package com.yungsamd17.singlenote.util

import com.yungsamd17.singlenote.data.Note
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Format marker written into every archive export. */
const val ARCHIVE_FORMAT = "singlenote-archive"

/**
 * Current archive export version. Bump it only for incompatible changes;
 * additive optional fields (such as `active`) stay on version 1 so older
 * files and older app versions keep working.
 */
const val ARCHIVE_VERSION = 1

/**
 * Separator used by the plain-text export. It is deliberately the same string
 * the exporter writes, so a text backup can be imported without a second
 * format: `buildArchiveJson` keeps its timestamps, `buildArchiveText` keeps
 * only the note content.
 */
const val ARCHIVE_TEXT_SEPARATOR = "\n\n---\n\n"

/** Thrown when an archive file cannot be read as a Singlenote archive. */
class ArchiveFormatException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Serializes notes into the versioned archive JSON.
 *
 * The shape is stable: `format`, `version` and a `notes` array. Each note keeps
 * its content and timestamps; `title` is the first line and exists for
 * readability, the importer ignores it. The entry marked `active` is the note
 * in the main view — the explicit marker keeps a restored active note (which
 * keeps its old `archivedAt`) from coming back as an archived one. Older files
 * without the marker fall back to the first entry with no archive time.
 */
fun buildArchiveJson(notes: List<Note>): String {
    val items = JSONArray()
    notes.forEach { note ->
        items.put(
            noteJson(note, active = note.state == Note.STATE_ACTIVE)
                .put("title", note.content.lineSequence().firstOrNull().orEmpty())
        )
    }
    return JSONObject()
        .put("format", ARCHIVE_FORMAT)
        .put("version", ARCHIVE_VERSION)
        .put("notes", items)
        .toString(2)
}

fun buildArchiveText(notes: List<Note>): String =
    notes.joinToString(ARCHIVE_TEXT_SEPARATOR) { it.content }

/**
 * Parses an archive export into notes.
 *
 * The entry marked `active` is the active note and the rest are archived; the
 * importer puts that entry back in the main view, so an export round-trips.
 * Legacy files without the marker treat the first entry with no archive time
 * as active. Throws [ArchiveFormatException] for malformed JSON, a foreign
 * format, an unsupported version or a note without content.
 */
fun parseArchiveJson(raw: String): List<Note> {
    val root = try {
        JSONObject(raw)
    } catch (e: JSONException) {
        throw ArchiveFormatException("the file is not valid JSON", e)
    }

    val format = root.optString("format", "")
    if (format != ARCHIVE_FORMAT) {
        throw ArchiveFormatException("unexpected format: $format")
    }
    val version = root.optInt("version", -1)
    if (version != ARCHIVE_VERSION) {
        throw ArchiveFormatException("unsupported archive version: $version")
    }

    val array = root.optJSONArray("notes")
        ?: throw ArchiveFormatException("the archive has no notes array")
    val notes = ArrayList<Note>(array.length())
    val activeFlags = ArrayList<Boolean?>(array.length())
    for (index in 0 until array.length()) {
        val obj = array.optJSONObject(index)
            ?: throw ArchiveFormatException("note $index is not an object")
        notes += try {
            noteFromJson(obj, "note $index")
        } catch (e: NoteJsonException) {
            throw ArchiveFormatException(e.message ?: "note $index is malformed", e.cause)
        }
        activeFlags += if (obj.has(NOTE_ACTIVE_FIELD)) obj.optBoolean(NOTE_ACTIVE_FIELD, false) else null
    }
    val hasExplicitMarkers = activeFlags.any { it != null }
    val activeIndex =
        if (hasExplicitMarkers) activeFlags.indexOfFirst { it == true }
        else notes.indexOfFirst { it.archivedAt == null }
    if (activeIndex >= 0) {
        notes[activeIndex] =
            notes[activeIndex].copy(state = Note.STATE_ACTIVE, activeSlot = Note.ACTIVE_SLOT)
    }
    return notes
}

/**
 * Parses a plain-text export: every block between two separators becomes an
 * archived note. Text exports have no timestamps or title metadata, so all
 * notes get [now] as their creation, update and archive time. A note that
 * happens to contain the separator is inherently ambiguous, the same way it
 * is in the exported text; use the JSON format when that matters.
 */
fun parseArchiveText(raw: String, now: Long = System.currentTimeMillis()): List<Note> {
    val normalized = raw.replace("\r\n", "\n").replace('\r', '\n')
    val contents = normalized.split(ARCHIVE_TEXT_SEPARATOR)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    if (contents.isEmpty()) throw ArchiveFormatException("the file has no notes")
    return contents.map { content ->
        Note(
            content = content,
            createdAt = now,
            updatedAt = now,
            archivedAt = now,
            state = Note.STATE_ARCHIVED,
        )
    }
}

fun isPlainTextArchive(raw: String): Boolean = !raw.trimStart().startsWith("{")

/**
 * Parses either export format. JSON is detected by its leading brace; a
 * malformed JSON file is rejected instead of being imported as one text note.
 */
fun parseArchive(raw: String, now: Long = System.currentTimeMillis()): List<Note> =
    if (isPlainTextArchive(raw)) parseArchiveText(raw, now) else parseArchiveJson(raw)

/** Result of filtering an import against the archive that is already stored. */
data class ImportFilterResult(val accepted: List<Note>, val skipped: Int)

/**
 * Drops notes that are already in the archive, and duplicates inside the
 * imported file itself. JSON notes are identified by content + creation time;
 * text backups carry no timestamps, so [matchContentOnly] identifies them by
 * content alone.
 */
fun filterDuplicateNotes(
    imported: List<Note>,
    existing: List<Note>,
    matchContentOnly: Boolean = false,
): ImportFilterResult {
    fun key(note: Note) =
        if (matchContentOnly) note.content else "${note.content}\u0000${note.createdAt}"

    val seen = existing.mapTo(mutableSetOf()) { key(it) }
    val accepted = mutableListOf<Note>()
    var skipped = 0
    imported.forEach { note ->
        if (seen.add(key(note))) accepted += note else skipped++
    }
    return ImportFilterResult(accepted, skipped)
}
