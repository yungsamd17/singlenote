package com.yungsamd17.singlenote.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationIssueTest {

    @Test
    fun urlUsesTheTranslationTemplateLabelAndPrefilledTitle() {
        val url = translationIssueUrl("German")

        assertTrue(url.startsWith("https://github.com/yungsamd17/singlenote/issues/new?"))
        assertTrue(url.contains("template=TRANSLATION.md"))
        assertTrue(url.contains("labels=translation"))
        assertTrue(url.contains("title=Translation+fix%3A+German"))
    }

    @Test
    fun nonAsciiLanguagesStayQuerySafe() {
        val url = translationIssueUrl("简体中文 (Chinese)")

        assertFalse("spaces must be encoded", url.contains(" "))
        assertTrue(url.contains("%E7%AE%80%E4%BD%93%E4%B8%AD%E6%96%87"))
    }
}
