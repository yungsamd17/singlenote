package com.yungsamd17.singlenote.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatabaseEncryptionTest {

    private lateinit var context: Context
    private lateinit var databaseFile: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        databaseFile = context.getDatabasePath(DatabaseEncryption.DATABASE_NAME)
        deleteFiles()
    }

    @After
    fun tearDown() {
        deleteFiles()
    }

    private fun deleteFiles() {
        listOf(databaseFile, File(databaseFile.path + ".plaintext")).forEach { file ->
            file.delete()
            listOf("-wal", "-shm", "-journal").forEach { suffix ->
                File(file.path + suffix).delete()
            }
        }
        context.deleteDatabase("singlenote-migrating.db")
    }

    private fun createPlaintextDatabase(active: Note?, archived: List<Note>) {
        val database =
            Room.databaseBuilder(context, AppDatabase::class.java, DatabaseEncryption.DATABASE_NAME)
                .build()
        try {
            val dao = database.noteDao()
            runBlocking {
                archived.forEach { dao.insert(it) }
                active?.let { dao.insert(it) }
            }
        } finally {
            database.close()
        }
    }

    private fun readNotes(): Pair<Note?, List<Note>> =
        Room.databaseBuilder(context, AppDatabase::class.java, DatabaseEncryption.DATABASE_NAME)
            .build()
            .let { database ->
                try {
                    runBlocking { database.noteDao().getActive() to database.noteDao().observeArchived().first() }
                } finally {
                    database.close()
                }
            }

    private fun activeNote() = Note(id = 1, content = "active", createdAt = 10, updatedAt = 20)

    private fun archivedNotes() =
        listOf(
            Note(
                id = 3,
                content = "newer",
                createdAt = 50,
                updatedAt = 60,
                state = Note.STATE_ARCHIVED,
                activeSlot = null,
            ),
            Note(
                id = 2,
                content = "older",
                createdAt = 30,
                updatedAt = 40,
                state = Note.STATE_ARCHIVED,
                activeSlot = null,
            ),
        )

    @Test
    fun migratesEveryRowAndRemovesThePlaintextCopy() {
        createPlaintextDatabase(activeNote(), archivedNotes())
        assertTrue(DatabaseEncryption.isPlaintext(databaseFile))

        // The framework factory stands in for SQLCipher on the JVM: the copy,
        // verification and swap logic is the same, only the engine differs.
        DatabaseEncryption.migrateIfNeeded(
            context,
            FrameworkSQLiteOpenHelperFactory(),
            FrameworkSQLiteOpenHelperFactory(),
        )

        assertEquals(activeNote(), readNotes().first)
        assertEquals(archivedNotes(), readNotes().second)
        assertFalse(File(databaseFile.path + ".plaintext").exists())
        assertFalse(context.getDatabasePath("singlenote-migrating.db").exists())
    }

    @Test
    fun keepsTheOriginalWhenTheCopyCannotBeOpened() {
        createPlaintextDatabase(activeNote(), archivedNotes())

        val error = runCatching {
            runBlocking {
                DatabaseEncryption.migrate(
                    context,
                    databaseFile,
                    FrameworkSQLiteOpenHelperFactory(),
                    FailingFactory,
                )
            }
        }.exceptionOrNull()

        assertNotNull(error)
        assertEquals(activeNote(), readNotes().first)
        assertEquals(archivedNotes(), readNotes().second)
        assertFalse(context.getDatabasePath("singlenote-migrating.db").exists())
    }

    @Test
    fun ignoresAFileThatIsNotPlaintextSqlite() {
        databaseFile.parentFile?.mkdirs()
        val encryptedLooking = ByteArray(64) { (it * 7).toByte() }
        databaseFile.writeBytes(encryptedLooking)

        // A failing factory proves no migration was attempted.
        DatabaseEncryption.migrateIfNeeded(
            context,
            FrameworkSQLiteOpenHelperFactory(),
            FailingFactory,
        )

        assertFalse(DatabaseEncryption.isPlaintext(databaseFile))
        assertTrue(encryptedLooking.contentEquals(databaseFile.readBytes()))
    }

    private object FailingFactory : SupportSQLiteOpenHelper.Factory {
        override fun create(
            configuration: SupportSQLiteOpenHelper.Configuration,
        ): SupportSQLiteOpenHelper =
            object : SupportSQLiteOpenHelper {
                override val databaseName: String? = configuration.name

                override val writableDatabase: SupportSQLiteDatabase
                    get() = error("copy cannot be opened")

                override val readableDatabase: SupportSQLiteDatabase
                    get() = error("copy cannot be opened")

                override fun setWriteAheadLoggingEnabled(enabled: Boolean) = Unit

                override fun close() = Unit
            }
    }
}
