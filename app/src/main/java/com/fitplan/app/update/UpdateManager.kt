package com.fitplan.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.fitplan.app.BuildConfig
import com.fitplan.app.data.AppPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@Serializable
private data class GhAsset(
    val name: String = "",
    @SerialName("browser_download_url") val url: String = "",
    val size: Long = 0,
)

@Serializable
private data class GhRelease(
    val name: String? = null,
    val body: String? = null,
    @SerialName("tag_name") val tag: String? = null,
    val assets: List<GhAsset> = emptyList(),
)

data class ReleaseInfo(
    val buildNumber: Int,
    val notes: String,
    val apkUrl: String,
    val sizeBytes: Long,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: ReleaseInfo) : UpdateState
    data class Downloading(val info: ReleaseInfo, val progress: Float) : UpdateState
    data class NeedsPermission(val file: File) : UpdateState
    data class ReadyToInstall(val file: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

/**
 * Self-updater: compares the "latest" GitHub Release build number with the installed
 * versionCode, downloads the APK and hands it to the system installer.
 * All network failures are swallowed for automatic checks (offline-first app).
 */
class UpdateManager(private val context: Context, private val prefs: AppPrefs) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private val updatesDir get() = File(context.cacheDir, "updates").apply { mkdirs() }

    val installedBuild: Int get() = BuildConfig.VERSION_CODE

    /** Removes downloaded APKs that are no longer needed. */
    fun cleanupOldApks() {
        updatesDir.listFiles()?.forEach { it.delete() }
    }

    /**
     * @param manual true when the user pressed "check for updates" (shows errors / up-to-date).
     * Automatic checks run at most every [AUTO_INTERVAL_MS].
     */
    suspend fun check(manual: Boolean) {
        if (!manual) {
            val last = prefs.lastUpdateCheck()
            if (System.currentTimeMillis() - last < AUTO_INTERVAL_MS) return
        }
        if (_state.value is UpdateState.Downloading) return
        _state.value = UpdateState.Checking
        val result = runCatching { fetchLatest() }
        prefs.setLastUpdateCheck(System.currentTimeMillis())
        val info = result.getOrNull()
        _state.value = when {
            info != null && info.buildNumber > installedBuild -> {
                if (!manual && prefs.dismissedBuild() >= info.buildNumber) UpdateState.Idle
                else UpdateState.Available(info)
            }
            info != null -> if (manual) UpdateState.UpToDate else UpdateState.Idle
            manual -> UpdateState.Failed("לא הצלחנו לבדוק עדכונים. בדוק את החיבור לאינטרנט ונסה שוב.")
            else -> UpdateState.Idle
        }
        if (info != null && info.buildNumber <= installedBuild) cleanupOldApks()
    }

    suspend fun postpone() {
        val s = _state.value
        if (s is UpdateState.Available) prefs.setDismissedBuild(s.info.buildNumber)
        _state.value = UpdateState.Idle
    }

    fun dismiss() {
        _state.value = UpdateState.Idle
    }

    suspend fun download(info: ReleaseInfo) {
        _state.value = UpdateState.Downloading(info, 0f)
        val file = runCatching { downloadApk(info) }.getOrNull()
        if (file == null) {
            _state.value = UpdateState.Failed("ההורדה נכשלה. נסה שוב מאוחר יותר.")
            return
        }
        _state.value = if (canInstall()) UpdateState.ReadyToInstall(file) else UpdateState.NeedsPermission(file)
    }

    fun canInstall(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun unknownSourcesIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Called when returning from the "install unknown apps" settings screen. */
    fun recheckPermission() {
        val s = _state.value
        if (s is UpdateState.NeedsPermission && canInstall()) _state.value = UpdateState.ReadyToInstall(s.file)
    }

    fun launchInstaller(file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure { _state.value = UpdateState.Failed("לא ניתן לפתוח את מתקין המערכת.") }
    }

    private suspend fun fetchLatest(): ReleaseInfo? = withContext(Dispatchers.IO) {
        val conn = (URL("https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/tags/latest")
            .openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "FitPlan-Android")
        }
        try {
            if (conn.responseCode != 200) return@withContext null
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val rel = json.decodeFromString(GhRelease.serializer(), text)
            val asset = rel.assets.firstOrNull { it.name.endsWith(".apk") } ?: return@withContext null
            val build = parseBuildNumber(rel.name, rel.body) ?: return@withContext null
            ReleaseInfo(build, cleanNotes(rel.body.orEmpty()), asset.url, asset.size)
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun downloadApk(info: ReleaseInfo): File = withContext(Dispatchers.IO) {
        cleanupOldApks()
        val target = File(updatesDir, "FitPlan-${info.buildNumber}.apk")
        val tmp = File(updatesDir, "download.tmp")
        var url = URL(info.apkUrl)
        var conn: HttpURLConnection
        var redirects = 0
        // Follow GitHub's redirect to the asset CDN (may switch hosts, which HttpURLConnection won't do itself).
        while (true) {
            conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "FitPlan-Android")
                setRequestProperty("Accept", "application/octet-stream")
            }
            val code = conn.responseCode
            if (code in 300..399 && redirects < 5) {
                url = URL(url, conn.getHeaderField("Location"))
                conn.disconnect()
                redirects++
                continue
            }
            if (code != 200) error("HTTP $code")
            break
        }
        val total = conn.contentLengthLong.takeIf { it > 0 } ?: info.sizeBytes
        conn.inputStream.use { input ->
            tmp.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                var read: Int
                var done = 0L
                var lastEmit = 0L
                while (input.read(buf).also { read = it } >= 0) {
                    out.write(buf, 0, read)
                    done += read
                    if (total > 0 && done - lastEmit > 128 * 1024) {
                        lastEmit = done
                        _state.value = UpdateState.Downloading(info, (done.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
        }
        conn.disconnect()
        if (!tmp.renameTo(target)) error("rename failed")
        target
    }

    companion object {
        const val AUTO_INTERVAL_MS = 4L * 60 * 60 * 1000

        /** Extracts the build number from "FitPlan build 42" or a "versionCode: 42" line. */
        fun parseBuildNumber(name: String?, body: String?): Int? {
            Regex("""build\s+(\d+)""", RegexOption.IGNORE_CASE).find(name.orEmpty())
                ?.let { return it.groupValues[1].toIntOrNull() }
            Regex("""versionCode:\s*(\d+)""").find(body.orEmpty())
                ?.let { return it.groupValues[1].toIntOrNull() }
            return null
        }

        fun cleanNotes(body: String): String = body.lines()
            .filterNot { it.startsWith("## FitPlan build") || it.startsWith("versionCode:") }
            .joinToString("\n")
            .replace("### Recent changes", "מה חדש:")
            .trim()
    }
}
