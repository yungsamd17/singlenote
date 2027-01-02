package com.yungsamd17.singlenote.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArchiveSwipeTest {
    private val metrics = ArchiveSwipeMetrics(
        baseMaxSlidePx = 120f,
        overDragPx = 40f,
        tickStepPx = 24f,
        restoreCommitPx = 80f,
        deleteCommitPx = 100f,
    )

    @Test
    fun swipeLatchesAtThresholdTicksOnceAndCancelsMonotonically() {
        var machine = ArchiveSwipeMachine()

        val first = machine.onDrag(30f, metrics)
        machine = first.machine
        assertEquals(ArchiveSwipeState.Swiping(1), machine.state)
        assertEquals(30f, first.displayMagnitude, 0.001f)
        assertEquals(1, first.offsetDirection)
        assertEquals(ArchiveSwipeHaptic.Tick, first.haptic)
        assertEquals(1, machine.lastTickZone)

        val second = machine.onDrag(60f, metrics)
        machine = second.machine
        assertEquals(ArchiveSwipeState.Swiping(1), machine.state)
        assertEquals(ArchiveSwipeHaptic.Tick, second.haptic)
        assertEquals(2, machine.lastTickZone)

        val latched = machine.onDrag(80f, metrics)
        machine = latched.machine
        assertEquals(ArchiveSwipeState.ThresholdHit(1), machine.state)
        assertEquals(80f, latched.displayMagnitude, 0.001f)
        assertEquals(ArchiveSwipeHaptic.Commit, latched.haptic)

        val pastThreshold = machine.onDrag(90f, metrics)
        machine = pastThreshold.machine
        assertEquals(ArchiveSwipeState.ThresholdHit(1), machine.state)
        assertEquals(83f, pastThreshold.displayMagnitude, 0.001f)
        assertNull(pastThreshold.haptic)

        val dropped = machine.onDrag(60f, metrics)
        machine = dropped.machine
        assertEquals(ArchiveSwipeState.Cancelled(1), machine.state)
        assertEquals(60f, dropped.displayMagnitude, 0.001f)
        assertEquals(60f, machine.cancelMaxMagnitude, 0.001f)
        assertNull(dropped.haptic)

        val pushedOut = machine.onDrag(100f, metrics)
        machine = pushedOut.machine
        assertEquals(ArchiveSwipeState.Cancelled(1), machine.state)
        assertEquals(60f, pushedOut.displayMagnitude, 0.001f)
        assertEquals(60f, machine.cancelMaxMagnitude, 0.001f)

        val retracted = machine.onDrag(20f, metrics)
        machine = retracted.machine
        assertEquals(20f, retracted.displayMagnitude, 0.001f)
        assertEquals(20f, machine.cancelMaxMagnitude, 0.001f)

        val pushedAgain = machine.onDrag(60f, metrics)
        assertEquals(20f, pushedAgain.displayMagnitude, 0.001f)
        assertNull(pushedAgain.machine.settle(60f, 2000f, 24f))
    }

    @Test
    fun crossingCentreBelowThresholdFollowsFingerWithSignedTicks() {
        val start = ArchiveSwipeMachine().startTouch(0f, 1f, 24f)

        val right = start.onDrag(30f, metrics)
        assertEquals(ArchiveSwipeState.Swiping(1), right.machine.state)
        assertEquals(ArchiveSwipeHaptic.Tick, right.haptic)

        val crossed = right.machine.onDrag(-10f, metrics)
        assertEquals(ArchiveSwipeState.Swiping(-1), crossed.machine.state)
        assertEquals(10f, crossed.displayMagnitude, 0.001f)
        assertEquals(-1, crossed.offsetDirection)
        assertEquals(ArchiveSwipeHaptic.Tick, crossed.haptic)
        assertEquals(0, crossed.machine.lastTickZone)

        val left = crossed.machine.onDrag(-30f, metrics)
        assertEquals(ArchiveSwipeState.Swiping(-1), left.machine.state)
        assertEquals(30f, left.displayMagnitude, 0.001f)
        assertEquals(-1, left.offsetDirection)
        assertEquals(ArchiveSwipeHaptic.Tick, left.haptic)
        assertEquals(-1, left.machine.lastTickZone)

        val further = left.machine.onDrag(-60f, metrics)
        assertEquals(-2, further.machine.lastTickZone)
        assertEquals(ArchiveSwipeHaptic.Tick, further.haptic)

        val latched = further.machine.onDrag(-100f, metrics)
        assertEquals(ArchiveSwipeState.ThresholdHit(-1), latched.machine.state)
        assertEquals(ArchiveSwipeHaptic.Commit, latched.haptic)
    }

    @Test
    fun latchedGestureCancelsThroughCentreAndNeverArmsTheOppositeAction() {
        val latched = ArchiveSwipeMachine().onDrag(80f, metrics).machine
        assertEquals(ArchiveSwipeState.ThresholdHit(1), latched.state)

        val cancelled = latched.onDrag(-30f, metrics)
        assertEquals(ArchiveSwipeState.Cancelled(1), cancelled.machine.state)
        assertEquals(0f, cancelled.displayMagnitude, 0.001f)
        assertEquals(0f, cancelled.machine.cancelMaxMagnitude, 0.001f)
        assertEquals(1, cancelled.offsetDirection)

        val opposite = cancelled.machine.onDrag(-120f, metrics)
        assertEquals(ArchiveSwipeState.Cancelled(1), opposite.machine.state)
        assertEquals(0f, opposite.displayMagnitude, 0.001f)
        assertEquals(1, opposite.offsetDirection)
        assertNull(opposite.machine.settle(-120f, -2000f, 24f))
    }

    @Test
    fun settleCommitsLatchedDirectionUnconditionally() {
        assertEquals(
            ArchiveSwipeCommit.Restore,
            ArchiveSwipeMachine(ArchiveSwipeState.ThresholdHit(1)).settle(0f, 0f, 24f),
        )
        assertEquals(
            ArchiveSwipeCommit.Delete,
            ArchiveSwipeMachine(ArchiveSwipeState.ThresholdHit(-1)).settle(0f, 0f, 24f),
        )
    }

    @Test
    fun flickFromSwipingOnlyCommitsOnItsOwnSide() {
        val restore = ArchiveSwipeMachine(ArchiveSwipeState.Swiping(1))
        assertEquals(ArchiveSwipeCommit.Restore, restore.settle(24f, 901f, 24f))
        assertNull(restore.settle(23.9f, 2000f, 24f))
        assertNull(restore.settle(60f, 900f, 24f))
        assertNull(restore.settle(-60f, 2000f, 24f))

        val delete = ArchiveSwipeMachine(ArchiveSwipeState.Swiping(-1))
        assertEquals(ArchiveSwipeCommit.Delete, delete.settle(-24f, -901f, 24f))
        assertNull(delete.settle(-23.9f, -2000f, 24f))
        assertNull(delete.settle(-60f, -900f, 24f))
        assertNull(delete.settle(60f, -2000f, 24f))

        assertNull(ArchiveSwipeMachine().settle(120f, 2000f, 24f))
    }

    @Test
    fun rtlMirrorsPhysicalAndLogicalSwipeDirections() {
        assertEquals(-100f, archiveSwipeLogicalOffset(100f, -1f), 0.001f)
        assertEquals(-80f, archiveSwipePhysicalOffset(1, 80f, -1f), 0.001f)
        assertEquals(100f, archiveSwipePhysicalOffset(-1, 100f, -1f), 0.001f)

        val logical = archiveSwipeLogicalOffset(100f, -1f)
        val step = ArchiveSwipeMachine().onDrag(logical, metrics)
        assertEquals(ArchiveSwipeState.ThresholdHit(-1), step.machine.state)
        assertEquals(ArchiveSwipeHaptic.Commit, step.haptic)
        assertEquals(
            100f,
            archiveSwipePhysicalOffset(step.offsetDirection, step.displayMagnitude, -1f),
            0.001f,
        )

        val touched = ArchiveSwipeMachine().startTouch(50f, -1f, 24f)
        assertEquals(ArchiveSwipeState.Idle, touched.state)
        assertEquals(-2, touched.lastTickZone)
    }

    @Test
    fun rubberBandResistsAndCapsEachSide() {
        assertEquals(80f, metrics.rubberBand(80f, 1), 0.001f)
        assertEquals(86f, metrics.rubberBand(100f, 1), 0.001f)
        assertEquals(120f, metrics.rubberBand(1000f, 1), 0.001f)
        assertEquals(100f, metrics.rubberBand(100f, -1), 0.001f)
        assertEquals(140f, metrics.rubberBand(1000f, -1), 0.001f)
        assertEquals(120f, metrics.maxSlideFor(1), 0.001f)
        assertEquals(140f, metrics.maxSlideFor(-1), 0.001f)
    }
}
