package com.yungsamd17.singlenote.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetFontSizeTest {
    @Test
    fun legacySizesPreserveTheirAppearance() {
        assertEquals(14, widgetFontSize("small"))
        assertEquals(16, widgetFontSize("medium"))
        assertEquals(20, widgetFontSize("large"))
    }

    @Test
    fun customSizesAreClampedAndInvalidValuesFallBack() {
        assertEquals(23, widgetFontSize("23"))
        assertEquals(10, widgetFontSize("2"))
        assertEquals(36, widgetFontSize("99"))
        assertEquals(16, widgetFontSize("invalid"))
    }

    @Test
    fun noteFontsMapToTheirClosestSystemFamily() {
        assertEquals("monospace", widgetSystemFontFamily("mono", "system"))
        assertEquals("serif", widgetSystemFontFamily("serif", "system"))
        assertEquals("serif", widgetSystemFontFamily("app", "slab"))
        assertEquals("sans-serif", widgetSystemFontFamily("app", "inter"))
        assertNull(widgetSystemFontFamily("default", "system"))
    }
}
