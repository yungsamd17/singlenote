package com.yungsamd17.singlenote.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSizeTest {

    @Test
    fun portraitUsesMinWidthAndMaxHeight() {
        val (w, h) = resolveWidgetSize(
            minWidthDp = 110, maxWidthDp = 250,
            minHeightDp = 40, maxHeightDp = 180,
            sizesPx = emptyList(), density = 1f, portrait = true,
            providerMinWidthPx = 0, providerMinHeightPx = 0,
        )
        assertEquals(110f, w); assertEquals(180f, h)
    }

    @Test
    fun landscapeUsesMaxWidthAndMinHeight() {
        val (w, h) = resolveWidgetSize(
            minWidthDp = 110, maxWidthDp = 250,
            minHeightDp = 40, maxHeightDp = 180,
            sizesPx = emptyList(), density = 1f, portrait = false,
            providerMinWidthPx = 0, providerMinHeightPx = 0,
        )
        assertEquals(250f, w); assertEquals(40f, h)
    }

    @Test
    fun prefersApi31SizesMatchingOrientationAndConvertsPixels() {
        val sizes = listOf(WidgetSizePx(300, 500), WidgetSizePx(500, 300))
        val (w, h) = resolveWidgetSize(
            minWidthDp = 0, maxWidthDp = 0, minHeightDp = 0, maxHeightDp = 0,
            sizesPx = sizes, density = 2f, portrait = true,
            providerMinWidthPx = 0, providerMinHeightPx = 0,
        )
        assertEquals(150f, w); assertEquals(250f, h)
    }

    @Test
    fun landscapePrefersWideSize() {
        val sizes = listOf(WidgetSizePx(300, 500), WidgetSizePx(500, 300))
        val (w, h) = resolveWidgetSize(
            minWidthDp = 0, maxWidthDp = 0, minHeightDp = 0, maxHeightDp = 0,
            sizesPx = sizes, density = 1f, portrait = false,
            providerMinWidthPx = 0, providerMinHeightPx = 0,
        )
        assertEquals(500f, w); assertEquals(300f, h)
    }

    @Test
    fun missingAndZeroValuesFallBackToProviderThenDefaults() {
        val (w, h) = resolveWidgetSize(
            minWidthDp = 0, maxWidthDp = 0, minHeightDp = 0, maxHeightDp = 0,
            sizesPx = emptyList(), density = 1f, portrait = true,
            providerMinWidthPx = 0, providerMinHeightPx = 0,
        )
        assertEquals(110f, w); assertEquals(40f, h)

        val (pw, ph) = resolveWidgetSize(
            minWidthDp = 0, maxWidthDp = 0, minHeightDp = 0, maxHeightDp = 0,
            sizesPx = emptyList(), density = 2f, portrait = true,
            providerMinWidthPx = 400, providerMinHeightPx = 300,
        )
        assertEquals(200f, pw); assertEquals(150f, ph)
    }

    @Test
    fun primaryFallsBackToSecondaryBound() {
        // portrait width primary MIN_WIDTH=0 -> MAX_WIDTH
        val (w, h) = resolveWidgetSize(
            minWidthDp = 0, maxWidthDp = 250,
            minHeightDp = 40, maxHeightDp = 0,  // height primary MAX_HEIGHT=0 -> MIN_HEIGHT
            sizesPx = emptyList(), density = 1f, portrait = true,
            providerMinWidthPx = 0, providerMinHeightPx = 0,
        )
        assertEquals(250f, w); assertEquals(40f, h)
    }

    @Test
    fun emptyNoteFits() {
        assertTrue(widgetNoteFits("", 16f, 100f, 10f))
    }

    @Test
    fun shortNoteFits() {
        assertTrue(widgetNoteFits("hello", 16f, 300f, 100f))
    }

    @Test
    fun longNoteDoesNotFit() {
        val text = "word ".repeat(500)
        assertFalse(widgetNoteFits(text, 16f, 300f, 100f))
    }

    @Test
    fun explicitNewlinesCount() {
        assertFalse(widgetNoteFits("a\nb\nc\nd\ne\nf\ng\nh", 16f, 300f, 20f))
    }

    @Test
    fun wrappingIsConservative() {
        // one long line that would wrap past a small height must scroll
        assertFalse(widgetNoteFits("x".repeat(400), 16f, 100f, 40f))
    }

    @Test
    fun unknownViewportErrsTowardScrolling() {
        assertFalse(widgetNoteFits("hello", 16f, 0f, 100f))
        assertFalse(widgetNoteFits("hello", 16f, 100f, 0f))
    }
}
