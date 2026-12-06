package com.yungsamd17.singlenote.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards the license screen's content: every shipped component links to a
 * bundled, non-empty license text and to a real project page, and nothing on
 * the old flat list silently disappears.
 */
class LicensesTest {

    private val assets = locateAssets()

    @Test
    fun everyBundledLicenseHasAFullTextInTheApk() {
        licenseEntries.forEach { entry ->
            val file = File(assets, entry.asset)
            assertTrue("${entry.name}: missing assets/licenses/${entry.asset}", file.isFile)
            assertTrue(
                "${entry.name}: license text is suspiciously short",
                file.readText().trim().length > 500,
            )
        }
    }

    @Test
    fun licenseTextsCarryTheirLicenseName() {
        val expected = mapOf("MIT.txt" to "MIT License", "Apache-2.0.txt" to "Apache License")
        expected.forEach { (asset, marker) ->
            assertTrue(
                "assets/licenses/$asset must contain '$marker'",
                File(assets, asset).readText().contains(marker),
            )
        }
    }

    @Test
    fun everyEntryHasAUniqueIdAndAProjectAndLicenseLink() {
        assertEquals(licenseEntries.size, licenseEntries.map { it.id }.toSet().size)
        licenseEntries.forEach { entry ->
            assertTrue("${entry.name}: blank id", entry.id.isNotBlank())
            assertTrue("${entry.name}: blank name", entry.name.isNotBlank())
            assertTrue("${entry.name}: blank license asset", entry.asset.isNotBlank())
            assertTrue("${entry.name}: project link", entry.sourceUrl.startsWith("https://"))
            assertTrue("${entry.name}: license link", entry.licenseUrl.startsWith("https://"))
        }
    }

    @Test
    fun theAppComesFirstAndEveryGroupHasEntries() {
        assertEquals("singlenote", licenseEntries.first().id)
        assertEquals(LicenseKind.MIT, appLicenseEntry.kind)
        assertEquals(LicenseKind.MIT, licenseEntries.first().kind)
        assertTrue(licenseSections.all { it.entries.isNotEmpty() })
        assertEquals(
            listOf("libraries", "icons", "fonts"),
            licenseSections.map {
                when (it.titleRes) {
                    com.yungsamd17.singlenote.R.string.license_section_libraries -> "libraries"
                    com.yungsamd17.singlenote.R.string.license_section_icons -> "icons"
                    com.yungsamd17.singlenote.R.string.license_section_fonts -> "fonts"
                    else -> error("unknown section")
                }
            },
        )
    }

    @Test
    fun theMetaLineCarriesTheLicenseType() {
        val versioned = licenseEntries.first { it.version.isNotBlank() && it.id != "singlenote" }
        assertTrue(versioned.meta.startsWith(versioned.version))
        assertTrue(versioned.meta.endsWith(versioned.kind.label))

        val unversioned = licenseEntries.first { it.version.isBlank() }
        assertEquals(unversioned.kind.label, unversioned.meta)
    }

    @Test
    fun everyApacheEntryFillsTheCopyrightTemplate() {
        val apache = File(assets, "Apache-2.0.txt").readText()
        val apacheEntries = licenseEntries.filter { it.kind == LicenseKind.Apache2 }
        assertTrue(apacheEntries.isNotEmpty())
        apacheEntries.forEach { entry ->
            val filled = fillCopyrightPlaceholders(apache, entry)
            assertFalse("${entry.name}: [yyyy] left in the text", filled.contains("[yyyy]"))
            assertFalse(
                "${entry.name}: owner placeholder left in the text",
                filled.contains("[name of copyright owner]"),
            )
            assertTrue(
                "${entry.name}: copyright year/holder missing",
                filled.contains("${entry.copyrightYears} ${entry.copyrightHolder}"),
            )
            assertTrue("${entry.name}: years must not be blank", entry.copyrightYears.isNotBlank())
            assertTrue(
                "${entry.name}: holder must not be blank",
                entry.copyrightHolder.isNotBlank(),
            )
        }
    }

    @Test
    fun theApacheTextIsRewrappedForTheScreen() {
        val reflowed = reflowLicenseText(File(assets, "Apache-2.0.txt").readText())
        assertTrue(reflowed.startsWith("Apache License Version 2.0, January 2004"))
        assertTrue("blank line before section 1", reflowed.contains("\n\n1. Definitions."))
        assertTrue(
            "no hard-wrapped indentation survives",
            reflowed.lines().none { it.startsWith(" ") || it.startsWith("\t") },
        )
        assertFalse("paragraphs are not double-spaced", reflowed.contains("  "))
    }

    @Test
    fun unknownIdsResolveToNull() {
        assertEquals(null, findLicenseEntry("does-not-exist"))
        assertEquals(null, findLicenseEntry(null))
        licenseEntries.forEach { entry ->
            assertEquals(entry, findLicenseEntry(entry.id))
        }
    }

    companion object {
        private fun locateAssets(): File {
            var directory = File(System.getProperty("user.dir") ?: ".")
            repeat(4) {
                for (relative in listOf(
                    "src/main/assets/licenses",
                    "app/src/main/assets/licenses",
                )) {
                    val candidate = File(directory, relative)
                    if (candidate.isDirectory) return candidate
                }
                directory = directory.parentFile ?: return@repeat
            }
            error("Cannot locate app/src/main/assets/licenses")
        }
    }
}
