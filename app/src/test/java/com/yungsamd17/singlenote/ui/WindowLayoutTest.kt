package com.yungsamd17.singlenote.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowLayoutTest {

    @Test
    fun compactPhoneWidthsStayOnThePhoneLayout() {
        assertFalse(isLargeScreenWidth(411))
        assertFalse(isLargeScreenWidth(599))
        assertFalse(isExpandedScreenWidth(599))
        assertTrue(shouldLockPortrait(411))
        assertTrue(shouldLockPortrait(599))
    }

    @Test
    fun sixHundredDpIsTheLargeScreenBreakpoint() {
        assertTrue(isLargeScreenWidth(600))
        assertTrue(isLargeScreenWidth(800))
        assertFalse(isExpandedScreenWidth(600))
        assertFalse(isExpandedScreenWidth(839))
        assertFalse(shouldLockPortrait(600))
        assertFalse(shouldLockPortrait(800))
    }

    @Test
    fun expandedWidthStartsAtEightHundredFortyDp() {
        assertTrue(isExpandedScreenWidth(840))
        assertTrue(isExpandedScreenWidth(1280))
        assertFalse(shouldLockPortrait(840))
    }
}
