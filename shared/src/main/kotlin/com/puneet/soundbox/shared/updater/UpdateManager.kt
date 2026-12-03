package com.puneet.soundbox.shared.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.content.FileProvider
import com.puneet.soundbox.shared.config.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@Serializable
data class GitHubAsset(
    val name: String,
    val browser_download_url: String,
    val size: Long = 0
)

@Serializable
data class GitHubRelease(
    val tag_name: String,
    val name: String? = null,
    val body: String? = null,
    val published_at: String? = null,
    val assets: List<GitHubAsset> = emptyList()
)

sealed class UpdateStatus {
    object Idle : UpdateStatus()
    object Checking : UpdateStatus()
    data class UpdateAvailable(
        val version: String,
        val releaseNotes: String,
        val downloadUrl: String,
        val assetName: String
    ) : UpdateStatus()
    object UpToDate : UpdateStatus()
    data class Downloading(val progressPercent: Int) : UpdateStatus()
    data class ReadyToInstall(val apkFile: File) : UpdateStatus()
    data class Error(val message: String) : UpdateStatus()
}

class UpdateManager(
    private val context: Context,
    private val targetAppType: String // "PHONE" or "TV"
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    private val _updateStatus = MutableStateFlow<UpdateStatus>(UpdateStatus.Idle)
    val updateStatus: StateFlow<UpdateStatus> = _updateStatus.asStateFlow()

    suspend fun checkForUpdates(): UpdateStatus = withContext(Dispatchers.IO) {
        _updateStatus.value = UpdateStatus.Checking
        try {
            val request = Request.Builder()
                .url(AppConfig.GITHUB_RELEASE_API)
                .addHeader("Accept", "application/vnd.github.v3+json")
                .addHeader("User-Agent", "PayDhwani-Updater/${AppConfig.VERSION_NAME}")
                .build()

            val response = httpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                val err = UpdateStatus.UpToDate // Treat 404 or unreleased repo as up-to-date
                _updateStatus.value = err
                response.close()
                return@withContext err
            }

            val body = response.body?.string() ?: ""
            response.close()

            if (body.isBlank()) {
                val upToDate = UpdateStatus.UpToDate
                _updateStatus.value = upToDate
                return@withContext upToDate
            }

            val release = json.decodeFromString(GitHubRelease.serializer(), body)
            val latestVersion = release.tag_name.removePrefix("v").trim()
            val currentVersion = AppConfig.VERSION_NAME.removePrefix("v").trim()

            if (isNewerVersion(latestVersion, currentVersion)) {
                // Find matching asset: PayDhwani-phone.apk or PayDhwani-tv.apk
                val targetPrefix = if (targetAppType == "PHONE") "phone" else "tv"
                val matchingAsset = release.assets.find {
                    it.name.contains(targetPrefix, ignoreCase = true) && it.name.endsWith(".apk")
                } ?: release.assets.firstOrNull { it.name.endsWith(".apk") }

                if (matchingAsset != null) {
                    val available = UpdateStatus.UpdateAvailable(
                        version = release.tag_name,
                        releaseNotes = release.body ?: "Performance improvements and bug fixes.",
                        downloadUrl = matchingAsset.browser_download_url,
                        assetName = matchingAsset.name
                    )
                    _updateStatus.value = available
                    return@withContext available
                }
            }

            val upToDate = UpdateStatus.UpToDate
            _updateStatus.value = upToDate
            upToDate
        } catch (e: Exception) {
            val err = UpdateStatus.Error(e.message ?: "Failed to check for updates")
            _updateStatus.value = err
            err
        }
    }

    suspend fun downloadAndInstallApk(downloadUrl: String, assetName: String) = withContext(Dispatchers.IO) {
        try {
            _updateStatus.value = UpdateStatus.Downloading(0)

            val request = Request.Builder()
                .url(downloadUrl)
                .addHeader("User-Agent", "PayDhwani-Updater")
                .build()

            val response = httpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                _updateStatus.value = UpdateStatus.Error("Download failed with HTTP ${response.code}")
                response.close()
                return@withContext
            }

            val body = response.body ?: throw IllegalStateException("Empty response body")
            val totalBytes = body.contentLength()

            val downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.cacheDir
            val destinationFile = File(downloadDir, assetName)
            if (destinationFile.exists()) destinationFile.delete()

            body.byteStream().use { input ->
                FileOutputStream(destinationFile).use { output ->
                    val buffer = ByteArray(8 * 1024)
                    var bytesRead: Int
                    var totalDownloaded = 0L

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalDownloaded += bytesRead
                        if (totalBytes > 0) {
                            val percent = ((totalDownloaded * 100) / totalBytes).toInt()
                            _updateStatus.value = UpdateStatus.Downloading(percent)
                        }
                    }
                    output.flush()
                }
            }
            response.close()

            _updateStatus.value = UpdateStatus.ReadyToInstall(destinationFile)

            // Trigger system installer
            launchApkInstaller(destinationFile)
        } catch (e: Exception) {
            _updateStatus.value = UpdateStatus.Error("Download error: ${e.message}")
        }
    }

    fun launchApkInstaller(apkFile: File) {
        try {
            val contentUri: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apkFile
                )
            } else {
                Uri.fromFile(apkFile)
            }

            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
        } catch (_: Exception) {}
    }

    private fun isNewerVersion(remote: String, local: String): Boolean {
        val rParts = remote.split(".").mapNotNull { it.toIntOrNull() }
        val lParts = local.split(".").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(rParts.size, lParts.size)

        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }
}
