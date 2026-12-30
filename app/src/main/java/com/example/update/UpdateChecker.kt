package com.example.update

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val versionTag: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkFileName: String
)

sealed class UpdateCheckResult {
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class UpdateAvailable(val release: ReleaseInfo, val currentVersion: String) : UpdateCheckResult()
    data class NotConfigured(val message: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

sealed class ChangelogResult {
    data class Loaded(val title: String, val body: String, val sourceUrl: String = "") : ChangelogResult()
    data class NotConfigured(val message: String) : ChangelogResult()
    data class Error(val message: String) : ChangelogResult()
}

sealed class InstallStartResult {
    data class Downloading(val downloadId: Long) : InstallStartResult()
    data object NeedsInstallPermission : InstallStartResult()
    data class Failed(val message: String) : InstallStartResult()
}

object UpdateChecker {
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
     * Compares dotted numeric version strings (e.g. "v1.2.0" vs "1.10").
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

    private fun parseNumericParts(version: String): List<Int> {
        val cleaned = version.trim().removePrefix("v").removePrefix("V")
        val core = cleaned.substringBefore('-').substringBefore('+')
        return core.split('.')
            .map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
    }

    suspend fun checkLatestRelease(
        repo: String,
        currentVersion: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (!isRepoConfigured(repo)) {
            return@withContext UpdateCheckResult.NotConfigured(
                "GitHub update link will be added soon. Set GITHUB_REPO in gradle.properties when ready."
            )
        }
        var connection: HttpURLConnection? = null
        try {
            val url = URL("https://api.github.com/repos/${repo.trim()}/releases/latest")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MindAnchor-Android/$currentVersion")
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                val hint = if (code == 404) "No published GitHub release found yet." else "Server returned HTTP $code."
                return@withContext UpdateCheckResult.Error(hint)
            }

            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").trim()
            val notes = json.optString("body", "").trim()
            val assets = json.optJSONArray("assets")

            var apkUrl = ""
            var apkName = "MindAnchor-$tag.apk"
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "")
                        apkName = name
                        break
                    }
                }
            }

            if (tag.isEmpty()) {
                return@withContext UpdateCheckResult.Error("Release tag missing from GitHub response.")
            }
            if (compareVersions(tag, currentVersion) > 0 && apkUrl.isNotEmpty()) {
                UpdateCheckResult.UpdateAvailable(
                    release = ReleaseInfo(
                        versionTag = tag,
                        releaseNotes = notes,
                        apkDownloadUrl = apkUrl,
                        apkFileName = apkName
                    ),
                    currentVersion = currentVersion
                )
            } else {
                UpdateCheckResult.UpToDate(currentVersion)
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("Unable to reach GitHub right now. Check your connection and try again.")
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun fetchChangelog(
        changelogUrl: String,
        githubRepo: String,
        currentVersion: String
    ): ChangelogResult = withContext(Dispatchers.IO) {
        if (!isUrlConfigured(changelogUrl) && !isRepoConfigured(githubRepo)) {
            return@withContext ChangelogResult.NotConfigured(
                "Release notes link isn't added yet. Once you share your GitHub link, updates and full change notes will appear right here."
            )
        }
        var connection: HttpURLConnection? = null
        try {
            val targetUrl = if (isUrlConfigured(changelogUrl)) {
                changelogUrl.trim()
            } else {
                "https://api.github.com/repos/${githubRepo.trim()}/releases/latest"
            }
            val url = URL(targetUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "MindAnchor-Android/$currentVersion")
                if (!isUrlConfigured(changelogUrl)) {
                    setRequestProperty("Accept", "application/vnd.github+json")
                }
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext ChangelogResult.Error("Could not load release notes (HTTP $code).")
            }
            val raw = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
            if (!isUrlConfigured(changelogUrl)) {
                val json = JSONObject(raw)
                val tag = json.optString("tag_name", "Latest release").ifBlank { "Latest release" }
                val notes = json.optString("body", "No notes published for this release.").ifBlank { "No notes published for this release." }
                val htmlUrl = json.optString("html_url", "")
                ChangelogResult.Loaded(title = "Release $tag", body = notes, sourceUrl = htmlUrl)
            } else {
                ChangelogResult.Loaded(
                    title = "Release notes",
                    body = raw.ifBlank { "No change notes found." },
                    sourceUrl = changelogUrl.trim()
                )
            }
        } catch (_: Exception) {
            ChangelogResult.Error("Unable to load release notes right now. Check your connection and try again.")
        } finally {
            connection?.disconnect()
        }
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

    fun downloadAndInstall(context: Context, release: ReleaseInfo): InstallStartResult {
        if (!canInstallUpdates(context)) {
            openInstallPermissionSettings(context)
            return InstallStartResult.NeedsInstallPermission
        }
        return try {
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(release.apkDownloadUrl.toUri())
                .setTitle("Mind Anchor ${release.versionTag}")
                .setDescription("Downloading update APK")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, release.apkFileName)
                .setMimeType("application/vnd.android.package-archive")

            val downloadId = manager.enqueue(request)

            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context, intent: Intent) {
                    val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
                    if (id != downloadId) return
                    try {
                        ctx.applicationContext.unregisterReceiver(this)
                    } catch (_: IllegalArgumentException) {
                    }
                    try {
                        val apkUri = manager.getUriForDownloadedFile(downloadId) ?: return
                        val installIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(apkUri, "application/vnd.android.package-archive")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        ctx.startActivity(installIntent)
                    } catch (_: Exception) {
                    }
                }
            }

            val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
            ContextCompat.registerReceiver(
                context.applicationContext,
                receiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            InstallStartResult.Downloading(downloadId)
        } catch (e: Exception) {
            InstallStartResult.Failed(e.message ?: "Could not start update download.")
        }
    }
}
