package com.arballcompass.data

import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tagName: String,
    val htmlUrl: String
)

sealed class UpdateCheckResult {
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class UpdateAvailable(val latestVersion: String, val releaseUrl: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

/**
 * Zero-dependency GitHub Releases update checker for AR Ball Compass.
 * Queries the public GitHub Releases API to detect newer releases and compare semantic versions.
 */
object AppUpdateChecker {

    const val REPO_URL = "https://github.com/ammarmohammed79/AR-Ball-Compass"
    const val RELEASES_PAGE_URL = "https://github.com/ammarmohammed79/AR-Ball-Compass/releases/latest"
    private const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/ammarmohammed79/AR-Ball-Compass/releases/latest"

    fun checkForUpdate(currentVersion: String): UpdateCheckResult {
        return try {
            val conn = (URL(LATEST_RELEASE_API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "ARBallCompass/$currentVersion")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return UpdateCheckResult.Error("HTTP $code")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val release = parseLatestReleaseJson(body)
                    ?: return UpdateCheckResult.Error("Invalid release metadata")

                if (isRemoteNewer(currentVersion, release.tagName)) {
                    UpdateCheckResult.UpdateAvailable(
                        latestVersion = normalizeTag(release.tagName),
                        releaseUrl = release.htmlUrl.ifBlank { RELEASES_PAGE_URL }
                    )
                } else {
                    UpdateCheckResult.UpToDate(normalizeTag(currentVersion))
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Network error")
        }
    }

    /**
     * Pure-Kotlin extractor for top-level `"tag_name"` and `"html_url"` fields from GitHub's
     * releases/latest JSON response (JVM unit-test safe without Android org.json stubs).
     */
    fun parseLatestReleaseJson(json: String): ReleaseInfo? {
        val tag = extractJsonStringField(json, "tag_name") ?: return null
        val url = extractJsonStringField(json, "html_url") ?: RELEASES_PAGE_URL
        return ReleaseInfo(tagName = tag, htmlUrl = url)
    }

    /**
     * Compares semantic version strings (e.g. "1.5.1" vs "v1.6.0" or "1.10.0").
     * Returns true strictly when [remoteTag] is newer than [currentVersion].
     */
    fun isRemoteNewer(currentVersion: String, remoteTag: String): Boolean {
        val cur = parseVersionParts(currentVersion)
        val rem = parseVersionParts(remoteTag)
        val maxLen = maxOf(cur.size, rem.size)
        for (i in 0 until maxLen) {
            val c = cur.getOrElse(i) { 0 }
            val r = rem.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    fun normalizeTag(version: String): String {
        val trimmed = version.trim()
        return if (trimmed.startsWith("v", ignoreCase = true)) trimmed else "v$trimmed"
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        return cleaned.split(".").map { part ->
            part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    private fun extractJsonStringField(json: String, fieldName: String): String? {
        val regex = Regex(""""$fieldName"\s*:\s*"((?:[^"\\]|\\.)*)"""")
        val raw = regex.find(json)?.groupValues?.getOrNull(1) ?: return null
        return raw.replace("\\/", "/").replace("\\\"", "\"")
    }
}
