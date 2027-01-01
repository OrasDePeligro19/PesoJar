package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val downloadUrl: String
)

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdateChecker {
    const val REPO_OWNER = "OrasDePeligro19"
    const val REPO_NAME = "PesoJar"
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val TIMEOUT_MS = 6000

    /**
     * Parses a release tag like "v1.0.5" or "1.2.10" into integer components (e.g., [1, 0, 5]).
     */
    fun parseVersionParts(version: String): List<Int> {
        val cleaned = version.trim().removePrefix("v").removePrefix("V")
        return Regex("\\d+").findAll(cleaned).mapNotNull { it.value.toIntOrNull() }.toList()
    }

    /**
     * Extracts a trailing build number from tags such as "v1.0.5" -> 5.
     */
    fun parseBuildCodeFromTag(tagName: String): Int {
        val parts = parseVersionParts(tagName)
        return parts.lastOrNull() ?: 0
    }

    /**
     * Returns true when [remoteTag] is strictly newer than the installed app version.
     */
    fun isNewerVersion(
        remoteTag: String,
        currentVersionName: String,
        currentVersionCode: Int
    ): Boolean {
        val remoteParts = parseVersionParts(remoteTag)
        val localParts = parseVersionParts(currentVersionName)
        if (remoteParts.isEmpty()) return false

        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r != l) return r > l
        }

        // Tie-breaker for same semantic version string when CI bumps build code
        val remoteCode = parseBuildCodeFromTag(remoteTag)
        return remoteParts.size >= 3 && remoteCode > currentVersionCode
    }

    /**
     * Strict allowlist so the app only ever opens HTTPS links from this GitHub repository's releases.
     */
    fun isTrustedDownloadUrl(url: String): Boolean {
        if (!url.startsWith("https://")) return false
        val lower = url.lowercase()
        val repoPrefix = "https://github.com/${REPO_OWNER.lowercase()}/${REPO_NAME.lowercase()}/"
        return lower.startsWith(repoPrefix) ||
            lower.startsWith("https://objects.githubusercontent.com/")
    }

    suspend fun checkForUpdate(
        currentVersionCode: Int,
        currentVersionName: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(LATEST_RELEASE_API)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "PesoJar-Android/$currentVersionName")
            }

            val statusCode = connection.responseCode
            if (statusCode == HttpURLConnection.HTTP_NOT_FOUND) {
                // No GitHub release published yet
                return@withContext UpdateCheckResult.UpToDate
            }
            if (statusCode !in 200..299) {
                return@withContext UpdateCheckResult.Error("GitHub returned status $statusCode")
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name").trim()
            if (tagName.isEmpty()) {
                return@withContext UpdateCheckResult.UpToDate
            }

            if (!isNewerVersion(tagName, currentVersionName, currentVersionCode)) {
                return@withContext UpdateCheckResult.UpToDate
            }

            val rawNotes = json.optString("body").trim()
            val cleanedNotes = cleanReleaseNotes(rawNotes)
            val htmlUrl = json.optString("html_url").trim()
            var apkDownloadUrl = ""

            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    val candidate = asset.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true) && isTrustedDownloadUrl(candidate)) {
                        apkDownloadUrl = candidate
                        break
                    }
                }
            }

            val finalUrl = when {
                apkDownloadUrl.isNotEmpty() -> apkDownloadUrl
                isTrustedDownloadUrl(htmlUrl) -> htmlUrl
                else -> return@withContext UpdateCheckResult.Error("No valid update link found")
            }

            UpdateCheckResult.UpdateAvailable(
                AppUpdateInfo(
                    versionCode = parseBuildCodeFromTag(tagName),
                    versionName = tagName.removePrefix("v").removePrefix("V"),
                    tagName = tagName,
                    releaseNotes = cleanedNotes,
                    downloadUrl = finalUrl
                )
            )
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Unable to check for updates")
        } finally {
            connection?.disconnect()
        }
    }

    private fun cleanReleaseNotes(raw: String): String {
        if (raw.isBlank()) return "Includes the latest improvements and fixes for PesoJar."
        val filteredLines = raw
            .lines()
            .map { it.trim() }
            .filter { line ->
                line.isNotEmpty() &&
                    !line.startsWith("**Full Changelog**") &&
                    !line.startsWith("<!--")
            }
        val text = filteredLines.joinToString("\n").ifBlank { raw }
        return if (text.length > 420) text.take(417).trimEnd() + "…" else text
    }

    fun openDownloadUrl(context: Context, url: String): Boolean {
        if (!isTrustedDownloadUrl(url)) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
