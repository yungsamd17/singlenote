package com.yungsamd17.singlenote.util

import android.os.SystemClock

/**
 * Timing and verdict for the splash logo.
 *
 * The platform splash carries the logo on every launch (visible from the
 * first instant) and dismisses at the first frame on normal and external
 * launches. Only a plain cold start heading for the intro holds it:
 * [shouldKeepOnScreen] keeps the splash up until onboarding is ready (the
 * startup appearance has arrived) and [MIN_HOLD_MS] has passed, then hands
 * over to the Compose logo inside onboarding, which settles into its
 * permanent brand position on the first page. Later launches and external
 * starts (widget, tile, shortcut, share, notification) never hold it, and
 * a reduced-motion first launch never asks for the Compose reveal either.
 *
 * On a slower device the startup appearance arrives later and onboarding
 * is composed later; [remainingHoldMs] is already 0 by then, so the same
 * reveal plays as soon as onboarding exists.
 *
 * Process-wide on purpose: an activity recreation (e.g. toggling the system
 * dark mode during the intro) must not restart the hold clock, and a
 * finished reveal must not replay. The clock is injectable for JVM tests,
 * like [StartupTrace]'s.
 */
class FirstLaunchSplash(
    private val clock: () -> Long = { SystemClock.uptimeMillis() },
) {
    @Volatile private var decided = false
    @Volatile private var showLogo = false
    @Volatile private var revealFinished = false
    private var installedAtMs: Long? = null

    /**
     * Records the starting-window install. The first install time wins
     * across recreations in the same process; an external start decides at
     * once that there is no logo to show.
     */
    @Synchronized
    fun install(externalStart: Boolean) {
        if (installedAtMs == null) installedAtMs = clock()
        if (externalStart) {
            decided = true
            showLogo = false
        }
    }

    /** The first composition's verdict: onboarding intro bound or not. */
    @Synchronized
    fun decide(showLogo: Boolean) {
        this.showLogo = showLogo
        decided = true
    }

    /** True only for a decided plain first launch still heading to onboarding. */
    @Synchronized
    fun shouldShowLogo(): Boolean = decided && showLogo

    /**
     * Hold the system splash: undecided launches wait for readiness (the
     * logo stays up over the startup gate instead of a blank window), an
     * onboarding-bound launch holds for the minimum, and every decided
     * non-onboarding launch releases at once.
     */
    @Synchronized
    fun shouldKeepOnScreen(): Boolean {
        if (installedAtMs == null) return false
        if (!decided) return true
        return showLogo && remainingHoldMs() > 0
    }

    /** Milliseconds left of the minimum logo hold; 0 once it has elapsed. */
    @Synchronized
    fun remainingHoldMs(): Long {
        val start = installedAtMs ?: return 0L
        return (MIN_HOLD_MS - (clock() - start).coerceAtLeast(0L)).coerceAtLeast(0L)
    }

    /** The logo has flown into the hero card (or must never replay). */
    @Synchronized
    fun markRevealFinished() {
        revealFinished = true
    }

    @Synchronized
    fun isRevealFinished(): Boolean = revealFinished

    companion object {
        /** Minimum time the centered logo rests before the reveal starts. */
        const val MIN_HOLD_MS = 900L
    }
}

/** The one splash decision for the process; activities only feed it facts. */
val firstLaunchSplash = FirstLaunchSplash()
