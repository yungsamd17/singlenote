package com.yungsamd17.singlenote.util

import android.content.Context
import androidx.annotation.StringRes
import com.yungsamd17.singlenote.BuildConfig
import com.yungsamd17.singlenote.R

/**
 * The shipped components and the license terms each one is distributed under.
 *
 * Every entry points at a full license text bundled in `assets/licenses/`, so
 * the license screen can show it without a network request or a browser. The
 * `[yyyy]` / `[name of copyright owner]` placeholders in the Apache template
 * are filled from the entry, and [reflowLicenseText] rewraps the hard-wrapped
 * license files for a phone-width screen. Keep license facts (name, version,
 * holder, URLs) here and cover changes with `LicensesTest`.
 */
enum class LicenseKind(val label: String, val url: String) {
    MIT("MIT License", "https://opensource.org/license/mit"),
    Apache2("Apache License 2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    OFL("SIL Open Font License 1.1", "https://openfontlicense.org"),
    BSD3("BSD 3-Clause License", "https://opensource.org/license/bsd-3-clause"),
}

/** One bundled component; [asset] is relative to `assets/licenses/`. */
data class LicenseEntry(
    val id: String,
    val name: String,
    /** Empty for assets that carry no version of their own (icons, fonts). */
    val version: String,
    val kind: LicenseKind,
    val asset: String,
    val sourceUrl: String,
    /** Copyright year(s), shown in the notice and filled into `[yyyy]`. */
    val copyrightYears: String,
    /** Copyright holder, shown in the notice and filled into the Apache template. */
    val copyrightHolder: String,
    /** True when the bundled text already opens with its own copyright line. */
    val copyrightInAsset: Boolean = false,
) {
    val licenseUrl: String get() = kind.url

    val meta: String
        get() = if (version.isBlank()) kind.label else "$version · ${kind.label}"
}

/** A titled group of entries, in on-screen order. */
data class LicenseSection(@param:StringRes val titleRes: Int, val entries: List<LicenseEntry>)

private const val ANDROIDX_SOURCE = "https://github.com/androidx/androidx"
private const val AOSP_HOLDER = "The Android Open Source Project"
private const val APACHE = "Apache-2.0.txt"

/** Singlenote itself leads the list, before the third-party groups. */
val appLicenseEntry =
    LicenseEntry(
        id = "singlenote",
        name = "Singlenote",
        version = BuildConfig.VERSION_NAME,
        kind = LicenseKind.MIT,
        asset = "MIT.txt",
        sourceUrl = "https://github.com/yungsamd17/singlenote",
        copyrightYears = "2026",
        copyrightHolder = "Sam (yungsamd17)",
    )

val licenseSections: List<LicenseSection> =
    listOf(
        LicenseSection(
            R.string.license_section_libraries,
            listOf(
                LicenseEntry(
                    id = "kotlin",
                    name = "Kotlin Standard Library",
                    version = "2.3.21",
                    kind = LicenseKind.Apache2,
                    asset = APACHE,
                    sourceUrl = "https://github.com/JetBrains/kotlin",
                    copyrightYears = "2010-2026",
                    copyrightHolder =
                        "JetBrains s.r.o. and Kotlin Programming Language contributors",
                ),
                LicenseEntry(
                    id = "androidx-core",
                    name = "AndroidX Core KTX",
                    version = "1.15.0",
                    kind = LicenseKind.Apache2,
                    asset = APACHE,
                    sourceUrl = ANDROIDX_SOURCE,
                    copyrightYears = "2018-2026",
                    copyrightHolder = AOSP_HOLDER,
                ),
                LicenseEntry(
                    id = "androidx-splashscreen",
                    name = "AndroidX Core SplashScreen",
                    version = "1.0.1",
                    kind = LicenseKind.Apache2,
                    asset = APACHE,
                    sourceUrl = ANDROIDX_SOURCE,
                    copyrightYears = "2021-2026",
                    copyrightHolder = AOSP_HOLDER,
                ),
                LicenseEntry(
                    id = "androidx-profileinstaller",
                    name = "AndroidX Profile Installer",
                    version = "1.4.1",
                    kind = LicenseKind.Apache2,
                    asset = APACHE,
                    sourceUrl = ANDROIDX_SOURCE,
                    copyrightYears = "2018-2026",
                    copyrightHolder = AOSP_HOLDER,
                ),
                LicenseEntry(
                    id = "androidx-lifecycle",
                    name = "AndroidX Lifecycle",
                    version = "2.8.7",
                    kind = LicenseKind.Apache2,
                    asset = APACHE,
                    sourceUrl = ANDROIDX_SOURCE,
                    copyrightYears = "2018-2026",
                    copyrightHolder = AOSP_HOLDER,
                ),
                LicenseEntry(
                    id = "androidx-activity",
                    name = "AndroidX Activity Compose",
                    version = "1.9.3",
                    kind = LicenseKind.Apache2,
                    asset = APACHE,
                    sourceUrl = ANDROIDX_SOURCE,
                    copyrightYears = "2018-2026",
                    copyrightHolder = AOSP_HOLDER,
                ),
                LicenseEntry(
                    id = "compose",
                    name = "Jetpack Compose",
                    version = "2024.12.01",
                    kind = LicenseKind.Apache2,
                    asset = APACHE,
                    sourceUrl = ANDROIDX_SOURCE,
                    copyrightYears = "2019-2026",
                    copyrightHolder = AOSP_HOLDER,
                ),
                LicenseEntry(
                    id = "navigation",
                    name = "Navigation Compose",
                    version = "2.8.5",
                    kind = LicenseKind.Apache2,
                    asset = APACHE,
                    sourceUrl = ANDROIDX_SOURCE,
                    copyrightYears = "2018-2026",
                    copyrightHolder = AOSP_HOLDER,
                ),
                LicenseEntry(
                    id = "room",
                    name = "Room",
                    version = "2.8.5",
                    kind = LicenseKind.Apache2,
                    asset = APACHE,
                    sourceUrl = ANDROIDX_SOURCE,
                    copyrightYears = "2018-2026",
                    copyrightHolder = AOSP_HOLDER,
                ),
                LicenseEntry(
                    id = "glance",
                    name = "Glance AppWidget",
                    version = "1.1.1",
                    kind = LicenseKind.Apache2,
                    asset = APACHE,
                    sourceUrl = ANDROIDX_SOURCE,
                    copyrightYears = "2021-2026",
                    copyrightHolder = AOSP_HOLDER,
                ),
                LicenseEntry(
                    id = "datastore",
                    name = "DataStore Preferences",
                    version = "1.1.1",
                    kind = LicenseKind.Apache2,
                    asset = APACHE,
                    sourceUrl = ANDROIDX_SOURCE,
                    copyrightYears = "2020-2026",
                    copyrightHolder = AOSP_HOLDER,
                ),
                LicenseEntry(
                    id = "coroutines",
                    name = "Kotlin Coroutines",
                    version = "1.11.0",
                    kind = LicenseKind.Apache2,
                    asset = APACHE,
                    sourceUrl = "https://github.com/Kotlin/kotlinx.coroutines",
                    copyrightYears = "2016-2026",
                    copyrightHolder = "JetBrains s.r.o.",
                ),
                LicenseEntry(
                    id = "workmanager",
                    name = "AndroidX WorkManager",
                    version = "2.7.1",
                    kind = LicenseKind.Apache2,
                    asset = APACHE,
                    sourceUrl = ANDROIDX_SOURCE,
                    copyrightYears = "2018-2026",
                    copyrightHolder = AOSP_HOLDER,
                ),
                LicenseEntry(
                    id = "sqlcipher",
                    name = "SQLCipher for Android",
                    version = "4.21.0",
                    kind = LicenseKind.BSD3,
                    asset = "SQLCipher-BSD-3-Clause.txt",
                    sourceUrl = "https://github.com/sqlcipher/sqlcipher-android",
                    copyrightYears = "2008-2023",
                    copyrightHolder = "ZETETIC LLC",
                    copyrightInAsset = true,
                ),
            ),
        ),
        LicenseSection(
            R.string.license_section_icons,
            listOf(
                LicenseEntry(
                    id = "material-symbols",
                    name = "Material Symbols",
                    version = "",
                    kind = LicenseKind.Apache2,
                    asset = APACHE,
                    sourceUrl = "https://github.com/google/material-design-icons",
                    copyrightYears = "2014-2026",
                    copyrightHolder = "Google LLC",
                ),
                LicenseEntry(
                    id = "bootstrap-icons",
                    name = "Bootstrap Icons",
                    version = "",
                    kind = LicenseKind.MIT,
                    asset = "MIT.txt",
                    sourceUrl = "https://icons.getbootstrap.com",
                    copyrightYears = "2011-2026",
                    copyrightHolder = "The Bootstrap Authors",
                ),
            ),
        ),
        LicenseSection(
            R.string.license_section_fonts,
            listOf(
                LicenseEntry(
                    id = "google-sans-flex",
                    name = "Google Sans Flex",
                    version = "",
                    kind = LicenseKind.OFL,
                    asset = "GoogleSansFlex-OFL.txt",
                    sourceUrl = "https://github.com/google/fonts/tree/main/ofl/googlesansflex",
                    copyrightYears = "2015",
                    copyrightHolder = "The Google Sans Flex Authors",
                    copyrightInAsset = true,
                ),
                LicenseEntry(
                    id = "inter",
                    name = "Inter",
                    version = "",
                    kind = LicenseKind.OFL,
                    asset = "Inter-OFL.txt",
                    sourceUrl = "https://github.com/google/fonts/tree/main/ofl/inter",
                    copyrightYears = "2020",
                    copyrightHolder = "The Inter Project Authors",
                    copyrightInAsset = true,
                ),
                LicenseEntry(
                    id = "roboto-slab",
                    name = "Roboto Slab",
                    version = "",
                    kind = LicenseKind.Apache2,
                    asset = "RobotoSlab-Apache-2.0.txt",
                    sourceUrl = "https://github.com/google/fonts/tree/main/apache/robotoslab",
                    copyrightYears = "2015",
                    copyrightHolder = "The Roboto Slab Project Authors",
                ),
            ),
        ),
    )

val licenseEntries: List<LicenseEntry> =
    listOf(appLicenseEntry) + licenseSections.flatMap { it.entries }

fun findLicenseEntry(id: String?): LicenseEntry? = licenseEntries.firstOrNull { it.id == id }

/**
 * Fills the copyright template in the bundled Apache text with this
 * component's own years and holder, so the appendix never shows the raw
 * `[yyyy] [name of copyright owner]` placeholders.
 */
internal fun fillCopyrightPlaceholders(text: String, entry: LicenseEntry): String =
    text.replace("[yyyy]", entry.copyrightYears)
        .replace("[name of copyright owner]", entry.copyrightHolder)

private val BLANK_LINES = Regex("\n\\s*\n+")
private val WHITESPACE = Regex("[ \\t\\r\\n]+")

/**
 * The Apache license file is hard-wrapped and indented for a terminal, which
 * reads as ragged, drifting lines on a phone. Collapse every paragraph into
 * one flowing line and keep the blank lines between paragraphs. MIT and the
 * font licenses are already flush-left and render fine as they are.
 */
internal fun reflowLicenseText(raw: String): String =
    raw.replace("\r\n", "\n")
        .split(BLANK_LINES)
        .map { paragraph ->
            paragraph.lines().joinToString(" ") { it.trim() }.replace(WHITESPACE, " ").trim()
        }
        .filter { it.isNotEmpty() }
        .joinToString("\n\n")

/**
 * The full text shown on the detail screen: the component's copyright notice
 * (when the bundled text doesn't carry one), the placeholders filled in, and
 * the Apache template rewrapped for the screen. Returns null when the asset is
 * missing so the screen can explain it instead of crashing.
 */
fun readLicenseText(context: Context, entry: LicenseEntry): String? =
    runCatching {
            val body =
                context.assets
                    .open("licenses/${entry.asset}")
                    .bufferedReader()
                    .use { it.readText() }
            val filled = fillCopyrightPlaceholders(body, entry)
            val text =
                if (entry.kind == LicenseKind.Apache2) reflowLicenseText(filled) else filled.trim()
            val notice =
                if (entry.copyrightInAsset) null
                else "Copyright ${entry.copyrightYears} ${entry.copyrightHolder}."
            listOfNotNull(notice, text).joinToString("\n\n")
        }
        .getOrNull()
