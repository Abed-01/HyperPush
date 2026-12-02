package com.example.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdateInfo(
    val versionName: String,
    val changelog: String,
    val downloadUrl: String,
    val isApkAsset: Boolean,
    val htmlUrl: String
)

object UpdateChecker {

    private const val RELEASES_API_URL =
        "https://api.github.com/repos/Abed-01/HyperPush/releases/latest"
    private const val RELEASES_FALLBACK_URL =
        "https://github.com/Abed-01/HyperPush/releases/latest"
    private const val API_TIMEOUT_MS = 5_000
    private const val DOWNLOAD_CONNECT_TIMEOUT_MS = 10_000
    private const val DOWNLOAD_READ_TIMEOUT_MS = 30_000
    private const val MAX_REDIRECTS = 5

    /**
     * Checks GitHub Releases API for a newer version than [currentVersion].
     * Fails silently and returns null when offline, timed out, or already up to date.
     */
    suspend fun checkForUpdate(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): ReleaseUpdateInfo? = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(RELEASES_API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = API_TIMEOUT_MS
                readTimeout = API_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "HyperPush-Android/${currentVersion}")
            }

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext null
            }

            val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
            if (responseBody.isBlank()) return@withContext null

            val json = JSONObject(responseBody)
            val rawTag = json.optString("tag_name", "").trim()
            val latestVersion = normalizeVersion(rawTag)
            if (latestVersion.isBlank()) return@withContext null

            if (!isNewerVersion(latest = latestVersion, current = currentVersion)) {
                return@withContext null
            }

            val changelog = json.optString("body", "").trim()
            val htmlUrl = json.optString("html_url", "").trim()
                .ifBlank { RELEASES_FALLBACK_URL }

            var apkDownloadUrl: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val assetName = asset.optString("name", "")
                    val browserUrl = asset.optString("browser_download_url", "").trim()
                    if (browserUrl.isNotBlank() &&
                        (assetName.endsWith(".apk", ignoreCase = true) ||
                            browserUrl.endsWith(".apk", ignoreCase = true))
                    ) {
                        apkDownloadUrl = browserUrl
                        break
                    }
                }
            }

            ReleaseUpdateInfo(
                versionName = latestVersion,
                changelog = changelog,
                downloadUrl = apkDownloadUrl ?: htmlUrl,
                isApkAsset = apkDownloadUrl != null,
                htmlUrl = htmlUrl
            )
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    /**
     * Compares dot-separated numeric version parts (e.g., 1.0.15 > 1.0.14).
     */
    fun isNewerVersion(latest: String, current: String): Boolean {
        val latestParts = parseNumericParts(latest)
        val currentParts = parseNumericParts(current)
        if (latestParts.isEmpty()) return false

        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val latestPart = latestParts.getOrElse(i) { 0 }
            val currentPart = currentParts.getOrElse(i) { 0 }
            if (latestPart != currentPart) {
                return latestPart > currentPart
            }
        }
        return false
    }

    private fun normalizeVersion(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("v", ignoreCase = true)) {
            trimmed.substring(1).trim()
        } else {
            trimmed
        }
    }

    private fun parseNumericParts(version: String): List<Int> {
        val normalized = normalizeVersion(version)
        if (normalized.isBlank()) return emptyList()
        return normalized.split('.').map { segment ->
            segment.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    /**
     * Downloads the release APK into app cacheDir/updates/ with progress updates.
     * Follows cross-host HTTPS redirects used by GitHub Release assets.
     */
    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        versionName: String,
        onProgress: (Float?) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Remove stale APKs from previous update downloads
        updatesDir.listFiles()?.forEach { existing ->
            if (existing.isFile && existing.name.endsWith(".apk", ignoreCase = true)) {
                runCatching { existing.delete() }
            }
        }

        val safeVersion = versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val targetFile = File(updatesDir, "HyperPush-v$safeVersion.apk")

        var connection: HttpURLConnection? = null
        try {
            connection = openFollowingRedirects(downloadUrl) ?: return@withContext null
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext null
            }

            val totalBytes = connection.contentLengthLong
            if (totalBytes <= 0L) {
                onProgress(null)
            } else {
                onProgress(0f)
            }

            var downloadedBytes = 0L
            var lastReportedPct = -1
            val buffer = ByteArray(8 * 1024)

            connection.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (totalBytes > 0L) {
                            val fraction = (downloadedBytes.toFloat() / totalBytes.toFloat())
                                .coerceIn(0f, 1f)
                            val pct = (fraction * 100f).toInt()
                            if (pct != lastReportedPct) {
                                lastReportedPct = pct
                                onProgress(fraction)
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (targetFile.exists() && targetFile.length() > 0L) {
                onProgress(1f)
                targetFile
            } else {
                runCatching { targetFile.delete() }
                null
            }
        } catch (_: Throwable) {
            runCatching { targetFile.delete() }
            null
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    private fun openFollowingRedirects(initialUrl: String): HttpURLConnection? {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = DOWNLOAD_CONNECT_TIMEOUT_MS
                readTimeout = DOWNLOAD_READ_TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("User-Agent", "HyperPush-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_SEE_OTHER ||
                code == 307 ||
                code == 308
            ) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) return null
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        return null
    }

    /**
     * Launches the Android system package installer via FileProvider URI.
     */
    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        return runCatching {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openReleaseInBrowser(context: Context, url: String) {
        val target = url.ifBlank { RELEASES_FALLBACK_URL }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
