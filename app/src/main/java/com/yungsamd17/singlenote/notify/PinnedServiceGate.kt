package com.yungsamd17.singlenote.notify

/**
 * Tracks the pinned foreground service across its asynchronous start.
 *
 * `startForegroundService()` only requests a start; the service's
 * `onStartCommand()` — and its required `startForeground()` call — arrives
 * later on the main thread. Android crashes the app if a service is brought
 * down while it is still waiting for that call
 * (`ForegroundServiceDidNotStartInTimeException`, "Bringing down service while
 * still waiting for start foreground"), so a stop requested in that window has
 * to be deferred until the service has promoted itself. A stop that arrives
 * before a pending start, or a start that arrives before a pending stop, is
 * collapsed into the latest request.
 *
 * Pure state machine so the ordering rules can be tested on the JVM; the
 * service calls it under its own lock next to the real Android start/stop
 * calls.
 */
internal class PinnedServiceGate {

    private var running = false
    private var startPending = false
    private var stopPending = false

    /** Returns true when the caller should call `startForegroundService()`. */
    @Synchronized
    fun requestStart(): Boolean {
        if (startPending || running) {
            // Already up or on its way: a stop queued while starting is stale.
            stopPending = false
            return false
        }
        startPending = true
        stopPending = false
        return true
    }

    /** Returns true when the caller should call `stopService()` right now. */
    @Synchronized
    fun requestStop(): Boolean {
        if (startPending) {
            // The service has not called startForeground() yet; stopping it
            // now would crash the app. Let onForeground() handle the stop.
            stopPending = true
            return false
        }
        if (!running) return false
        running = false
        return true
    }

    /** The service failed to start (e.g. background start restriction). */
    @Synchronized
    fun startFailed() {
        startPending = false
        stopPending = false
    }

    /**
     * Called after the service has called `startForeground()`.
     * Returns true when a stop was requested while the start was pending, so
     * the service should stop itself now that the foreground start is valid.
     */
    @Synchronized
    fun onForeground(): Boolean {
        startPending = false
        running = true
        val stop = stopPending
        stopPending = false
        if (stop) running = false
        return stop
    }

    /** Called when the service is destroyed. */
    @Synchronized
    fun onDestroyed() {
        running = false
        startPending = false
        stopPending = false
    }
}
