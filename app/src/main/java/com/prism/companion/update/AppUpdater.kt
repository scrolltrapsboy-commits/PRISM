package com.prism.companion.update

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import android.content.pm.PackageManager
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class AppUpdateInfo(
    val versionName: String,
    val notes: String,
    val downloadUrl: String,
)

object AppUpdater {
    private const val RELEASE_API = "https://api.github.com/repos/scrolltrapsboy-commits/PRISM/releases/latest"
    private const val MAX_APK_BYTES = 100L * 1024L * 1024L

    suspend fun checkLatest(activity: Activity): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "PRISM-Companion-Android")
        }
        try {
            if (connection.responseCode == HttpURLConnection.HTTP_NOT_FOUND) return@withContext null
            if (connection.responseCode !in 200..299) throw IOException("Update server returned HTTP ${connection.responseCode}")
            val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tag = release.optString("tag_name").removePrefix("v")
            val assets = release.optJSONArray("assets") ?: return@withContext null
            var apkUrl: String? = null
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                if (asset.optString("name") == "PRISM-Companion.apk") {
                    apkUrl = asset.optString("browser_download_url").takeIf { it.startsWith("https://") }
                    break
                }
            }
            val url = apkUrl ?: return@withContext null
            val current = activity.packageManager.getPackageInfo(activity.packageName, 0).versionName ?: "1.0.0"
            if (!isNewer(tag, current)) return@withContext null
            AppUpdateInfo(tag, release.optString("body"), url)
        } finally {
            connection.disconnect()
        }
    }

    suspend fun download(activity: Activity, update: AppUpdateInfo): File = withContext(Dispatchers.IO) {
        val directory = File(activity.cacheDir, "updates").apply { mkdirs() }
        val apk = File(directory, "PRISM-Companion.apk")
        val connection = (URL(update.downloadUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "PRISM-Companion-Android")
            setRequestProperty("Accept", "application/octet-stream")
        }
        try {
            if (connection.responseCode !in 200..299) throw IOException("APK download failed: HTTP ${connection.responseCode}")
            val length = connection.contentLengthLong
            if (length > MAX_APK_BYTES) throw IOException("APK exceeds the 100 MB safety limit")
            connection.inputStream.use { input ->
                apk.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_APK_BYTES) throw IOException("APK exceeds the 100 MB safety limit")
                        output.write(buffer, 0, count)
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
        val info = activity.packageManager.getPackageArchiveInfo(apk.absolutePath, PackageManager.GET_ACTIVITIES)
            ?: throw IOException("Downloaded file is not a valid Android APK")
        if (info.packageName != activity.packageName) {
            apk.delete()
            throw IOException("Downloaded APK belongs to a different application")
        }
        if (info.versionName?.removePrefix("v") != update.versionName) {
            apk.delete()
            throw IOException("Downloaded APK version does not match the selected GitHub release")
        }
        apk
    }

    fun install(activity: Activity, apk: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.packageManager.canRequestPackageInstalls()) {
            val settings = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${activity.packageName}"))
            activity.startActivity(settings)
            return
        }
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        activity.startActivity(intent)
    }

    private fun isNewer(candidate: String, current: String): Boolean {
        fun parts(value: String) = Regex("\\d+").findAll(value).map { it.value.toIntOrNull() ?: 0 }.toList()
        val a = parts(candidate)
        val b = parts(current)
        if (a.isEmpty() || b.isEmpty()) return false
        for (i in 0 until maxOf(a.size, b.size)) {
            val left = a.getOrElse(i) { 0 }
            val right = b.getOrElse(i) { 0 }
            if (left != right) return left > right
        }
        return false
    }
}
