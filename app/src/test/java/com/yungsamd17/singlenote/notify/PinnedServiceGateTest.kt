package com.yungsamd17.singlenote.notify

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Covers the pinned-service start/stop gate: a stop requested while an FGS
 * start is still pending must never call stopService() (Android crashes the
 * app when a service is brought down before startForeground()), and the latest
 * start/stop request must win once the service has promoted itself.
 */
class PinnedServiceGateTest {

    @Test
    fun stopDuringAPendingStartIsDeferredUntilForeground() {
        val gate = PinnedServiceGate()

        assertTrue(gate.requestStart())
        // Must not call stopService() while startForeground() is still pending.
        assertFalse(gate.requestStop())
        // The service now promotes itself, then stops via stopSelf().
        assertTrue(gate.onForeground())
        // The deferred stop was already carried out: no second stopService().
        assertFalse(gate.requestStop())
    }

    @Test
    fun startWhileRunningIsNotRequestedAgain() {
        val gate = PinnedServiceGate()

        assertTrue(gate.requestStart())
        assertFalse(gate.onForeground())
        assertFalse(gate.requestStart())
        assertTrue(gate.requestStop())
    }

    @Test
    fun startCancelsAStopQueuedDuringTheSamePendingStart() {
        val gate = PinnedServiceGate()

        assertTrue(gate.requestStart())
        assertFalse(gate.requestStop())
        // User re-pinned before the service finished starting: stay up.
        assertFalse(gate.requestStart())
        assertFalse(gate.onForeground())
        assertTrue(gate.requestStop())
    }

    @Test
    fun stopAfterForegroundStopsOnce() {
        val gate = PinnedServiceGate()

        assertTrue(gate.requestStart())
        assertFalse(gate.onForeground())
        assertTrue(gate.requestStop())
        assertFalse(gate.requestStop())
    }

    @Test
    fun systemRestartIsTrackedOnceForeground() {
        val gate = PinnedServiceGate()

        // START_STICKY restart: no local requestStart() ran.
        assertFalse(gate.onForeground())
        assertTrue(gate.requestStop())
    }

    @Test
    fun failedStartCanBeRetried() {
        val gate = PinnedServiceGate()

        assertTrue(gate.requestStart())
        gate.startFailed()
        assertTrue(gate.requestStart())
        assertFalse(gate.onForeground())
    }

    @Test
    fun destroyClearsPendingState() {
        val gate = PinnedServiceGate()

        assertTrue(gate.requestStart())
        assertFalse(gate.requestStop())
        gate.onDestroyed()
        assertTrue(gate.requestStart())
        assertFalse(gate.onForeground())
        assertTrue(gate.requestStop())
    }
}
