package com.yungsamd17.singlenote

import com.yungsamd17.singlenote.ui.linkUrlFromSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinkTextToolbarTest {

    @Test
    fun bareHttpsLinkIsOpened() {
        assertEquals(
            "https://example.com/note",
            linkUrlFromSelection("https://example.com/note"),
        )
    }

    @Test
    fun bareHttpLinkIsOpened() {
        assertEquals("http://example.com", linkUrlFromSelection("http://example.com"))
    }

    @Test
    fun trailingPunctuationIsDropped() {
        assertEquals("https://example.com", linkUrlFromSelection("https://example.com."))
        assertEquals("https://example.com", linkUrlFromSelection("https://example.com,"))
        assertEquals("https://example.com", linkUrlFromSelection("https://example.com)"))
    }

    @Test
    fun markdownLinkOpensItsUrl() {
        assertEquals(
            "https://example.com",
            linkUrlFromSelection("[Example](https://example.com)"),
        )
    }

    @Test
    fun plainTextIsNotALink() {
        assertNull(linkUrlFromSelection("example.com"))
        assertNull(linkUrlFromSelection("just some words"))
        assertNull(linkUrlFromSelection("mail@example.com"))
    }

    @Test
    fun selectionWithMoreThanTheLinkIsNotALink() {
        assertNull(linkUrlFromSelection("https://example.com and more"))
        assertNull(linkUrlFromSelection("[Example](https://example.com) extra"))
    }

    @Test
    fun blankSelectionIsNotALink() {
        assertNull(linkUrlFromSelection(null))
        assertNull(linkUrlFromSelection("   "))
    }
}
