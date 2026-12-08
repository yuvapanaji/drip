package com.srini.drip.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.srini.drip.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

/**
 * Checks `<base>/update.json` (the latest GitHub Release), downloads the APK it points to, verifies its
 * SHA-256, then hands it to Android's own installer. Android also refuses any APK not signed with the same
 * key as the installed app, so a tampered file can never replace Drip Beta.
 */
class GithubUpdater(private val context: Context, private val baseUrl: String) : AppUpdater {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    override val state: StateFlow<UpdateState> = _state.asStateFlow()

    @Volatile private var latest: UpdateInfo? = null
    @Volatile private var lastCheck = 0L

    override fun check(force: Boolean) {
        val now = System.currentTimeMillis()
        if (_state.value is UpdateState.Downloading) return
        if (!force && now - lastCheck < CHECK_EVERY_MS) return
        lastCheck = now
        scope.launch {
            if (force) _state.value = UpdateState.Checking
            runCatching { fetchLatest() }
                .onSuccess { info ->
                    latest = info
                    _state.value = if (info != null && info.isNewerThan(BuildConfig.VERSION_CODE)) {
                        UpdateState.Available(info.versionName, info.notes)
                    } else {
                        UpdateState.UpToDate
                    }
                }
                .onFailure { e ->
                    Log.w(TAG, "Update check failed", e)
                    // Quiet when automatic (offline is normal); explain only when the player asked.
                    _state.value = if (force) UpdateState.Failed("Couldn't reach GitHub. Check your internet and try again.") else UpdateState.Idle
                }
        }
    }

    override fun install(activity: Activity) {
        val info = latest ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            _state.value = UpdateState.NeedsPermission(info.versionName)
            activity.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")),
            )
            return
        }
        if (_state.value is UpdateState.Downloading) return
        scope.launch {
            try {
                val apk = download(info)
                withContext(Dispatchers.Main) { openInstaller(activity, apk) }
                // If the player cancels Android's install screen, they can tap Update again.
                _state.value = UpdateState.Available(info.versionName, info.notes)
            } catch (e: Exception) {
                Log.w(TAG, "Update download failed", e)
                _state.value = UpdateState.Failed(e.message ?: "The download didn't work. Try again.")
            }
        }
    }

    private fun fetchLatest(): UpdateInfo? {
        val conn = open("${baseUrl}update.json")
        try {
            if (conn.responseCode == HttpURLConnection.HTTP_NOT_FOUND) return null // nothing published yet
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            return UpdateInfo(
                versionCode = json.getInt("versionCode"),
                versionName = json.getString("versionName"),
                notes = json.optString("notes", ""),
                apkUrl = json.getString("apkUrl"),
                sha256 = json.getString("sha256").lowercase(),
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun download(info: UpdateInfo): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val target = File(dir, "drip-${info.versionCode}.apk")
        dir.listFiles()?.filter { it != target }?.forEach { it.delete() } // tidy old downloads
        if (target.exists() && sha256(target) == info.sha256) return target

        _state.value = UpdateState.Downloading(info.versionName, 0f)
        val part = File(dir, target.name + ".part")
        val conn = open(info.apkUrl)
        try {
            if (conn.responseCode !in 200..299) error("The update file isn't available yet. Try again in a minute.")
            val total = conn.contentLengthLong.takeIf { it > 0 }
            conn.inputStream.use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    var lastShown = -1
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (total != null) {
                            val pct = (done * 100 / total).toInt()
                            if (pct != lastShown) {
                                lastShown = pct
                                _state.value = UpdateState.Downloading(info.versionName, pct / 100f)
                            }
                        }
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
        if (sha256(part) != info.sha256) {
            part.delete()
            error("The download was damaged. Please try again.")
        }
        part.renameTo(target)
        return target
    }

    private fun openInstaller(activity: Activity, apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activity.startActivity(intent)
    }

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 20_000
            instanceFollowRedirects = true // GitHub redirects release downloads to its file servers
            setRequestProperty("User-Agent", "DripBeta/${BuildConfig.VERSION_NAME}")
        }

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { String.format(Locale.ROOT, "%02x", it) }
    }

    private companion object {
        const val TAG = "DripUpdate"
        const val CHECK_EVERY_MS = 30 * 60 * 1000L
    }
}
