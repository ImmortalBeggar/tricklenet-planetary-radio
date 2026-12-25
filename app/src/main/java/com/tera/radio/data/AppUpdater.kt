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

/**
 * Handles automatic GitHub release checks and in-app APK download + installation
 * via Android's [DownloadManager] into the shared Downloads folder.
 */
class AppUpdater(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient(),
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
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url")
                            break
                        }
                    }
                }
                UpdateInfo(
                    versionName = tag,
                    apkUrl = apkUrl,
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
        val fileName = "tricklenet-planetary-radio-v${info.versionName}.apk"
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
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
                runCatching { ctx.unregisterReceiver(this) }
                val apkUri = dm.getUriForDownloadedFile(downloadId) ?: return
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
                }
                ctx.startActivity(installIntent)
            }
        }

        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(receiver, filter)
        }
    }

    private fun isNewer(latest: String, current: String): Boolean {
        val l = latest.split('.').mapNotNull { it.toIntOrNull() }
        val c = current.split('.').mapNotNull { it.toIntOrNull() }
        val max = maxOf(l.size, c.size)
        for (i in 0 until max) {
            val lv = l.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (lv != cv) return lv > cv
        }
        return false
    }
}
