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
        // 900ms hold + the 500ms reveal lands the whole intro near 1.5s.
        assertEquals(900L, FirstLaunchSplash.MIN_HOLD_MS)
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
}
