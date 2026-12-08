package com.yungsamd17.singlenote.util

/** One block of a legal document: an optional heading and its body text. */
data class LegalSection(val title: String?, val body: String)

private val PARAGRAPH_BREAK = Regex("\\n\\s*\\n")

/**
 * Splits the legal body strings into sections. Every heading is the first
 * line of its paragraph, followed by the text on the next lines, so a
 * paragraph with more than one line becomes a titled section. Single-line
 * paragraphs (the intro, the full-policy link) stay plain body blocks.
 *
 * This is structural on purpose: it works the same for every translation,
 * whether the heading is "USE", "NUTZUNG" or "使用".
 */
fun legalSections(text: String): List<LegalSection> =
    text.split(PARAGRAPH_BREAK)
        .map { it.trim('\n') }
        .filter { it.isNotBlank() }
        .map { paragraph ->
            val lines = paragraph.lines()
            val first = lines.first().trim()
            val rest = lines.drop(1).joinToString("\n").trim()
            if (rest.isNotBlank()) LegalSection(title = first, body = rest)
            else LegalSection(title = null, body = first)
        }
