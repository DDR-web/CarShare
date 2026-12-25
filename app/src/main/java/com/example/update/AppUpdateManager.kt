package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val apkUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult()
    data object UpToDate : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

sealed class UpdateDownloadState {
    data object Idle : UpdateDownloadState()
    data class Downloading(
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val fraction: Float
    ) : UpdateDownloadState()
    data class ReadyToInstall(val apkFile: File) : UpdateDownloadState()
    data class Failed(val message: String) : UpdateDownloadState()
}

object SemVerComparator {
    fun normalize(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V")

    fun parseParts(raw: String): List<Int> {
        val core = normalize(raw).substringBefore("-").substringBefore("+")
        return core.split(".").map { it.toIntOrNull() ?: 0 }
    }

    /** Returns true if [remoteVersion] is strictly newer than [currentVersion]. */
    fun isNewer(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = parseParts(remoteVersion)
        val currentParts = parseParts(currentVersion)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        // If core numbers match, a stable release (no '-') is newer than a pre-release (has '-')
        val remotePre = normalize(remoteVersion).contains("-")
        val currentPre = normalize(currentVersion).contains("-")
        return !remotePre && currentPre
    }
}

object GitHubReleaseParser {
    /**
     * Pure-Kotlin parser for GitHub's `/repos/{owner}/{repo}/releases/latest` JSON payload.
     * Avoids `org.json` dependency so unit tests run directly on standard JVM.
     */
    fun parseLatestRelease(json: String): ReleaseInfo? {
        val trimmed = json.trim()
        if (!trimmed.startsWith("{")) return null

        val tagName = extractTopLevelString(trimmed, "tag_name") ?: return null
        val body = extractTopLevelString(trimmed, "body").orEmpty()
        val versionName = SemVerComparator.normalize(tagName)

        // Find the first `.apk` asset inside the "assets" array
        val assetsStart = trimmed.indexOf("\"assets\"")
        if (assetsStart == -1) return null
        val assetsSection = trimmed.substring(assetsStart)

        val apkUrlRegex = Regex(""""browser_download_url"\s*:\s*"(https://[^"]+\.apk)"""")
        val urlMatch = apkUrlRegex.find(assetsSection) ?: return null
        val apkUrl = unescapeJsonString(urlMatch.groupValues[1])

        // Look around the matched URL for the same asset object's name & size
        val objStart = assetsSection.lastIndexOf('{', urlMatch.range.first).coerceAtLeast(0)
        val objEnd = assetsSection.indexOf('}', urlMatch.range.last).let { if (it == -1) assetsSection.length else it + 1 }
        val assetObj = assetsSection.substring(objStart, objEnd)

        val apkName = Regex(""""name"\s*:\s*"([^"]+\.apk)"""")
            .find(assetObj)?.groupValues?.getOrNull(1)
            ?: apkUrl.substringAfterLast("/")
        val sizeBytes = Regex(""""size"\s*:\s*(\d+)""")
            .find(assetObj)?.groupValues?.getOrNull(1)?.toLongOrNull()
            ?: -1L

        return ReleaseInfo(
            versionName = versionName,
            tagName = tagName,
            releaseNotes = body.trim(),
            apkUrl = apkUrl,
            apkFileName = apkName,
            apkSizeBytes = sizeBytes
        )
    }

    private fun extractTopLevelString(json: String, key: String): String? {
        val regex = Regex(""""${Regex.escape(key)}"\s*:\s*"((?:[^"\\]|\\.)*)"""")
        val raw = regex.find(json)?.groupValues?.getOrNull(1) ?: return null
        return unescapeJsonString(raw)
    }

    internal fun unescapeJsonString(raw: String): String {
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '\\' && i + 1 < raw.length) {
                when (val next = raw[i + 1]) {
                    'n' -> { sb.append('\n'); i += 2 }
                    'r' -> { i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    '"' -> { sb.append('"'); i += 2 }
                    '\\' -> { sb.append('\\'); i += 2 }
                    '/' -> { sb.append('/'); i += 2 }
                    'u' -> {
                        if (i + 5 < raw.length) {
                            val hex = raw.substring(i + 2, i + 6).toIntOrNull(16)
                            if (hex != null) {
                                sb.append(hex.toChar())
                                i += 6
                            } else {
                                sb.append(ch); i++
                            }
                        } else {
                            sb.append(ch); i++
                        }
                    }
                    else -> { sb.append(next); i += 2 }
                }
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }
}

object AppUpdateManager {
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 12_000

    suspend fun checkForUpdate(
        currentVersion: String,
        githubRepo: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL("https://api.github.com/repos/$githubRepo/releases/latest")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "CarShare-Android/$currentVersion")
            }
            val code = connection.responseCode
            if (code == 404) {
                return@withContext UpdateCheckResult.UpToDate
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("HTTP $code")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val release = GitHubReleaseParser.parseLatestRelease(body)
                ?: return@withContext UpdateCheckResult.UpToDate

            if (SemVerComparator.isNewer(release.versionName, currentVersion)) {
                UpdateCheckResult.UpdateAvailable(release)
            } else {
                UpdateCheckResult.UpToDate
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.localizedMessage ?: "Network error")
        } finally {
            connection?.disconnect()
        }
    }

    fun downloadApk(
        context: Context,
        release: ReleaseInfo
    ): Flow<UpdateDownloadState> = flow {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean up any older cached APKs
        updatesDir.listFiles()?.forEach { it.delete() }
        val safeVersion = release.versionName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "update" }
        val targetFile = File(updatesDir, "carshare-$safeVersion.apk")

        var connection: HttpURLConnection? = null
        try {
            emit(UpdateDownloadState.Downloading(0L, release.apkSizeBytes.coerceAtLeast(0L), 0f))
            connection = openFollowingRedirects(release.apkUrl)
            val status = connection.responseCode
            if (status !in 200..299) {
                emit(UpdateDownloadState.Failed("HTTP $status"))
                return@flow
            }

            val totalBytes = connection.contentLengthLong.takeIf { it > 0L }
                ?: release.apkSizeBytes.coerceAtLeast(0L)
            var downloaded = 0L
            var lastEmittedMs = 0L

            connection.inputStream.use { input ->
                targetFile.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val now = System.currentTimeMillis()
                        if (now - lastEmittedMs >= 50L || (totalBytes > 0L && downloaded >= totalBytes)) {
                            lastEmittedMs = now
                            val fraction = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            emit(UpdateDownloadState.Downloading(downloaded, totalBytes, fraction))
                        }
                    }
                }
            }

            emit(UpdateDownloadState.Downloading(downloaded, maxOf(totalBytes, downloaded), 1f))
            emit(UpdateDownloadState.ReadyToInstall(targetFile))
        } catch (e: Exception) {
            targetFile.delete()
            emit(UpdateDownloadState.Failed(e.localizedMessage ?: "Download failed"))
        } finally {
            connection?.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    private fun openFollowingRedirects(startUrl: String, maxRedirects: Int = 5): HttpURLConnection {
        var currentUrl = URL(startUrl)
        repeat(maxRedirects) {
            if (!currentUrl.protocol.equals("https", ignoreCase = true)) {
                throw SecurityException("Refusing non-HTTPS APK download redirect")
            }
            val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = 30_000
                setRequestProperty("User-Agent", "CarShare-Android")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                if (next.isNullOrBlank()) {
                    throw java.io.IOException("Redirect response missing Location header (HTTP $code)")
                }
                currentUrl = URL(currentUrl, next)
            } else {
                return conn
            }
        }
        throw java.io.IOException("Too many redirects while downloading APK")
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createInstallPermissionIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createInstallApkIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
