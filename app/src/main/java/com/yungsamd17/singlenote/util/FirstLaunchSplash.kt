package com.yungsamd17.singlenote.util

import android.os.SystemClock

/**
 * Timing and verdict for the splash logo, and for how the splash exits.
 *
 * The platform splash carries the logo on every launch, visible from the
 * first instant. A plain, decided, non-onboarding launch fades the splash
 * view out over the editor once loading is done and the editor's first
 * frame is drawn ([shouldFadeOnExit], [EXIT_FADE_MS]/[EXIT_LOGO_SCALE] in
 * `MainActivity`'s exit listener); nothing is held or delayed to make that
 * fade happen. Every other exit stays instant: a plain onboarding-bound
 * launch hands over to the Compose logo at the same size and place (a fade
 * would double-fade and ghost it), external starts (widget, tile,
 * shortcut, share, notification) land straight on their destination, and a
 * reduced-motion launch never animates the splash away.
 *
 * Only a plain cold start heading for the intro holds the splash:
 * [shouldKeepOnScreen] keeps it up until onboarding is ready (the startup
 * appearance has arrived) and [MIN_HOLD_MS] has passed, then hands over to
 * the Compose logo inside onboarding, which settles into its permanent
 * brand position on the first page. Later launches and external starts
 * never hold it, and a reduced-motion first launch never asks for the
 * Compose reveal either.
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
    @Volatile private var external = false
    @Volatile private var reducedMotion = false
    private var installedAtMs: Long? = null

    /**
     * Records the starting-window install. The first install time wins
     * across recreations in the same process; an external start decides at
     * once that there is no logo to show. The external and reduced-motion
     * facts are sticky for the same reason: a recreation mid-launch must
     * not suddenly turn an instant exit into a fade (or vice versa).
     */
    @Synchronized
    fun install(externalStart: Boolean, reducedMotion: Boolean = false) {
        if (installedAtMs == null) installedAtMs = clock()
        if (externalStart) external = true
        if (reducedMotion) this.reducedMotion = true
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

    /**
     * Fade the platform splash out over the editor instead of removing it
     * instantly. True only for a decided, plain, non-onboarding launch:
     * an onboarding-bound launch ([shouldShowLogo]) removes it instantly so
     * the Compose logo takes over without double-fading, an external or
     * reduced-motion launch stays instant, and a finished reveal (a
     * recreation of the already-settled intro) never fades over content
     * that is fully composed underneath. Consulted by the exit listener at
     * exit time, when the [decide] verdict is in.
     */
    @Synchronized
    fun shouldFadeOnExit(): Boolean =
        installedAtMs != null && decided && !showLogo && !external &&
            !reducedMotion && !revealFinished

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

        /** Normal-launch exit: splash view fades out over the editor. */
        const val EXIT_FADE_MS = 190L

        /** The logo swells very slightly while the splash fades out. */
        const val EXIT_LOGO_SCALE = 1.03f
    }
}

/** The one splash decision for the process; activities only feed it facts. */
val firstLaunchSplash = FirstLaunchSplash()
