package com.yungsamd17.singlenote.util

import com.yungsamd17.singlenote.data.Note
import org.json.JSONException
import org.json.JSONObject

/** Marker written on archive JSON entries so the active note survives a round trip. */
internal const val NOTE_ACTIVE_FIELD = "active"

/** Shared note fields written by both the archive and the full-backup JSON. */
internal fun noteJson(note: Note, active: Boolean? = null): JSONObject {
    val json =
        JSONObject()
            .put("content", note.content)
            .put("createdAt", note.createdAt)
            .put("updatedAt", note.updatedAt)
            .put("editedAt", note.editedAt ?: JSONObject.NULL)
            .put("archivedAt", note.archivedAt ?: JSONObject.NULL)
    if (active != null) json.put(NOTE_ACTIVE_FIELD, active)
    return json
}

/** Raised when a note entry is missing required fields or has malformed values. */
internal class NoteJsonException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Reads a note entry shared by the archive and full-backup formats. The
 * returned note is archived; callers promote the active entry themselves.
 */
internal fun noteFromJson(json: JSONObject, label: String): Note {
    if (!json.has("content")) throw NoteJsonException("$label has no content")
    if (!json.has("createdAt") || !json.has("updatedAt")) {
        throw NoteJsonException("$label has no timestamps")
    }
    return try {
        Note(
            content = json.getString("content"),
            createdAt = json.getLong("createdAt"),
            updatedAt = json.getLong("updatedAt"),
            editedAt = if (json.isNull("editedAt")) null else json.getLong("editedAt"),
            archivedAt = if (json.isNull("archivedAt")) null else json.getLong("archivedAt"),
            state = Note.STATE_ARCHIVED,
        )
    } catch (e: JSONException) {
        throw NoteJsonException("$label is malformed", e)
    }
}
