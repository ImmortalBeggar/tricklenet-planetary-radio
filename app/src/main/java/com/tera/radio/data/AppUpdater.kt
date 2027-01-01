package com.tera.radio.data

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat
import com.tera.radio.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Handles automatic GitHub release checks, broadcast message fetching, and
 * user-confirmed APK download + installation via Android's [DownloadManager].
 */
class AppUpdater(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build(),
) {
    data class UpdateInfo(
        val versionName: String,
        val apkUrl: String?,
        val htmlUrl: String,
        val notes: String,
    )

    data class BroadcastMessage(
        val id: String,
        val title: String,
        val message: String,
        val ctaLabel: String = "",
        val ctaUrl: String = "",
    )

    suspend fun fetchBroadcast(
        url: String = "https://raw.githubusercontent.com/ImmortalBeggar/tricklenet-planetary-radio/master/broadcast.json",
    ): Result<BroadcastMessage?> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "TricklenetPlanetaryRadio/${BuildConfig.VERSION_NAME}")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val json = JSONObject(resp.body?.string().orEmpty())
                val title = json.optString("title").trim()
                val message = json.optString("message").trim()
                if (title.isBlank() && message.isBlank()) return@runCatching null
                BroadcastMessage(
                    id = json.optString("id"),
                    title = title,
                    message = message,
                    ctaLabel = json.optString("ctaLabel"),
                    ctaUrl = json.optString("ctaUrl"),
                )
            }
        }
    }

    suspend fun checkForUpdate(
        repoOwner: String = "ImmortalBeggar",
        repoName: String = "tricklenet-planetary-radio",
    ): Result<UpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://api.github.com/repos/$repoOwner/$repoName/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "TricklenetPlanetaryRadio/${BuildConfig.VERSION_NAME}")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val json = JSONObject(resp.body?.string().orEmpty())
                val tag = json.optString("tag_name").removePrefix("v").removePrefix("V")
                if (tag.isBlank() || !isNewer(tag, BuildConfig.VERSION_NAME)) return@runCatching null

                val assets = json.optJSONArray("assets")
                var apkUrl: String? = null
                var fallbackApk: String? = null
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name")
                        if (!name.endsWith(".apk", ignoreCase = true)) continue
                        val url = asset.optString("browser_download_url")
                        if (fallbackApk == null) fallbackApk = url
                        // Prefer the signed release APK over debug when both are attached.
                        if (name.contains("release", ignoreCase = true)) {
                            apkUrl = url
                            break
                        }
                    }
                }
                UpdateInfo(
                    versionName = tag,
                    apkUrl = apkUrl ?: fallbackApk,
                    htmlUrl = json.optString("html_url"),
                    notes = json.optString("body"),
                )
            }
        }
    }

    /**
     * Downloads the APK to the public Downloads directory and triggers the
     * Android package installer once the download completes.
     */
    fun downloadAndInstall(info: UpdateInfo) {
        val url = info.apkUrl ?: return
        val appCtx = context.applicationContext
        val fileName = "tricklenet-planetary-radio-v${info.versionName}.apk"
        val dm = appCtx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle("Tricklenet Radio v${info.versionName}")
            .setDescription("Downloading update...")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)

        val downloadId = dm.enqueue(request)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
                if (id != downloadId) return
                runCatching { appCtx.unregisterReceiver(this) }

                val query = DownloadManager.Query().setFilterById(downloadId)
                val status = dm.query(query)?.use { c ->
                    if (c.moveToFirst()) c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) else -1
                } ?: -1
                if (status != DownloadManager.STATUS_SUCCESSFUL) return

                val apkUri = dm.getUriForDownloadedFile(downloadId) ?: return
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
                }
                runCatching { appCtx.startActivity(installIntent) }
            }
        }

        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.registerReceiver(appCtx, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            appCtx.registerReceiver(receiver, filter)
        }
    }

    private fun isNewer(latest: String, current: String): Boolean {
        val l = latest.trim().removePrefix("v").removePrefix("V")
            .split('.').mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val c = current.trim().removePrefix("v").removePrefix("V")
            .split('.').mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val max = maxOf(l.size, c.size)
        for (i in 0 until max) {
            val lv = l.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (lv != cv) return lv > cv
        }
        return false
    }
}
