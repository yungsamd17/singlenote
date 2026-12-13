package com.yungsamd17.singlenote.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirstLaunchSplashTest {

    private var now = 0L
    private val splash = FirstLaunchSplash { now }

    @Test
    fun minimumHoldIsAboutNineHundredMillis() {
        // 900ms splash hold + the 500ms settle into onboarding.
        assertEquals(900L, FirstLaunchSplash.MIN_HOLD_MS)
    }

    @Test
    fun undecidedSplashIsHeldForReadiness() {
        splash.install(externalStart = false)
        now = FirstLaunchSplash.MIN_HOLD_MS * 4
        assertTrue(splash.shouldKeepOnScreen())
    }

    @Test
    fun onboardingSplashIsHeldUntilTheMinimumThenReleased() {
        splash.install(externalStart = false)
        splash.decide(showLogo = true)
        now = FirstLaunchSplash.MIN_HOLD_MS - 1
        assertTrue(splash.shouldKeepOnScreen())
        now = FirstLaunchSplash.MIN_HOLD_MS
        assertFalse(splash.shouldKeepOnScreen())
    }

    @Test
    fun decidedNonOnboardingSplashReleasesImmediately() {
        splash.install(externalStart = false)
        splash.decide(showLogo = false)
        assertFalse(splash.shouldKeepOnScreen())
    }

    @Test
    fun neverInstalledNeverKeepsTheSplash() {
        assertFalse(splash.shouldKeepOnScreen())
    }

    @Test
    fun neverInstalledNeverShowsTheLogo() {
        assertFalse(splash.shouldShowLogo())
        assertEquals(0L, splash.remainingHoldMs())
        assertFalse(splash.isRevealFinished())
    }

    @Test
    fun logoShowsOnlyOnceDecidedForOnboarding() {
        splash.install(externalStart = false)
        assertFalse(splash.shouldShowLogo())
        splash.decide(showLogo = true)
        assertTrue(splash.shouldShowLogo())
        splash.decide(showLogo = false)
        assertFalse(splash.shouldShowLogo())
    }

    @Test
    fun laterLaunchNeverShowsTheLogo() {
        splash.install(externalStart = false)
        splash.decide(showLogo = false)
        assertFalse(splash.shouldShowLogo())
    }

    @Test
    fun externalStartDecidesAgainstTheLogoImmediately() {
        splash.install(externalStart = true)
        assertFalse(splash.shouldShowLogo())
        assertFalse(splash.shouldKeepOnScreen())
    }

    @Test
    fun remainingHoldCountsDownFromInstall() {
        splash.install(externalStart = false)
        assertEquals(FirstLaunchSplash.MIN_HOLD_MS, splash.remainingHoldMs())
        now = 400L
        assertEquals(FirstLaunchSplash.MIN_HOLD_MS - 400L, splash.remainingHoldMs())
        now = FirstLaunchSplash.MIN_HOLD_MS
        assertEquals(0L, splash.remainingHoldMs())
        now = FirstLaunchSplash.MIN_HOLD_MS * 4
        assertEquals(0L, splash.remainingHoldMs())
    }

    @Test
    fun reinstallKeepsTheOriginalInstallTime() {
        // A recreation during the intro must not restart the hold clock.
        splash.install(externalStart = false)
        now = FirstLaunchSplash.MIN_HOLD_MS - 100L
        splash.install(externalStart = false)
        assertEquals(100L, splash.remainingHoldMs())
    }

    @Test
    fun finishedRevealStaysFinished() {
        splash.install(externalStart = false)
        splash.decide(showLogo = true)
        assertFalse(splash.isRevealFinished())
        splash.markRevealFinished()
        assertTrue(splash.isRevealFinished())
    }

    @Test
    fun exitFadeIsBriefWithASlightLogoSwell() {
        // ~180-200ms fade, logo scaling very slightly as it goes.
        assertTrue(FirstLaunchSplash.EXIT_FADE_MS in 180..200)
        assertEquals(1.03f, FirstLaunchSplash.EXIT_LOGO_SCALE, 0.001f)
    }

    @Test
    fun decidedNormalLaunchFadesOnExit() {
        splash.install(externalStart = false)
        // Undecided: the splash is still being held for readiness.
        assertFalse(splash.shouldFadeOnExit())
        splash.decide(showLogo = false)
        assertTrue(splash.shouldFadeOnExit())
    }

    @Test
    fun onboardingHandoverExitsInstantly() {
        // The Compose logo takes over at the same size/place, so the
        // platform splash must not fade (double-fade/ghosting).
        splash.install(externalStart = false)
        splash.decide(showLogo = true)
        assertFalse(splash.shouldFadeOnExit())
    }

    @Test
    fun externalStartExitsInstantly() {
        splash.install(externalStart = true)
        assertFalse(splash.shouldFadeOnExit())
        splash.decide(showLogo = false)
        assertFalse(splash.shouldFadeOnExit())
    }

    @Test
    fun reducedMotionExitsInstantly() {
        splash.install(externalStart = false, reducedMotion = true)
        splash.decide(showLogo = false)
        assertFalse(splash.shouldFadeOnExit())
    }

    @Test
    fun reducedMotionIsStickyAcrossReinstall() {
        splash.install(externalStart = false, reducedMotion = true)
        splash.install(externalStart = false, reducedMotion = false)
        splash.decide(showLogo = false)
        assertFalse(splash.shouldFadeOnExit())
    }

    @Test
    fun neverInstalledNeverFadesOnExit() {
        assertFalse(splash.shouldFadeOnExit())
    }

    @Test
    fun finishedRevealNeverFadesOnRecreation() {
        // A recreation of the settled intro must not fade a second logo
        // over the fully composed one underneath.
        splash.install(externalStart = false)
        splash.decide(showLogo = true)
        splash.markRevealFinished()
        splash.decide(showLogo = false)
        assertFalse(splash.shouldFadeOnExit())
    }
}
