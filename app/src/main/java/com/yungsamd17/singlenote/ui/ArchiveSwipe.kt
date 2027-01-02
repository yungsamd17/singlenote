package com.yungsamd17.singlenote.ui

import kotlin.math.abs
import kotlin.math.min

/** Fraction of finger travel past the commit point that still moves the card. */
private const val ARCHIVE_SWIPE_RESISTANCE = 0.3f

/** A short, fast flick past this speed also commits, like a fling. */
private const val ARCHIVE_SWIPE_FLICK_PX_PER_SEC = 900f

/**
 * A swipe stays in [Swiping] below the threshold, following the finger freely
 * across the centre so the side under the finger (Restore or Delete) fades in
 * and out with the offset. Reaching that side's commit point moves into
 * [ThresholdHit], which latches [ArchiveSwipeState.direction] for the rest of
 * the gesture. Dragging back inside the threshold or through the centre then
 * moves into [Cancelled], which keeps revealing only the original side while
 * it retracts and can never arm the opposite action. [direction] is +1 for
 * Restore and -1 for Delete.
 */
internal sealed interface ArchiveSwipeState {
    val direction: Int

    data object Idle : ArchiveSwipeState {
        override val direction: Int get() = 0
    }

    data class Swiping(override val direction: Int) : ArchiveSwipeState

    data class ThresholdHit(override val direction: Int) : ArchiveSwipeState

    data class Cancelled(override val direction: Int) : ArchiveSwipeState
}

/** Haptic feedback requested by one drag step. */
internal enum class ArchiveSwipeHaptic { Tick, Commit }

/** The action a release commits: Restore on the start side, Delete on the end side. */
internal enum class ArchiveSwipeCommit { Restore, Delete }

/**
 * Pixel distances for one row's swipe. Commit distances are measured from the
 * widest label on that side, so the action row is fully visible at the
 * threshold in every locale and font scale.
 */
internal data class ArchiveSwipeMetrics(
    val baseMaxSlidePx: Float,
    val overDragPx: Float,
    val tickStepPx: Float,
    val restoreCommitPx: Float,
    val deleteCommitPx: Float,
) {
    fun commitFor(direction: Int): Float =
        if (direction > 0) restoreCommitPx else deleteCommitPx

    fun maxSlideFor(direction: Int): Float =
        maxOf(baseMaxSlidePx, commitFor(direction) + overDragPx)

    fun rubberBand(magnitude: Float, direction: Int): Float {
        val commit = commitFor(direction)
        return if (magnitude <= commit) {
            magnitude
        } else {
            min(commit + (magnitude - commit) * ARCHIVE_SWIPE_RESISTANCE, maxSlideFor(direction))
        }
    }

    fun tickZone(direction: Int, magnitude: Float): Int =
        if (direction == 0) 0 else (magnitude / tickStepPx).toInt() * direction
}

/**
 * Immutable drag state for one touch gesture. [cancelMaxMagnitude] caps how
 * far a cancelled gesture may retract/store the original side, and
 * [lastTickZone] keeps the haptic ticks signed by the side under the finger.
 */
internal data class ArchiveSwipeMachine(
    val state: ArchiveSwipeState = ArchiveSwipeState.Idle,
    val cancelMaxMagnitude: Float = 0f,
    val lastTickZone: Int = 0,
)

/** Result of applying one drag delta: the next machine state and its visual/haptic output. */
internal data class ArchiveSwipeStep(
    val machine: ArchiveSwipeMachine,
    val displayMagnitude: Float,
    val offsetDirection: Int,
    val haptic: ArchiveSwipeHaptic? = null,
)

internal fun archiveSwipeDirection(logicalOffset: Float): Int = when {
    logicalOffset > 0f -> 1
    logicalOffset < 0f -> -1
    else -> 0
}

/** Maps a physical drag/draw offset to logical swipe space, mirroring for RTL. */
internal fun archiveSwipeLogicalOffset(physicalOffsetPx: Float, dirSign: Float): Float =
    physicalOffsetPx * dirSign

/** Maps logical swipe direction/magnitude back to the physical visual offset. */
internal fun archiveSwipePhysicalOffset(
    offsetDirection: Int,
    displayMagnitude: Float,
    dirSign: Float,
): Float = offsetDirection * displayMagnitude * dirSign

/**
 * Starts a fresh gesture, keeping the residual visual offset (if a spring was
 * still settling when the finger went down) and seeding the first tick zone
 * from the side under the finger.
 */
internal fun ArchiveSwipeMachine.startTouch(
    displayOffsetPx: Float,
    dirSign: Float,
    tickStepPx: Float,
): ArchiveSwipeMachine {
    val logicalOffset = archiveSwipeLogicalOffset(displayOffsetPx, dirSign)
    val direction = archiveSwipeDirection(logicalOffset)
    val zone = if (direction == 0) 0 else (abs(displayOffsetPx) / tickStepPx).toInt() * direction
    return ArchiveSwipeMachine(
        state = ArchiveSwipeState.Idle,
        cancelMaxMagnitude = 0f,
        lastTickZone = zone,
    )
}

/**
 * Advances the swipe state machine for [logicalRaw] finger offset (signed in
 * logical direction: positive Restore, negative Delete).
 */
internal fun ArchiveSwipeMachine.onDrag(
    logicalRaw: Float,
    metrics: ArchiveSwipeMetrics,
): ArchiveSwipeStep {
    val currentDirection = archiveSwipeDirection(logicalRaw)
    val workingState = if (state is ArchiveSwipeState.Idle && currentDirection != 0) {
        ArchiveSwipeState.Swiping(currentDirection)
    } else {
        state
    }
    var nextState: ArchiveSwipeState = workingState
    var displayMagnitude = 0f
    var offsetDirection = currentDirection
    var feedback: ArchiveSwipeHaptic? = null
    var nextCancelMax = cancelMaxMagnitude
    var nextLastTickZone = lastTickZone

    when (workingState) {
        is ArchiveSwipeState.Swiping -> {
            if (currentDirection == 0) {
                // Passing through centre stays neutral for an instant;
                // the next delta continues smoothly on the opposite side.
                nextState = ArchiveSwipeState.Swiping(0)
                offsetDirection = 0
                nextLastTickZone = 0
            } else {
                val projected = metrics.rubberBand(abs(logicalRaw), currentDirection)
                val zone = metrics.tickZone(currentDirection, projected)
                if (projected >= metrics.commitFor(currentDirection)) {
                    nextState = ArchiveSwipeState.ThresholdHit(currentDirection)
                    displayMagnitude = projected
                    nextLastTickZone = zone
                    feedback = ArchiveSwipeHaptic.Commit
                } else {
                    nextState = ArchiveSwipeState.Swiping(currentDirection)
                    displayMagnitude = projected
                    if (zone != lastTickZone) {
                        nextLastTickZone = zone
                        feedback = ArchiveSwipeHaptic.Tick
                    }
                }
            }
        }
        is ArchiveSwipeState.ThresholdHit -> {
            val direction = workingState.direction
            val alongRaw = logicalRaw * direction
            offsetDirection = direction
            if (alongRaw <= 0f) {
                // Swiped back through the center: cancel for the rest
                // of this gesture, whichever side the finger is on.
                nextState = ArchiveSwipeState.Cancelled(direction)
                nextCancelMax = 0f
                displayMagnitude = 0f
                nextLastTickZone = 0
            } else {
                val projected = metrics.rubberBand(alongRaw, direction)
                if (projected < metrics.commitFor(direction)) {
                    // Dropped back inside the threshold: the gesture is
                    // cancelled for good even if it is pushed out again.
                    nextState = ArchiveSwipeState.Cancelled(direction)
                    nextCancelMax = projected
                    displayMagnitude = projected
                    nextLastTickZone = metrics.tickZone(direction, projected)
                } else {
                    displayMagnitude = projected
                    val zone = metrics.tickZone(direction, projected)
                    if (zone != lastTickZone) {
                        nextLastTickZone = zone
                        feedback = ArchiveSwipeHaptic.Tick
                    }
                }
            }
        }
        is ArchiveSwipeState.Cancelled -> {
            val direction = workingState.direction
            val alongRaw = logicalRaw * direction
            val projected = if (alongRaw > 0f) {
                metrics.rubberBand(alongRaw, direction)
            } else {
                0f
            }
            val limited = min(projected, cancelMaxMagnitude)
            nextCancelMax = limited
            displayMagnitude = limited
            offsetDirection = direction
        }
        ArchiveSwipeState.Idle -> Unit
    }

    return ArchiveSwipeStep(
        machine = ArchiveSwipeMachine(
            state = nextState,
            cancelMaxMagnitude = nextCancelMax,
            lastTickZone = nextLastTickZone,
        ),
        displayMagnitude = displayMagnitude,
        offsetDirection = offsetDirection,
        haptic = feedback,
    )
}

/**
 * Decides whether releasing the gesture commits an action. A latched
 * [ArchiveSwipeState.ThresholdHit] commits its direction unconditionally: the
 * state machine only stays latched while the finger is still past the commit
 * point, and the visual offset can trail the last raw delta. Below the
 * threshold only a same-side flick commits, and [ArchiveSwipeState.Cancelled]
 * never arms anything.
 */
internal fun ArchiveSwipeMachine.settle(
    logicalRaw: Float,
    logicalVelocity: Float,
    tickStepPx: Float,
): ArchiveSwipeCommit? {
    val current = state
    return when {
        current is ArchiveSwipeState.ThresholdHit && current.direction == 1 ->
            ArchiveSwipeCommit.Restore
        current is ArchiveSwipeState.ThresholdHit && current.direction == -1 ->
            ArchiveSwipeCommit.Delete
        current is ArchiveSwipeState.Swiping && logicalRaw > 0f &&
            abs(logicalRaw) >= tickStepPx && logicalVelocity > ARCHIVE_SWIPE_FLICK_PX_PER_SEC ->
            ArchiveSwipeCommit.Restore
        current is ArchiveSwipeState.Swiping && logicalRaw < 0f &&
            abs(logicalRaw) >= tickStepPx && logicalVelocity < -ARCHIVE_SWIPE_FLICK_PX_PER_SEC ->
            ArchiveSwipeCommit.Delete
        else -> null
    }
}
