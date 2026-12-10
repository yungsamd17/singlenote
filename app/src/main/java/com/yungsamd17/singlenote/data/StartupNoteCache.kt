package com.yungsamd17.singlenote.data

/**
 * The active note read during database warm-up, before the first composition.
 *
 * The editor adopts it synchronously instead of waiting for its own query round
 * trip; the Room flow still runs afterwards and corrects it if anything changed.
 * It is consumed once per process: a later ViewModel waits for the flow.
 */
object StartupNoteCache {
    @Volatile private var loaded = false
    @Volatile private var note: Note? = null

    fun put(value: Note?) {
        note = value
        loaded = true
    }

    fun isLoaded(): Boolean = loaded

    fun get(): Note? = note

    fun reset() {
        loaded = false
        note = null
    }
}
