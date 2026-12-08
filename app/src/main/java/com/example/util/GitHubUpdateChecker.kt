package com.example.util

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class GitHubReleaseInfo(
    val tagName: String,
    val releaseName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val isApkDirectLink: Boolean,
    val isUpdateAvailable: Boolean
)

sealed class UpdateCheckOutcome {
    data object Idle : UpdateCheckOutcome()
    data object Checking : UpdateCheckOutcome()
    data class Available(val release: GitHubReleaseInfo) : UpdateCheckOutcome()
    data class UpToDate(val latestTag: String) : UpdateCheckOutcome()
    data class SilentFailure(val reason: String) : UpdateCheckOutcome()
}

object GitHubUpdateChecker {
    private const val TAG = "GitHubUpdateChecker"
    private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

    fun isValidRepoSlug(repoSlug: String): Boolean {
        val normalized = normalizeRepoSlug(repoSlug)
        return REPO_SLUG_REGEX.matches(normalized)
    }

    fun normalizeRepoSlug(input: String): String {
        val trimmed = input.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix("/")
            .removeSuffix(".git")
        val parts = trimmed.split("/").filter { it.isNotBlank() }
        return if (parts.size >= 2) "${parts[0]}/${parts[1]}" else trimmed
    }

    /**
     * Compares semantic version strings such as "1.0.0" vs "v1.0.2" safely.
     */
    fun isNewerVersion(currentVersion: String, latestTag: String): Boolean {
        val currentParts = parseVersionNumbers(currentVersion)
        val latestParts = parseVersionNumbers(latestTag)
        if (latestParts.isEmpty()) return false
        val maxLen = maxOf(currentParts.size, latestParts.size)
        for (i in 0 until maxLen) {
            val curr = currentParts.getOrElse(i) { 0 }
            val lat = latestParts.getOrElse(i) { 0 }
            if (lat > curr) return true
            if (lat < curr) return false
        }
        return false
    }

    private fun parseVersionNumbers(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        return Regex("\\d+").findAll(cleaned)
            .mapNotNull { it.value.toIntOrNull() }
            .take(4)
            .toList()
    }

    /**
     * Non-blocking GitHub Releases latest check.
     * Never throws; returns SilentFailure on offline, 404, rate-limit, or malformed payloads.
     */
    suspend fun checkLatestRelease(
        repoSlug: String,
        currentVersion: String
    ): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        val normalized = normalizeRepoSlug(repoSlug)
        if (!isValidRepoSlug(normalized)) {
            return@withContext UpdateCheckOutcome.SilentFailure("Repository not configured (use owner/repo)")
        }

        var connection: HttpURLConnection? = null
        try {
            val endpoint = URL("https://api.github.com/repos/$normalized/releases/latest")
            connection = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "TheCardiffSchool-Android/$currentVersion")
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext UpdateCheckOutcome.SilentFailure("GitHub API status $code")
            }

            val responseText = BufferedReader(InputStreamReader(connection.inputStream)).use { reader ->
                reader.readText()
            }
            val json = JSONObject(responseText)
            val tagName = json.optString("tag_name", "").trim()
            if (tagName.isBlank()) {
                return@withContext UpdateCheckOutcome.SilentFailure("Release tag missing")
            }

            val releaseName = json.optString("name", tagName).ifBlank { tagName }
            val releaseNotes = json.optString("body", "")
                .ifBlank { "New Cardiff School APK release available on GitHub." }
                .take(500)
            val htmlUrl = json.optString("html_url", "https://github.com/$normalized/releases/latest")

            var apkDownloadUrl: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val url = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                        apkDownloadUrl = url
                        break
                    }
                }
            }

            val finalUrl = apkDownloadUrl ?: htmlUrl
            val newer = isNewerVersion(currentVersion, tagName)
            if (newer) {
                UpdateCheckOutcome.Available(
                    GitHubReleaseInfo(
                        tagName = tagName,
                        releaseName = releaseName,
                        releaseNotes = releaseNotes,
                        downloadUrl = finalUrl,
                        isApkDirectLink = apkDownloadUrl != null,
                        isUpdateAvailable = true
                    )
                )
            } else {
                UpdateCheckOutcome.UpToDate(tagName)
            }
        } catch (e: Exception) {
            Log.d(TAG, "Non-blocking update check skipped: ${e.message}")
            UpdateCheckOutcome.SilentFailure(e.localizedMessage ?: "Offline or unavailable")
        } finally {
            try {
                connection?.disconnect()
            } catch (_: Exception) {
            }
        }
    }
}
