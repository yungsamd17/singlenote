package com.yungsamd17.singlenote.util

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Marker prefix for files written by scheduled backups, so manual exports are never pruned. */
const val AUTO_BACKUP_PREFIX = "singlenote-auto-"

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

/** UTC keeps file names sortable and stable across device time-zone changes. */
private fun autoBackupStamp(timestamp: Long): String =
    SimpleDateFormat("yyyy-MM-dd-HHmmss-SSS", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(java.util.Date(timestamp))

fun autoBackupFileName(timestamp: Long): String =
    "$AUTO_BACKUP_PREFIX${autoBackupStamp(timestamp)}.json"

private val AUTO_BACKUP_NAME = Regex("^${Regex.escape(AUTO_BACKUP_PREFIX)}\\d{4}-\\d{2}-\\d{2}-\\d{6}-\\d{3}\\.json$")

fun isAutoBackupFileName(name: String): Boolean = AUTO_BACKUP_NAME.matches(name)

/**
 * Newest first, then everything past [keep] is safe to delete. Callers compare
 * display names (stable) and map them back to document ids only at delete time.
 */
fun autoBackupNamesToDelete(names: List<String>, keep: Int = AUTO_BACKUP_KEEP): List<String> =
    names.filter(::isAutoBackupFileName).sortedDescending().drop(keep.coerceAtLeast(0))
