package com.yungsamd17.singlenote.data

import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Moves the note database from plaintext SQLite to the encrypted format once.
 *
 * The plaintext file is never deleted until the encrypted copy has been
 * reopened and verified, and every failure path puts the original back: an
 * interrupted migration must cost neither the notes nor the ability to start
 * the app. SQLCipher files carry no SQLite header, so [isPlaintext] is also the
 * "already migrated" check.
 */
internal object DatabaseEncryption {

    const val DATABASE_NAME = "singlenote.db"
    private const val MIGRATION_COPY_NAME = "singlenote-migrating.db"
    private const val PLAINTEXT_COPY_SUFFIX = ".plaintext"
    private val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

    /** True when [file] is a SQLite database in the clear. */
    fun isPlaintext(file: File): Boolean =
        file.isFile &&
            runCatching {
                file.inputStream().use { input ->
                    val header = ByteArray(SQLITE_HEADER.size)
                    input.read(header) == header.size &&
                        header.contentEquals(SQLITE_HEADER)
                }
            }.getOrDefault(false)

    /**
     * Migrates the app database if it is still plaintext. Safe to call on
     * every launch: an encrypted file has no SQLite header and returns here.
     */
    fun migrateIfNeeded(
        context: Context,
        sourceFactory: SupportSQLiteOpenHelper.Factory,
        targetFactory: SupportSQLiteOpenHelper.Factory,
    ) {
        val file = context.getDatabasePath(DATABASE_NAME)
        if (!isPlaintext(file)) return
        runBlocking { migrate(context, file, sourceFactory, targetFactory) }
    }

    /**
     * Copies every row from [sourceFactory]'s database into one opened with
     * [targetFactory], verifies the copy, then swaps it in. The factories are
     * parameters so the same safe path serves plaintext → encrypted and
     * legacy-key → raw-key, and so JVM tests can run it against the framework
     * SQLite stack while production passes SQLCipher's factories.
     */
    @VisibleForTesting
    internal suspend fun migrate(
        context: Context,
        file: File,
        sourceFactory: SupportSQLiteOpenHelper.Factory,
        targetFactory: SupportSQLiteOpenHelper.Factory,
    ) {
        val copy = context.getDatabasePath(MIGRATION_COPY_NAME)
        val plaintextCopy = File(file.path + PLAINTEXT_COPY_SUFFIX)
        deleteDatabaseFiles(copy)
        deleteDatabaseFiles(plaintextCopy)

        val active: Note?
        val archived: List<Note>
        val source =
            Room.databaseBuilder(context, AppDatabase::class.java, DATABASE_NAME)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .openHelperFactory(sourceFactory)
                .build()
        try {
            active = source.noteDao().getActive()
            archived = source.noteDao().observeArchived().first()
        } finally {
            source.close()
        }

        var swapped = false
        try {
            val target =
                Room.databaseBuilder(context, AppDatabase::class.java, MIGRATION_COPY_NAME)
                    .openHelperFactory(targetFactory)
                    .build()
            try {
                val dao = target.noteDao()
                // Archived rows first: the active row holds the unique
                // activeSlot, so it goes in last.
                archived.forEach { dao.insert(it) }
                active?.let { dao.insert(it) }
            } finally {
                target.close()
            }

            // Reopen the copy before touching the original: a key or file
            // problem must surface while the plaintext database is intact.
            val check =
                Room.databaseBuilder(context, AppDatabase::class.java, MIGRATION_COPY_NAME)
                    .openHelperFactory(targetFactory)
                    .build()
            val copiedActive: Note?
            val copiedArchived: List<Note>
            try {
                copiedActive = check.noteDao().getActive()
                copiedArchived = check.noteDao().observeArchived().first()
            } finally {
                check.close()
            }
            check(copiedActive == active && copiedArchived == archived) {
                "The encrypted copy does not match the original"
            }

            moveDatabase(file, plaintextCopy)
            if (!copy.renameTo(file)) {
                moveDatabase(plaintextCopy, file)
                error("Could not move the encrypted database into place")
            }
            swapped = true
            deleteSidecars(file)

            // Final proof under the real name, still with the plaintext copy
            // on disk.
            val migrated =
                Room.databaseBuilder(context, AppDatabase::class.java, DATABASE_NAME)
                    .openHelperFactory(targetFactory)
                    .build()
            try {
                check(migrated.noteDao().getActive() == active) {
                    "The migrated database does not open"
                }
            } finally {
                migrated.close()
            }
            deleteDatabaseFiles(plaintextCopy)
        } catch (error: Throwable) {
            deleteDatabaseFiles(copy)
            if (swapped) {
                deleteDatabaseFiles(file)
                moveDatabase(plaintextCopy, file)
            } else if (!file.exists() && plaintextCopy.exists()) {
                moveDatabase(plaintextCopy, file)
            }
            throw error
        }
    }

    /** Renames a database together with its journal/WAL sidecars. */
    private fun moveDatabase(from: File, to: File) {
        check(from.renameTo(to)) { "Could not move ${from.name}" }
        listOf("-wal", "-shm", "-journal").forEach { suffix ->
            val sidecar = File(from.path + suffix)
            if (sidecar.exists()) sidecar.renameTo(File(to.path + suffix))
        }
    }

    private fun deleteDatabaseFiles(file: File) {
        file.delete()
        deleteSidecars(file)
    }

    private fun deleteSidecars(file: File) {
        listOf("-wal", "-shm", "-journal").forEach { File(file.path + it).delete() }
    }
}
