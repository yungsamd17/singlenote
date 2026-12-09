package com.yungsamd17.singlenote.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * A backup is stale when scheduled backups are on and nothing has been
 * written for longer than this. The card tints its value and says so.
 */
const val BACKUP_STALE_DAYS = 7L

/** The two backup timestamps the Backup screen shows, both nullable. */
data class BackupTimestamps(
    val lastManualAt: Long?,
    val lastScheduledAt: Long?,
) {
    /**
     * The newer of the two, ignoring nulls. Not stored: it is derived
     * every time so the two sources can never disagree with the card.
     */
    val lastAnyAt: Long?
        get() = listOfNotNull(lastManualAt, lastScheduledAt).maxOrNull()

    /**
     * True when the newest backup came from the schedule. A tie counts as
     * scheduled, and a scheduled run with no manual backup at all counts
     * too (the manual value defaults to 0 in that comparison).
     */
    val lastAnyWasScheduled: Boolean
        get() = lastScheduledAt != null && lastScheduledAt >= (lastManualAt ?: 0L)
}

/**
 * Stale means the schedule is on and the newest backup — of either kind —
 * is older than [BACKUP_STALE_DAYS], or there is no backup at all while
 * the schedule has been on. A schedule that is off is never stale.
 */
fun isBackupStale(
    lastAnyAt: Long?,
    scheduledEnabled: Boolean,
    now: Long = System.currentTimeMillis(),
): Boolean {
    if (!scheduledEnabled) return false
    if (lastAnyAt == null) return true
    return now - lastAnyAt > TimeUnit.DAYS.toMillis(BACKUP_STALE_DAYS)
}

/**
 * The scheduled backup time from storage: the new key wins, and installs
 * from before the split — which only wrote the legacy
 * `auto_backup_last_at` key — keep their time through that fallback.
 * A stored zero or negative value means "never" and is ignored.
 */
fun migrateScheduledBackupTime(newValue: Long?, legacyValue: Long?): Long? =
    newValue?.takeIf { it > 0 } ?: legacyValue?.takeIf { it > 0 }

/** The localized pieces [formatBackupTime] and [formatNextBackupTime] need; the UI loads them from resources. */
data class BackupTimeStrings(
    val never: String,
    val today: String,
    val yesterday: String,
    val daysAgo: String,
    val tomorrow: String,
)

/**
 * Formats a backup timestamp for the Backup screen, in the device time
 * zone and locale:
 * - null -> [BackupTimeStrings.never]
 * - today -> "Today, HH:mm"
 * - yesterday -> "Yesterday, HH:mm"
 * - 2-6 days ago -> "N days ago"
 * - 7+ days ago -> "d MMM yyyy"
 *
 * A future timestamp is treated as today. [now] is a parameter (defaulting
 * to the current time) so the day boundaries are unit-testable.
 */
fun formatBackupTime(
    timestamp: Long?,
    now: Long = System.currentTimeMillis(),
    strings: BackupTimeStrings,
    locale: Locale = Locale.getDefault(),
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    timestamp ?: return strings.never
    // atZone().toLocalDate() instead of LocalDate.ofInstant(), which
    // needs API 34 (minSdk is 29).
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val date = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
    val time = DateTimeFormatter.ofPattern("HH:mm", locale)
        .format(Instant.ofEpochMilli(timestamp).atZone(zone))
    return when (val daysAgo = ChronoUnit.DAYS.between(date, today)) {
        0L -> String.format(locale, strings.today, time)
        1L -> String.format(locale, strings.yesterday, time)
        in 2L..6L -> String.format(locale, strings.daysAgo, daysAgo)
        else -> {
            // A future timestamp lands here with a negative day count; it
            // is still the newest backup, so show it as today instead.
            if (daysAgo < 0) return String.format(locale, strings.today, time)
            DateTimeFormatter.ofPattern("d MMM yyyy", locale).format(date)
        }
    }
}

/**
 * Formats a future timestamp for the scheduled row's "Next:" line, in the
 * device time zone and locale:
 * - today -> "Today, HH:mm"
 * - tomorrow -> "Tomorrow, HH:mm"
 * - 2-6 days ahead -> "EEE, HH:mm" (e.g. "Thu, 12:00")
 * - 7+ days ahead -> "d MMM yyyy"
 *
 * Unlike [formatBackupTime], a future timestamp is the point here, so the
 * days ahead are shown. A past timestamp is treated as today (the run is
 * due). [now] is a parameter so the day boundaries are unit-testable.
 */
fun formatNextBackupTime(
    timestamp: Long?,
    now: Long = System.currentTimeMillis(),
    strings: BackupTimeStrings,
    locale: Locale = Locale.getDefault(),
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    timestamp ?: return strings.never
    // atZone().toLocalDate() instead of LocalDate.ofInstant(), which
    // needs API 34 (minSdk is 29).
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val date = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
    val time = DateTimeFormatter.ofPattern("HH:mm", locale)
        .format(Instant.ofEpochMilli(timestamp).atZone(zone))
    return when (val daysAhead = ChronoUnit.DAYS.between(today, date)) {
        0L -> String.format(locale, strings.today, time)
        1L -> String.format(locale, strings.tomorrow, time)
        in 2L..6L ->
            DateTimeFormatter.ofPattern("EEE, HH:mm", locale)
                .format(Instant.ofEpochMilli(timestamp).atZone(zone))
        else -> {
            if (daysAhead < 0) return String.format(locale, strings.today, time)
            DateTimeFormatter.ofPattern("d MMM yyyy", locale).format(date)
        }
    }
}

/**
 * Label for a folder picked with the SAF tree picker, showing the folder
 * together with its parent when one exists: "Download/files".
 *
 * The tree URI looks like
 * `content://com.android.externalstorage.documents/tree/primary%3ADownload%2Ffiles`
 * whose document ID is `primary:Download/files`. Only the last two path
 * segments are shown, and the storage prefix (`primary:`) never is.
 * Returns null when the path cannot be resolved from the URI (a folder at
 * the storage root, a provider whose document ID is not a path, or a
 * malformed URI) so the caller can fall back to the display name.
 */
fun formatFolderLabel(treeUri: String?): String? {
    val documentId = extractTreeDocumentId(treeUri) ?: return null
    val colon = documentId.indexOf(':')
    if (colon < 0) return null
    val prefix = documentId.substring(0, colon)
    val path = documentId.substring(colon + 1)
    val segments = path.split('/').filter { it.isNotEmpty() }
    if (segments.isEmpty()) return null
    // A single segment from a provider other than primary storage is
    // usually an opaque id, not a folder name — leave that to the
    // display-name fallback. A path with a separator is a real path.
    if (prefix != "primary" && segments.size == 1) return null
    return segments.takeLast(2).joinToString("/")
}

/** The document ID inside a SAF tree URI, percent-decoded, or null. */
private fun extractTreeDocumentId(treeUri: String?): String? {
    if (treeUri.isNullOrBlank()) return null
    val encoded =
        if ("/tree/" in treeUri) {
            treeUri.substringAfter("/tree/").substringBefore('/')
        } else {
            treeUri
        }
    if (encoded.isBlank()) return null
    return decodePercentEncoded(encoded).takeIf { it.isNotBlank() }
}

/**
 * Decodes `%XX` sequences as UTF-8 bytes; a literal `+` stays a `+`.
 * The bytes are collected first and decoded once, so a multi-byte
 * character such as `á` (`%C3%A1`) comes back whole instead of as two
 * Latin-1 characters. An invalid `%XX` stays literal.
 */
private fun decodePercentEncoded(value: String): String {
    if ('%' !in value) return value
    val bytes = ArrayList<Byte>()
    var i = 0
    while (i < value.length) {
        val c = value[i]
        if (c == '%' && i + 2 < value.length) {
            val code = value.substring(i + 1, i + 3).toIntOrNull(16)
            if (code != null) {
                bytes += code.toByte()
                i += 3
                continue
            }
        }
        val codePoint = value.codePointAt(i)
        String(Character.toChars(codePoint)).toByteArray(Charsets.UTF_8).forEach { bytes += it }
        i += Character.charCount(codePoint)
    }
    return String(bytes.toByteArray(), Charsets.UTF_8)
}
