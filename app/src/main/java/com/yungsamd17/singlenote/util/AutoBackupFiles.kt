package com.yungsamd17.singlenote.util

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Marker prefix for files written by scheduled backups, so manual exports are never pruned. */
const val SCHEDULED_BACKUP_PREFIX = "singlenote-scheduled-"

/** Marker prefix for files written by a manual "Create backup". */
const val MANUAL_BACKUP_PREFIX = "singlenote-manual-"

/**
 * The prefix scheduled backups used before they were renamed to
 * "scheduled": old files keep it, and pruning still recognizes them.
 */
const val LEGACY_AUTO_BACKUP_PREFIX = "singlenote-auto-"

/** How many scheduled backups to keep in the chosen folder. */
const val AUTO_BACKUP_KEEP = 7

const val AUTO_BACKUP_OFF = "off"
const val AUTO_BACKUP_DAILY = "daily"
const val AUTO_BACKUP_WEEKLY = "weekly"
const val AUTO_BACKUP_MONTHLY = "monthly"
const val AUTO_BACKUP_CUSTOM = "custom"

val AUTO_BACKUP_FREQUENCIES =
    listOf(AUTO_BACKUP_DAILY, AUTO_BACKUP_WEEKLY, AUTO_BACKUP_MONTHLY, AUTO_BACKUP_CUSTOM)

const val AUTO_UNIT_HOURS = "hours"
const val AUTO_UNIT_DAYS = "days"
const val AUTO_UNIT_WEEKS = "weeks"
const val AUTO_UNIT_MONTHS = "months"

val AUTO_BACKUP_UNITS =
    listOf(AUTO_UNIT_HOURS, AUTO_UNIT_DAYS, AUTO_UNIT_WEEKS, AUTO_UNIT_MONTHS)

/** WorkManager's minimum periodic interval is 15 minutes. */
const val AUTO_BACKUP_MIN_MINUTES = 15L

/** Interval in minutes, or null when scheduled backups are off. */
fun autoBackupIntervalMinutes(
    frequency: String,
    customValue: Int = 1,
    customUnit: String = AUTO_UNIT_DAYS,
): Long? {
    val minutesPerUnit =
        when (customUnit) {
            AUTO_UNIT_HOURS -> 60L
            AUTO_UNIT_DAYS -> 1440L
            AUTO_UNIT_WEEKS -> 10080L
            else -> 43200L
        }
    return when (frequency) {
        AUTO_BACKUP_DAILY -> 1440L
        AUTO_BACKUP_WEEKLY -> 10080L
        AUTO_BACKUP_MONTHLY -> 43200L
        AUTO_BACKUP_CUSTOM ->
            (customValue.coerceAtLeast(1).toLong() * minutesPerUnit)
                .coerceAtLeast(AUTO_BACKUP_MIN_MINUTES)
        else -> null
    }
}

/**
 * UTC keeps file names sortable and stable across device time-zone changes.
 * Milliseconds keep two saves in the same second distinct, so a repeated
 * save never suggests the same name.
 */
private fun backupStamp(timestamp: Long): String =
    SimpleDateFormat("yyyy-MM-dd-HHmmss-SSS", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(java.util.Date(timestamp))

/** e.g. `singlenote-scheduled-2026-12-08-224800-123.json`. */
fun autoBackupFileName(timestamp: Long): String =
    "$SCHEDULED_BACKUP_PREFIX${backupStamp(timestamp)}.json"

/** e.g. `singlenote-manual-2026-12-08-224800-123.json`. */
fun manualBackupFileName(timestamp: Long): String =
    "$MANUAL_BACKUP_PREFIX${backupStamp(timestamp)}.json"

/** Marker prefix for notes-only exports (JSON or plain text). */
const val NOTES_EXPORT_PREFIX = "singlenote-notes-"

/** e.g. `singlenote-notes-2026-12-08-224800-123.json` or `….txt`. */
fun notesExportFileName(timestamp: Long, json: Boolean): String =
    "$NOTES_EXPORT_PREFIX${backupStamp(timestamp)}.${if (json) "json" else "txt"}"

private val AUTO_BACKUP_NAME =
    Regex(
        "^(?:${Regex.escape(SCHEDULED_BACKUP_PREFIX)}|${Regex.escape(LEGACY_AUTO_BACKUP_PREFIX)})" +
            "(\\d{4}-\\d{2}-\\d{2}-\\d{6}-\\d{3})\\.json$",
    )

/** True for scheduled backups, including ones written under the old `auto` prefix. */
fun isAutoBackupFileName(name: String): Boolean = AUTO_BACKUP_NAME.matches(name)

/** The UTC stamp inside a scheduled backup name, or null when it is not one. */
fun autoBackupStampOf(name: String): String? = AUTO_BACKUP_NAME.find(name)?.groupValues?.getOrNull(1)

/**
 * Newest first, then everything past [keep] is safe to delete. Callers compare
 * display names (stable) and map them back to document ids only at delete time.
 * The sort uses the stamp, not the whole name, so files written under the
 * old `auto` prefix still sort by their date next to the new `scheduled` ones.
 */
fun autoBackupNamesToDelete(names: List<String>, keep: Int = AUTO_BACKUP_KEEP): List<String> =
    names.filter(::isAutoBackupFileName)
        .sortedByDescending { autoBackupStampOf(it) }
        .drop(keep.coerceAtLeast(0))
