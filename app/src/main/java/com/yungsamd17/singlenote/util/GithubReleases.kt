package com.yungsamd17.singlenote.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Public GitHub release info, fetched on demand only (changelog sheet,
 * update check). No auth, no tracking — plain unauthenticated reads of a
 * public repo. Callers must catch [IOException] and show an offline state.
 *
 * Updates never pipe a raw APK through the app: the dialog and the update
 * snackbar hand the matching GitHub asset link to the browser, which downloads
 * it as a normal file so the system installer can verify it. There is still no
 * SHA-256 pinning in the app, so the release page remains the place to check
 * provenance and the published hashes.
 */
object GithubReleases {

    data class Release(
        val tag: String,
        val name: String,
        val body: String,
        val htmlUrl: String,
        /** Release-variant asset (used by release builds). */
        val apkUrl: String?,
        /** Debug-variant asset (used by debug builds). */
        val debugApkUrl: String? = null,
        // GitHub's ISO-8601 publication timestamp, shown in the changelog.
        val publishedAt: String? = null,
    ) {
        /**
         * The asset that matches this install. A debug build must not hand the
         * user a release APK (different signature, and the release build has no
         * debug extras); when that variant is missing the caller falls back to
         * [htmlUrl] instead.
         */
        fun downloadUrl(debugBuild: Boolean): String? =
            if (debugBuild) debugApkUrl else apkUrl
    }

    suspend fun fetch(limit: Int = 20): List<Release> = withContext(Dispatchers.IO) {
        // URI().toURL(): the URL(String) constructor is deprecated; the
        // only dependency here is the platform, no extra HTTP client.
        val connection =
            URI("$API/releases?per_page=$limit").toURL().openConnection() as HttpURLConnection
        try {
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "Singlenote-Android-App")
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("GitHub releases: HTTP ${connection.responseCode}")
            }
            parse(connection.inputStream.bufferedReader().readText())
        } finally {
            connection.disconnect()
        }
    }

        /**
     * True when [latestTag] (e.g. "v0.3.3") is newer than [current] (e.g.
     * BuildConfig.VERSION_NAME). Compares numeric dot-separated parts so
     * "v0.3.10" beats "v0.3.9"; unparseable parts count as 0.
     */
    fun isNewerTag(latestTag: String, current: String): Boolean {
        fun parts(version: String) = version.trim().trimStart('v', 'V')
            .split('.').map { it.toIntOrNull() ?: 0 }
        val latest = parts(latestTag)
        val installed = parts(current)
        for (i in 0 until maxOf(latest.size, installed.size)) {
            val difference = latest.getOrElse(i) { 0 } - installed.getOrElse(i) { 0 }
            if (difference != 0) return difference > 0
        }
        return false
    }

    internal fun parse(json: String): List<Release> {
        val releases = mutableListOf<Release>()
        val array = JSONArray(json)
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            // Prereleases are not updates: keep them out of the changelog
            // top spot and the update check.
            if (item.optBoolean("prerelease")) continue
            val assets = item.optJSONArray("assets")
            var apkUrl: String? = null
            var debugApkUrl: String? = null
            if (assets != null) {
                for (j in 0 until assets.length()) {
                    val asset = assets.getJSONObject(j)
                    // CI publishes versioned names like
                    // singlenote-v0.3.4-release.apk and
                    // singlenote-v0.3.4-debug.apk, never bare app-release.apk:
                    // match the variant suffix and keep them separate.
                    val name = asset.optString("name")
                    val url = asset.optString("browser_download_url").ifBlank { null }
                    when {
                        name.endsWith("-release.apk") ->
                            if (apkUrl == null) apkUrl = url
                        name.endsWith("-debug.apk") ->
                            if (debugApkUrl == null) debugApkUrl = url
                    }
                }
            }
            releases += Release(
                tag = item.optString("tag_name"),
                name = item.optString("name").ifBlank { item.optString("tag_name") },
                body = item.optString("body"),
                htmlUrl = item.optString("html_url"),
                apkUrl = apkUrl,
                debugApkUrl = debugApkUrl,
                publishedAt = item.optString("published_at").ifBlank { null }
            )
        }
        return releases
    }

    /**
     * Formats GitHub's publication timestamp for the changelog in the
     * device's locale. Returns null for a missing or unparseable value so the
     * date row can be left out instead of showing "Released null".
     */
    internal fun formatReleaseDate(iso: String?): String? =
        try {
            if (iso.isNullOrBlank()) null
            else {
                val date = Instant.parse(iso).atZone(ZoneId.systemDefault()).toLocalDate()
                DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()).format(date)
            }
        } catch (_: Exception) {
            null
        }

    private const val API = "https://api.github.com/repos/yungsamd17/singlenote"
}
