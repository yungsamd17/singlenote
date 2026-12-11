package com.yungsamd17.singlenote.util

import android.os.SystemClock

/**
 * Timing and verdict for the first-launch logo.
 *
 * The system splash is only a plain themed background (no logo — it can
 * appear before onboarding state is known) and dismisses at the first
 * frame on every launch. The logo is drawn in Compose only for a plain
 * cold start heading for the intro, rests at the center until
 * [MIN_HOLD_MS] has passed since install, then settles into its final
 * brand position on the first onboarding page. Later launches and
 * external starts (widget, tile, shortcut, share, notification) never
 * show it — they go straight to the editor. A reduced-motion first
 * launch never asks for the reveal either.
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
