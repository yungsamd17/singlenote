package com.yungsamd17.singlenote.util

import java.net.URLEncoder

/**
 * GitHub's new-issue URL for a translation fix, with the translation template,
 * the label and the affected language prefilled. The issue form asks for the
 * current text and the suggested replacement; this only saves the reporter from
 * picking the template and naming the language.
 */
fun translationIssueUrl(language: String): String {
    val title = "Translation fix: $language"
    return BASE +
        "?template=TRANSLATION.md&labels=translation&title=" +
        URLEncoder.encode(title, Charsets.UTF_8.name())
}

private const val BASE = "https://github.com/yungsamd17/singlenote/issues/new"
