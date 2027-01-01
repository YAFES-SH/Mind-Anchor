package com.example.update

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

data class ReleaseInfo(
    val versionTag: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long = 0L,
    val expectedSha256: String = "",
    val sha256AssetUrl: String = "",
    val sourceTag: String = ""
)

sealed class UpdateCheckResult {
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class UpdateAvailable(val release: ReleaseInfo, val currentVersion: String) : UpdateCheckResult()
    data class NotConfigured(val message: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

data class ReleaseNoteEntry(
    val tag: String,
    val title: String,
    val body: String,
    val htmlUrl: String,
    val badgeLabel: String
)

sealed class ChangelogResult {
    data class Loaded(
        val title: String,
        val body: String,
        val sourceUrl: String = "",
        val badgeLabel: String = "GitHub Release",
        val isFallback: Boolean = false,
        val releases: List<ReleaseNoteEntry> = emptyList()
    ) : ChangelogResult()
    data class NotConfigured(val message: String) : ChangelogResult()
    data class Error(val message: String) : ChangelogResult()
}

sealed class ReleaseNoteBlock {
    data class Heading(val text: String) : ReleaseNoteBlock()
    data class Bullet(val text: String) : ReleaseNoteBlock()
    data class Paragraph(val text: String) : ReleaseNoteBlock()
    data class CodeBlock(val language: String, val code: String) : ReleaseNoteBlock()
}

sealed class UpdateDownloadState {
    data object Idle : UpdateDownloadState()
    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progress: Float?
    ) : UpdateDownloadState()
    data object Verifying : UpdateDownloadState()
    data class ReadyToInstall(val apkFile: File, val versionTag: String) : UpdateDownloadState()
    data class NeedsPermission(val apkFile: File, val versionTag: String) : UpdateDownloadState()
    data class Error(val message: String) : UpdateDownloadState()
}

sealed class InstallLaunchResult {
    data object Launched : InstallLaunchResult()
    data object NeedsPermission : InstallLaunchResult()
    data class Failed(val message: String) : InstallLaunchResult()
}

object UpdateChecker {
    private const val MAX_REDIRECTS = 6
    private const val UPDATES_DIR = "updates"
    private const val APK_MIME = "application/vnd.android.package-archive"

    const val BUNDLED_VERSION_TAG = "v1.0.0"

    val BUNDLED_RELEASE_NOTES = """
        ### Added
        - **Offline-first flashcard decks** stored locally with Room (SQLite) — no accounts, servers, ads, or analytics.
        - **SM-2 spaced repetition** engine with recall grades (`Forgot`, `Hard`, `Got it`, `Easy`), full-deck review, and single-card play mode.
        - **Flat diagonal-gradient deck cards** with frosted-glass squircle badges, category chips, and custom color palettes.
        - **Per-card local reminders** powered by `AlarmManager` with date picker, Daily / Once scheduling, and automatic restore after reboot.
        - **Progress & analytics** screen with streaks, 7 / 14 / 30-day activity charts, mastered card count, and recall accuracy.
        - **Privacy & app lock** with a salted SHA-256 4-digit PIN and Fingerprint / Face scan via `BiometricPrompt`.
        - **Portable JSON backups** via Android's Storage Access Framework with duplicate-safe merge import.
        - **Zero-permission Photo Picker** for local profile avatars.
        - **In-app GitHub updater** with live download progress bar, cancel/retry, SHA-256 verification, and on-device APK install.

        ### Changed
        - Minimum supported OS set to **Android 11 (API 30)** through **Android 17 (API 37)**.
    """.trimIndent()

    fun bundledChangelog(
        sourceUrl: String = "",
        currentVersion: String = BUNDLED_VERSION_TAG
    ): ChangelogResult.Loaded {
        val versionTag = formatVersionTag(currentVersion)
        return ChangelogResult.Loaded(
            title = "Release $versionTag",
            body = BUNDLED_RELEASE_NOTES,
            sourceUrl = sourceUrl,
            badgeLabel = "Built-in · $versionTag",
            isFallback = true
        )
    }

    fun parseReleaseNotes(markdown: String): List<ReleaseNoteBlock> {
        val blocks = mutableListOf<ReleaseNoteBlock>()
        var inCodeBlock = false
        var codeLang = ""
        val codeLines = mutableListOf<String>()

        fun flushCodeBlock() {
            val code = codeLines.joinToString("\n").trimEnd()
            if (code.isNotBlank()) {
                blocks += ReleaseNoteBlock.CodeBlock(language = codeLang, code = code)
            }
            codeLines.clear()
            codeLang = ""
            inCodeBlock = false
        }

        for (rawLine in markdown.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.startsWith("```")) {
                if (inCodeBlock) {
                    flushCodeBlock()
                } else {
                    inCodeBlock = true
                    codeLang = trimmed.removePrefix("```").trim()
                }
                continue
            }
            if (inCodeBlock) {
                codeLines += rawLine
                continue
            }
            if (trimmed.isEmpty() || trimmed.startsWith("---")) continue
            when {
                trimmed.startsWith("#") -> {
                    val heading = trimmed.trimStart('#').trim()
                    if (heading.isNotEmpty()) blocks += ReleaseNoteBlock.Heading(heading)
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    val item = trimmed.drop(2).trim()
                    if (item.isNotEmpty()) blocks += ReleaseNoteBlock.Bullet(item)
                }
                else -> {
                    val cleaned = trimmed.removePrefix("> ").trim()
                    if (cleaned.isNotEmpty()) blocks += ReleaseNoteBlock.Paragraph(cleaned)
                }
            }
        }
        if (inCodeBlock) flushCodeBlock()
        return blocks
    }

    fun isRepoConfigured(repo: String): Boolean {
        val trimmed = repo.trim()
        return trimmed.contains('/') &&
            !trimmed.startsWith("your-username/") &&
            !trimmed.contains(" ")
    }

    fun isUrlConfigured(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.startsWith("https://") && !trimmed.contains("your-username")
    }

    /**
     * Normalizes a version string to at least 3-digit semver without a leading "v"
     * (e.g. "v1.0" -> "1.0.0", "1.0.1" -> "1.0.1", "v1.2-beta.1" -> "1.2.0-beta.1").
     */
    fun normalizeVersion(version: String): String {
        val cleaned = version.trim().removePrefix("v").removePrefix("V")
        if (cleaned.isEmpty()) return "0.0.0"
        val suffixStart = listOf('-', '+')
            .map { cleaned.indexOf(it) }
            .filter { it >= 0 }
            .minOrNull()
        val core = if (suffixStart != null) cleaned.substring(0, suffixStart) else cleaned
        val suffix = if (suffixStart != null) cleaned.substring(suffixStart) else ""
        val parts = core.split('.').toMutableList()
        if (parts.none { part -> part.any(Char::isDigit) }) return cleaned
        val numericParts = parts.map { part ->
            part.takeWhile(Char::isDigit).toIntOrNull()?.toString() ?: "0"
        }.toMutableList()
        while (numericParts.size < 3) numericParts.add("0")
        return numericParts.joinToString(".") + suffix
    }

    /**
     * Formats any version or release tag as a 3-digit "v"-prefixed tag
     * (e.g. "1.0" -> "v1.0.0", "v1.0.1" -> "v1.0.1").
     */
    fun formatVersionTag(version: String): String {
        val trimmed = version.trim()
        if (trimmed.isEmpty()) return BUNDLED_VERSION_TAG
        val normalized = normalizeVersion(trimmed)
        return if (normalized.firstOrNull()?.isDigit() == true) "v$normalized" else trimmed
    }

    /**
     * Compares dotted numeric version strings (e.g. "v1.2.0" vs "v1.10.0").
     * Returns > 0 if [a] is newer than [b], < 0 if older, 0 if equal.
     */
    fun compareVersions(a: String, b: String): Int {
        val partsA = parseNumericParts(a)
        val partsB = parseNumericParts(b)
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.1f MB", mb)
    }

    private fun parseNumericParts(version: String): List<Int> {
        val cleaned = version.trim().removePrefix("v").removePrefix("V")
        val core = cleaned.substringBefore('-').substringBefore('+')
        return core.split('.')
            .map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
    }

    private fun sanitizeFileName(name: String, fallbackTag: String): String {
        val clean = name.trim().replace(Regex("[^A-Za-z0-9._-]"), "_")
        return if (clean.endsWith(".apk", ignoreCase = true) && clean.length > 4) {
            clean
        } else {
            val safeTag = fallbackTag.replace(Regex("[^A-Za-z0-9._-]"), "_")
            "MindAnchor-$safeTag.apk"
        }
    }

    private fun openWithRedirects(
        startUrl: String,
        currentVersion: String,
        accept: String? = null
    ): HttpURLConnection {
        var currentUrl = startUrl
        repeat(MAX_REDIRECTS) {
            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "MindAnchor-Android/$currentVersion")
                if (accept != null) setRequestProperty("Accept", accept)
            }
            val code = connection.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect missing Location header.")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return connection
            }
        }
        throw IllegalStateException("Too many redirects while contacting server.")
    }

    suspend fun checkLatestRelease(
        repo: String,
        currentVersion: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (!isRepoConfigured(repo)) {
            return@withContext UpdateCheckResult.NotConfigured(
                "GitHub update link is not configured yet. Set GITHUB_REPO in gradle.properties."
            )
        }
        var connection: HttpURLConnection? = null
        try {
            connection = openWithRedirects(
                startUrl = "https://api.github.com/repos/${repo.trim()}/releases/latest",
                currentVersion = currentVersion,
                accept = "application/vnd.github+json"
            )

            val code = connection.responseCode
            if (code !in 200..299) {
                val hint = when (code) {
                    404 -> "No published GitHub release found yet."
                    403 -> "GitHub rate limit reached. Please try again shortly."
                    else -> "Server returned HTTP $code."
                }
                return@withContext UpdateCheckResult.Error(hint)
            }

            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").trim()
            val notes = json.optString("body", "").trim()
            val assets = json.optJSONArray("assets")

            var apkUrl = ""
            var apkName = ""
            var apkSize = 0L
            var apkDigest = ""
            var shaAssetUrl = ""

            if (assets != null) {
                var fallbackUrl = ""
                var fallbackName = ""
                var fallbackSize = 0L
                var fallbackDigest = ""

                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name", "").trim()
                    val url = asset.optString("browser_download_url", "").trim()
                    if (url.isEmpty()) continue

                    if (name.endsWith(".apk.sha256", ignoreCase = true) ||
                        name.startsWith("SHA256SUMS", ignoreCase = true)
                    ) {
                        if (shaAssetUrl.isEmpty()) shaAssetUrl = url
                    } else if (name.endsWith(".apk", ignoreCase = true)) {
                        val size = asset.optLong("size", 0L).coerceAtLeast(0L)
                        val rawDigest = asset.optString("digest", "").trim()
                        val digest = rawDigest.removePrefix("sha256:").lowercase(Locale.US)
                            .takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }
                            .orEmpty()
                        if (!name.contains("debug", ignoreCase = true) && apkUrl.isEmpty()) {
                            apkUrl = url
                            apkName = name
                            apkSize = size
                            apkDigest = digest
                        } else if (fallbackUrl.isEmpty()) {
                            fallbackUrl = url
                            fallbackName = name
                            fallbackSize = size
                            fallbackDigest = digest
                        }
                    }
                }

                if (apkUrl.isEmpty() && fallbackUrl.isNotEmpty()) {
                    apkUrl = fallbackUrl
                    apkName = fallbackName
                    apkSize = fallbackSize
                    apkDigest = fallbackDigest
                }
            }

            if (tag.isEmpty()) {
                return@withContext UpdateCheckResult.Error("Release tag missing from GitHub response.")
            }
            val displayTag = formatVersionTag(tag)
            val normalizedCurrent = normalizeVersion(currentVersion)
            if (compareVersions(tag, normalizedCurrent) > 0) {
                if (apkUrl.isEmpty()) {
                    UpdateCheckResult.Error("Release $displayTag is published, but no APK file is attached yet.")
                } else {
                    UpdateCheckResult.UpdateAvailable(
                        release = ReleaseInfo(
                            versionTag = displayTag,
                            releaseNotes = notes,
                            apkDownloadUrl = apkUrl,
                            apkFileName = sanitizeFileName(apkName, displayTag),
                            apkSizeBytes = apkSize,
                            expectedSha256 = apkDigest,
                            sha256AssetUrl = shaAssetUrl,
                            sourceTag = tag
                        ),
                        currentVersion = normalizedCurrent
                    )
                }
            } else {
                UpdateCheckResult.UpToDate(normalizedCurrent)
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("Unable to reach GitHub right now. Check your connection and try again.")
        } finally {
            connection?.disconnect()
        }
    }

    fun selectReleasesFromJson(rawJsonArray: String, currentVersion: String, fallbackUrl: String = ""): List<ReleaseNoteEntry> {
        val array = org.json.JSONArray(rawJsonArray)
        data class Parsed(
            val tag: String,
            val body: String,
            val htmlUrl: String,
            val isPrerelease: Boolean
        )
        val parsed = mutableListOf<Parsed>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            if (obj.optBoolean("draft", false)) continue
            val rawTag = obj.optString("tag_name", "").trim()
            if (rawTag.isEmpty()) continue
            val displayTag = formatVersionTag(rawTag)
            val body = obj.optString("body", "").trim().ifBlank { BUNDLED_RELEASE_NOTES }
            val htmlUrl = obj.optString("html_url", fallbackUrl).ifBlank { fallbackUrl }
            val isPrerelease = obj.optBoolean("prerelease", false)
            parsed += Parsed(displayTag, body, htmlUrl, isPrerelease)
        }
        val sorted = parsed.sortedWith { a, b -> compareVersions(b.tag, a.tag) }
        val latestStableTag = sorted.firstOrNull { !it.isPrerelease }?.tag
        val normalizedCurrent = normalizeVersion(currentVersion)

        return sorted.map { item ->
            val isCurrent = compareVersions(item.tag, normalizedCurrent) == 0
            val badge = when {
                item.isPrerelease && isCurrent -> "Pre-release · Installed"
                item.isPrerelease -> "Pre-release"
                item.tag == latestStableTag && isCurrent -> "Latest · Installed"
                item.tag == latestStableTag -> "Latest on GitHub"
                isCurrent -> "Installed"
                else -> "GitHub Release"
            }
            ReleaseNoteEntry(
                tag = item.tag,
                title = "Release ${item.tag}",
                body = item.body,
                htmlUrl = item.htmlUrl,
                badgeLabel = badge
            )
        }
    }

    suspend fun fetchChangelog(
        changelogUrl: String,
        githubRepo: String,
        currentVersion: String
    ): ChangelogResult = withContext(Dispatchers.IO) {
        val repoUrl = if (isRepoConfigured(githubRepo)) {
            "https://github.com/${githubRepo.trim()}/releases"
        } else ""
        val currentTag = formatVersionTag(currentVersion)
        if (!isUrlConfigured(changelogUrl) && !isRepoConfigured(githubRepo)) {
            return@withContext bundledChangelog(currentVersion = currentTag)
        }
        var connection: HttpURLConnection? = null
        try {
            val useCustomUrl = isUrlConfigured(changelogUrl)
            val targetUrl = if (useCustomUrl) {
                changelogUrl.trim()
            } else {
                "https://api.github.com/repos/${githubRepo.trim()}/releases?per_page=15"
            }
            connection = openWithRedirects(
                startUrl = targetUrl,
                currentVersion = currentVersion,
                accept = if (useCustomUrl) null else "application/vnd.github+json"
            )
            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext if (code == 404) {
                    bundledChangelog(sourceUrl = repoUrl, currentVersion = currentTag)
                } else {
                    bundledChangelog(sourceUrl = repoUrl, currentVersion = currentTag).copy(
                        badgeLabel = "Offline · $currentTag"
                    )
                }
            }
            val raw = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
            if (!useCustomUrl) {
                val entries = selectReleasesFromJson(raw, currentVersion = currentVersion, fallbackUrl = repoUrl)
                val top = entries.firstOrNull()
                    ?: return@withContext bundledChangelog(sourceUrl = repoUrl, currentVersion = currentTag)
                ChangelogResult.Loaded(
                    title = top.title,
                    body = top.body,
                    sourceUrl = top.htmlUrl,
                    badgeLabel = top.badgeLabel,
                    isFallback = false,
                    releases = entries
                )
            } else {
                ChangelogResult.Loaded(
                    title = "Release notes",
                    body = raw.ifBlank { BUNDLED_RELEASE_NOTES },
                    sourceUrl = changelogUrl.trim(),
                    badgeLabel = "Remote Changelog",
                    isFallback = false
                )
            }
        } catch (_: Exception) {
            bundledChangelog(sourceUrl = repoUrl, currentVersion = currentTag).copy(
                badgeLabel = "Offline · $currentTag"
            )
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Streams the APK directly from GitHub Releases into app cache, emits live progress,
     * verifies SHA-256 when provided, and prepares it for in-device installation via FileProvider.
     */
    fun downloadUpdate(
        context: Context,
        release: ReleaseInfo,
        currentVersion: String
    ): Flow<UpdateDownloadState> = flow {
        val appContext = context.applicationContext
        val updatesDir = File(appContext.cacheDir, UPDATES_DIR).apply { mkdirs() }
        // Remove stale APKs/part files before downloading a fresh update
        updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

        val targetName = sanitizeFileName(release.apkFileName, release.versionTag)
        val partFile = File(updatesDir, "$targetName.part")
        val finalFile = File(updatesDir, targetName)

        emit(UpdateDownloadState.Downloading(0L, release.apkSizeBytes, if (release.apkSizeBytes > 0L) 0f else null))

        var connection: HttpURLConnection? = null
        try {
            connection = openWithRedirects(
                startUrl = release.apkDownloadUrl,
                currentVersion = currentVersion,
                accept = "application/octet-stream"
            )
            val code = connection.responseCode
            if (code !in 200..299) {
                emit(UpdateDownloadState.Error("Download failed (HTTP $code). Please try again."))
                return@flow
            }

            val headerLength = connection.contentLengthLong.takeIf { it > 0L } ?: 0L
            val totalBytes = if (headerLength > 0L) headerLength else release.apkSizeBytes
            val buffer = ByteArray(16 * 1024)
            var downloaded = 0L
            var lastEmitMs = 0L
            var lastPercent = -1

            connection.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val now = System.currentTimeMillis()
                        val progress = if (totalBytes > 0L) {
                            (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else null
                        val pct = progress?.let { (it * 100).toInt() } ?: -1

                        if (now - lastEmitMs >= 80L || pct != lastPercent) {
                            lastEmitMs = now
                            lastPercent = pct
                            emit(UpdateDownloadState.Downloading(downloaded, totalBytes, progress))
                        }
                    }
                    output.flush()
                }
            }

            if (partFile.length() <= 0L) {
                runCatching { partFile.delete() }
                emit(UpdateDownloadState.Error("Downloaded file was empty. Please try again."))
                return@flow
            }

            emit(UpdateDownloadState.Verifying)

            val expectedHash = release.expectedSha256.ifBlank {
                if (release.sha256AssetUrl.isNotBlank()) {
                    fetchExpectedSha256(release.sha256AssetUrl, currentVersion)
                } else ""
            }
            if (expectedHash.isNotBlank()) {
                val actualHash = computeSha256(partFile)
                if (!actualHash.equals(expectedHash, ignoreCase = true)) {
                    runCatching { partFile.delete() }
                    emit(UpdateDownloadState.Error("Download verification failed (SHA-256 mismatch). Please retry."))
                    return@flow
                }
            }

            if (finalFile.exists()) runCatching { finalFile.delete() }
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                runCatching { partFile.delete() }
            }

            if (canInstallUpdates(appContext)) {
                emit(UpdateDownloadState.ReadyToInstall(finalFile, release.versionTag))
            } else {
                emit(UpdateDownloadState.NeedsPermission(finalFile, release.versionTag))
            }
        } catch (ce: CancellationException) {
            runCatching { partFile.delete() }
            throw ce
        } catch (e: Exception) {
            runCatching { partFile.delete() }
            emit(UpdateDownloadState.Error(e.message?.takeIf { it.isNotBlank() } ?: "Download failed. Check your connection and retry."))
        } finally {
            connection?.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    private fun fetchExpectedSha256(url: String, currentVersion: String): String {
        var connection: HttpURLConnection? = null
        return try {
            connection = openWithRedirects(url, currentVersion)
            if (connection.responseCode !in 200..299) return ""
            val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
            val candidate = text.split(Regex("\\s+")).firstOrNull().orEmpty().lowercase(Locale.US)
            if (candidate.length == 64 && candidate.all { it in '0'..'9' || it in 'a'..'f' }) candidate else ""
        } catch (_: Exception) {
            ""
        } finally {
            connection?.disconnect()
        }
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun canInstallUpdates(context: Context): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun openInstallPermissionSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = "package:${context.packageName}".toUri()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    /**
     * Launches the Android system package installer for a downloaded APK using FileProvider.
     */
    fun launchApkInstaller(context: Context, apkFile: File): InstallLaunchResult {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return InstallLaunchResult.Failed("Downloaded APK file is missing. Please download again.")
        }
        if (!canInstallUpdates(context)) {
            openInstallPermissionSettings(context)
            return InstallLaunchResult.NeedsPermission
        }
        return try {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, APK_MIME)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            InstallLaunchResult.Launched
        } catch (e: Exception) {
            InstallLaunchResult.Failed(e.message ?: "Could not open the Android installer.")
        }
    }
}
