package com.yungsamd17.singlenote.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StartupNoteCacheTest {

    @After
    fun tearDown() {
        StartupNoteCache.reset()
    }

    @Test
    fun holdsTheWarmUpNoteUntilConsumed() {
        StartupNoteCache.reset()
        assertFalse(StartupNoteCache.isLoaded())

        val note = Note(id = 1, content = "hello", createdAt = 1, updatedAt = 2)
        StartupNoteCache.put(note)

        assertTrue(StartupNoteCache.isLoaded())
        assertEquals(note, StartupNoteCache.get())
        StartupNoteCache.reset()
        assertFalse(StartupNoteCache.isLoaded())
    }

    @Test
    fun aWarmedEmptyDatabaseCountsAsLoaded() {
        StartupNoteCache.reset()

        StartupNoteCache.put(null)

        assertTrue(StartupNoteCache.isLoaded())
        assertNull(StartupNoteCache.get())
    }
}
