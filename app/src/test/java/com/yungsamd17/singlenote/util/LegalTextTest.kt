package com.yungsamd17.singlenote.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Covers the paragraph/heading split behind the Terms and Privacy screens. */
class LegalTextTest {

    @Test
    fun headingParagraphSplitsIntoTitleAndBody() {
        val sections = legalSections("USE\nYou may use it.\n\nFull Terms: link")

        assertEquals(
            listOf(
                LegalSection(title = "USE", body = "You may use it."),
                LegalSection(title = null, body = "Full Terms: link"),
            ),
            sections,
        )
    }

    @Test
    fun introStaysAPlainBlock() {
        val sections = legalSections("Singlenote collects nothing.")

        assertEquals(listOf(LegalSection(title = null, body = "Singlenote collects nothing.")), sections)
    }

    @Test
    fun multiLineBodyKeepsEveryLine() {
        val sections = legalSections("FILE ACCESS\nFirst line.\nSecond line.")

        assertEquals(1, sections.size)
        assertEquals("FILE ACCESS", sections[0].title)
        assertEquals("First line.\nSecond line.", sections[0].body)
    }

    @Test
    fun localizedHeadingNeedsNoUppercase() {
        // Structural split: a heading is the first line of a multi-line
        // paragraph, whatever script it is written in.
        val sections = legalSections("使用\n您可以依据 MIT 许可证使用本应用。")

        assertEquals("使用", sections[0].title)
        assertEquals("您可以依据 MIT 许可证使用本应用。", sections[0].body)
    }

    @Test
    fun blankParagraphsAreDropped() {
        val sections = legalSections("\n\nIntro.\n\n\n\nUSE\nBody.\n\n")

        assertEquals(
            listOf(
                LegalSection(title = null, body = "Intro."),
                LegalSection(title = "USE", body = "Body."),
            ),
            sections,
        )
    }

    @Test
    fun emptyTextHasNoSections() {
        assertTrue(legalSections("").isEmpty())
        assertTrue(legalSections(" \n\n ").isEmpty())
    }
}
