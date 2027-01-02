package com.streesobrs.tabletmusicplayer.update

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.streesobrs.tabletmusicplayer.util.HashUtils
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** 更新渠道：Release 正式版来自 GitHub 正式 Release；Debug 测试版来自滚动预发布 debug-latest。 */
enum class UpdateChannel(
    val storageValue: String,
    val label: String,
    val shortName: String,
    val summary: String,
) {
    RELEASE("release", "正式版 Release", "正式版", "只推送正式发布版本，稳定可靠"),
    DEBUG("debug", "测试版 Debug", "测试版", "每次推送到 master 自动构建，功能最新但可能不稳定");

    companion object {
        fun fromStorage(value: String?): UpdateChannel =
            entries.firstOrNull { it.storageValue == value } ?: RELEASE
    }
}

/** 一次检测到的新版本信息（来自 GitHub Release）。 */
data class UpdateInfo(
    val versionName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val releaseUrl: String,
    val sizeBytes: Long,
    val publishedAt: String,
    val sha256: String = "",
)

sealed interface UpdateStatus {
    /** 尚未检查过 */
    data object Idle : UpdateStatus

    /** 正在请求 GitHub API */
    data object Checking : UpdateStatus

    /** 当前已是最新版本 */
    data object UpToDate : UpdateStatus

    /** 发现新版本，尚未下载 */
    data class Available(val info: UpdateInfo) : UpdateStatus

    /** 正在下载 APK */
    data class Downloading(
        val info: UpdateInfo,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : UpdateStatus

    /** APK 已下载并通过校验，等待调起系统安装程序 */
    data class Downloaded(val info: UpdateInfo) : UpdateStatus

    /** APK 已下载，但尚未允许本应用「安装未知应用」 */
    data class NeedsPermission(val info: UpdateInfo) : UpdateStatus

    /** 检查或下载失败 */
    data class Failed(val message: String) : UpdateStatus
}

data class UpdateUiState(
    val status: UpdateStatus = UpdateStatus.Idle,
    val dialogVisible: Boolean = false,
)

/**
 * 应用自更新管理器：
 * 1. 请求 GitHub Releases API 获取最新版本与 APK 下载地址
 * 2. 在应用内下载 APK 到 cacheDir/update，并校验包名
 * 3. 通过 FileProvider 调起系统安装程序（需用户允许「安装未知应用」）
 *
 * 仓库地址需与 GitHub 仓库保持一致。
 */
class UpdateManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(UpdateUiState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _channel = MutableStateFlow(UpdateChannel.fromStorage(prefs.getString(KEY_CHANNEL, null)))
    val channel: StateFlow<UpdateChannel> = _channel.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var downloadJob: Job? = null

    val currentVersionName: String
        get() = runCatching {
            appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "0.0.1" }

    val currentVersionCode: Long
        get() = runCatching {
            appContext.packageManager.getPackageInfo(appContext.packageName, 0).longVersionCode
        }.getOrDefault(0L)

    /**
     * 切换更新渠道（正式版 / 测试版）：保存选择、丢弃未完成的下载并立即按新渠道检查一次。
     */
    fun setChannel(newChannel: UpdateChannel) {
        if (_channel.value == newChannel) return
        prefs.edit().putString(KEY_CHANNEL, newChannel.storageValue).apply()
        _channel.value = newChannel
        downloadJob?.cancel()
        downloadJob = null
        File(updateDir(), PART_FILE_NAME).delete()
        _state.value = UpdateUiState()
        checkForUpdates(manual = true)
    }

    /**
     * 检查最新版本。
     * @param manual 手动检查（设置页点击）时，已是最新或失败会给出提示；静默检查只在发现新版本时弹窗。
     */
    fun checkForUpdates(manual: Boolean = false) {
        val status = _state.value.status
        if (status is UpdateStatus.Checking || status is UpdateStatus.Downloading) {
            if (manual) _state.update { it.copy(dialogVisible = true) }
            return
        }
        val channel = _channel.value
        scope.launch {
            _state.update { it.copy(status = UpdateStatus.Checking) }
            try {
                val info = withContext(Dispatchers.IO) { fetchLatestForChannel(channel) }
                // 检查期间用户切换了渠道，丢弃过期结果
                if (_channel.value != channel) return@launch
                if (info != null && isNewerVersion(info.versionName, currentVersionName, channel)) {
                    _state.update { it.copy(status = UpdateStatus.Available(info), dialogVisible = true) }
                } else {
                    _state.update { it.copy(status = UpdateStatus.UpToDate, dialogVisible = false) }
                    if (manual) {
                        val tip = if (info == null) {
                            "当前渠道暂无${channel.shortName}安装包"
                        } else {
                            "当前已是最新${channel.shortName} v$currentVersionName"
                        }
                        _messages.tryEmit(tip)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_channel.value != channel) return@launch
                val msg = e.message?.takeIf { it.isNotBlank() } ?: "网络异常"
                _state.update { it.copy(status = UpdateStatus.Failed(msg), dialogVisible = false) }
                if (manual) _messages.tryEmit("检查更新失败：$msg")
            }
        }
    }

    /**
     * 判断远端版本相对当前安装版本是否应当提示更新。
     * - 主版本号更高：提示；
     * - 主版本号相同：
     *   - Release 渠道：只有远端是同一主版本的正式版（当前装的是更早的 debug 包）才提示，便于从测试版切回正式版；
     *   - Debug 渠道：当前是正式版时视为可切换到测试版；当前已是 debug 包则按后缀里的构建号比较。
     */
    private fun isNewerVersion(infoVersion: String, current: String, channel: UpdateChannel): Boolean {
        val mainCmp = compareMainVersions(infoVersion, current)
        if (mainCmp != 0) return mainCmp > 0
        return when (channel) {
            UpdateChannel.RELEASE -> compareVersions(infoVersion, current) > 0
            UpdateChannel.DEBUG -> {
                if (!current.contains(DEBUG_SUFFIX, ignoreCase = true)) true
                else compareVersions(infoVersion, current) > 0
            }
        }
    }

    /** 重新展示更新弹窗（例如用户之前点了“稍后”）。 */
    fun showDialog() {
        val status = _state.value.status
        if (status is UpdateStatus.Checking ||
            status is UpdateStatus.Available ||
            status is UpdateStatus.Downloading ||
            status is UpdateStatus.Downloaded ||
            status is UpdateStatus.NeedsPermission
        ) {
            _state.update { it.copy(dialogVisible = true) }
        }
    }

    fun dismissDialog() {
        if (_state.value.status is UpdateStatus.Downloading) return
        _state.update { it.copy(dialogVisible = false) }
    }

    /** 开始下载 APK，完成后自动尝试调起安装。 */
    fun downloadUpdate() {
        val info = (_state.value.status as? UpdateStatus.Available)?.info ?: return
        if (downloadJob?.isActive == true) return
        downloadJob = scope.launch {
            _state.update {
                it.copy(
                    status = UpdateStatus.Downloading(
                        info = info,
                        progress = 0f,
                        downloadedBytes = 0L,
                        totalBytes = info.sizeBytes,
                    ),
                    dialogVisible = true,
                )
            }
            try {
                withContext(Dispatchers.IO) { downloadApk(info) }
                _state.update { it.copy(status = UpdateStatus.Downloaded(info)) }
                installDownloadedUpdate()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.message?.takeIf { it.isNotBlank() } ?: "未知错误"
                // 下载半途失败时退出弹窗并提示，设置页中可点击重试
                _state.update { it.copy(status = UpdateStatus.Failed(msg), dialogVisible = false) }
                _messages.tryEmit("下载失败：$msg")
            }
        }
    }

    /** 取消正在进行的下载。 */
    fun cancelDownload() {
        val status = _state.value.status
        if (status !is UpdateStatus.Downloading) return
        downloadJob?.cancel()
        downloadJob = null
        File(updateDir(), PART_FILE_NAME).delete()
        _state.update { it.copy(status = UpdateStatus.Available(status.info)) }
        _messages.tryEmit("已取消下载")
    }

    /**
     * 安装已下载的 APK。
     * 若尚未获得「安装未知应用」权限，会跳转系统授权页并在返回应用时自动继续。
     */
    fun installDownloadedUpdate() {
        val info = when (val s = _state.value.status) {
            is UpdateStatus.Downloaded -> s.info
            is UpdateStatus.NeedsPermission -> s.info
            else -> return
        }
        val apk = File(updateDir(), APK_FILE_NAME)
        if (!apk.exists() || apk.length() <= 0L) {
            _state.update { it.copy(status = UpdateStatus.Available(info), dialogVisible = true) }
            _messages.tryEmit("安装包已失效，请重新下载")
            return
        }
        if (info.sha256.isNotEmpty() && !verifySha256(apk, info.sha256)) {
            apk.delete()
            _state.update { it.copy(status = UpdateStatus.Available(info), dialogVisible = true) }
            _messages.tryEmit("安装包与更新清单不一致，请重新下载（若开着加速器/代理建议先关闭）")
            return
        }
        if (!canInstallPackages()) {
            _state.update { it.copy(status = UpdateStatus.NeedsPermission(info), dialogVisible = true) }
            openInstallPermissionSettings()
            return
        }
        if (launchInstaller(apk)) {
            _state.update { it.copy(status = UpdateStatus.Downloaded(info), dialogVisible = false) }
        } else {
            _state.update {
                it.copy(
                    status = UpdateStatus.Failed("无法调起系统安装程序，请检查是否允许安装未知应用"),
                    dialogVisible = false,
                )
            }
            _messages.tryEmit("无法调起系统安装程序")
        }
    }

    /** 从系统设置返回应用时调用：如果用户已授予安装权限，自动继续安装。 */
    fun onAppResume() {
        if (_state.value.status is UpdateStatus.NeedsPermission && canInstallPackages()) {
            installDownloadedUpdate()
        }
    }

    /** 打开系统「安装未知应用」授权页面。 */
    fun openInstallPermissionSettings() {
        val packageUri = Uri.parse("package:${appContext.packageName}")
        val candidates = listOf(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, packageUri),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri),
            Intent(Settings.ACTION_SECURITY_SETTINGS),
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { appContext.startActivity(intent) }.isSuccess) return
        }
        _messages.tryEmit("无法打开系统设置，请在系统设置中允许安装未知应用")
    }

    // ---------------------------------------------------------------------
    // 内部实现
    // ---------------------------------------------------------------------

    private fun canInstallPackages(): Boolean =
        appContext.packageManager.canRequestPackageInstalls()

    private fun updateDir(): File = File(appContext.cacheDir, "update").apply { mkdirs() }

    private fun launchInstaller(apk: File): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            clipData = ClipData.newRawUri("apk", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(intent)
    }.isSuccess

    private fun fetchLatestForChannel(channel: UpdateChannel): UpdateInfo? {
        // 优先读取 Release 附件里的 update.json：
        // 走 github.com 的下载跳转（CDN），不消耗 GitHub API 的匿名 60 次/小时配额，
        // 避免开着加速器 / 代理共享出口 IP 时被 API 限流（403）。
        // 测试版渠道同时检查正式版：若正式版主版本已领先 debug-latest，则推送正式版。
        if (channel == UpdateChannel.RELEASE) return fetchForChannel(UpdateChannel.RELEASE)
        // 测试版渠道的两个来源互不影响：任一请求失败仍可使用另一个
        val debug = runCatching { fetchForChannel(UpdateChannel.DEBUG) }.getOrNull()
        val release = runCatching { fetchForChannel(UpdateChannel.RELEASE) }.getOrNull()
        return pickUpdateCandidate(channel, debug, release)
    }

    private fun fetchForChannel(channel: UpdateChannel): UpdateInfo? {
        try {
            val info = fetchManifest(channel)
            if (info != null) return info
        } catch (_: Exception) {
            // 清单不可用时回退 GitHub API（例如旧版本 Release 尚未附带 update.json）
        }
        return fetchRelease(apiUrlFor(channel), channel)
    }

    private fun apiUrlFor(channel: UpdateChannel): String =
        if (channel == UpdateChannel.RELEASE) LATEST_RELEASE_API else DEBUG_LATEST_API

    /** 读取 CI 随安装包一起上传的更新清单 update.json。 */
    private fun fetchManifest(channel: UpdateChannel): UpdateInfo? {
        val url = if (channel == UpdateChannel.RELEASE) RELEASE_MANIFEST_URL else DEBUG_MANIFEST_URL
        val conn = openConnection(url, acceptJson = false)
        try {
            val code = conn.responseCode
            if (code == 404) return null
            if (code !in 200..299) throw IOException("获取更新清单失败（HTTP $code）")

            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val declaredChannel = json.optString("channel")
            if (declaredChannel.isNotBlank() && declaredChannel != channel.storageValue) return null

            val versionName = json.optString("versionName").trim().removePrefix("v").removePrefix("V")
            if (versionName.isBlank()) return null
            val apkUrl = json.optString("apkUrl").trim()
            if (!apkUrl.startsWith("$GITHUB_WEB/")) return null

            return UpdateInfo(
                versionName = versionName,
                releaseNotes = json.optString("notes").trim(),
                downloadUrl = apkUrl,
                releaseUrl = "$GITHUB_WEB/releases",
                sizeBytes = json.optLong("sizeBytes"),
                publishedAt = json.optString("publishedAt"),
                sha256 = json.optString("sha256").trim().lowercase(),
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchRelease(apiUrl: String, channel: UpdateChannel): UpdateInfo? {
        val conn = openConnection(apiUrl, acceptJson = true)
        try {
            val code = conn.responseCode
            if (code == 404) return null
            if (code == 403 || code == 429) {
                throw IOException("GitHub 接口访问受限（加速器/代理共享 IP 易触发限流），请关闭加速器后重试")
            }
            if (code !in 200..299) throw IOException("服务器返回 HTTP $code")

            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            if (json.optBoolean("draft", false)) return null

            val rawBody = json.optString("body")
            val versionName: String
            val releaseNotes: String
            if (channel == UpdateChannel.RELEASE) {
                if (json.optBoolean("prerelease", false)) return null
                versionName = json.optString("tag_name").trim().removePrefix("v").removePrefix("V")
                releaseNotes = rawBody.trim()
            } else {
                // Debug 滚动预发布：版本号写在 Release 正文第一行的 "VERSION: x.y.z-debug.N"
                versionName = parseDebugVersion(rawBody) ?: return null
                releaseNotes = rawBody.lines()
                    .filterNot { it.trim().startsWith(DEBUG_VERSION_PREFIX, ignoreCase = true) }
                    .joinToString("\n")
                    .trim()
            }
            if (versionName.isBlank()) return null

            val apkNames = mutableListOf<Pair<String, JSONObject>>()
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) apkNames += name to asset
                }
            }
            val picked = when (channel) {
                UpdateChannel.RELEASE ->
                    apkNames.firstOrNull { it.first.endsWith("-release.apk", ignoreCase = true) }
                        ?: apkNames.firstOrNull { !it.first.contains("debug", ignoreCase = true) }
                UpdateChannel.DEBUG -> apkNames.firstOrNull { it.first.contains("debug", ignoreCase = true) }
            } ?: throw IOException(
                if (channel == UpdateChannel.DEBUG) "测试版未附带 APK 安装包" else "最新版本未附带 APK 安装包"
            )

            val apkUrl = picked.second.optString("browser_download_url").takeIf { it.isNotBlank() }
                ?: throw IOException("安装包下载地址无效")

            return UpdateInfo(
                versionName = versionName,
                releaseNotes = releaseNotes,
                downloadUrl = apkUrl,
                releaseUrl = json.optString("html_url"),
                sizeBytes = picked.second.optLong("size"),
                publishedAt = json.optString("published_at"),
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun parseDebugVersion(body: String): String? =
        body.lines()
            .firstOrNull { it.trim().startsWith(DEBUG_VERSION_PREFIX, ignoreCase = true) }
            ?.substringAfter(':')
            ?.trim()
            ?.removePrefix("v")
            ?.removePrefix("V")
            ?.takeIf { it.isNotBlank() && '-' in it }

    private suspend fun downloadApk(info: UpdateInfo) {
        val dir = updateDir()
        val target = File(dir, APK_FILE_NAME)
        val part = File(dir, PART_FILE_NAME)
        if (part.exists()) part.delete()
        if (target.exists()) target.delete()

        // 带版本号的查询参数绕开代理 / CDN 对同名 debug-latest 资产的旧缓存
        val downloadUrl = info.downloadUrl +
            (if ('?' in info.downloadUrl) "&" else "?") + "v=${info.versionName}"
        val conn = openConnection(downloadUrl, acceptJson = false)
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("下载失败（HTTP $code）")
            val total = conn.contentLengthLong.takeIf { it > 0L } ?: info.sizeBytes

            conn.inputStream.use { input ->
                FileOutputStream(part).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var lastPercent = -1
                    var lastUpdateAt = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val progress = if (total > 0L) {
                            (downloaded.toFloat() / total).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        val percent = (progress * 100).toInt()
                        val now = SystemClock.elapsedRealtime()
                        if (percent != lastPercent || now - lastUpdateAt >= 250L) {
                            lastPercent = percent
                            lastUpdateAt = now
                            _state.update { current ->
                                val status = current.status
                                if (status is UpdateStatus.Downloading) {
                                    current.copy(
                                        status = status.copy(
                                            progress = progress,
                                            downloadedBytes = downloaded,
                                            totalBytes = if (total > 0L) total else downloaded,
                                        )
                                    )
                                } else current
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (part.length() <= 0L) throw IOException("下载的文件为空")
            if (info.sha256.isNotEmpty() && !verifySha256(part, info.sha256)) {
                throw IOException("安装包校验失败，可能命中了旧缓存，请关闭加速器/代理后重试")
            }
            @Suppress("DEPRECATION")
            val archiveInfo = appContext.packageManager.getPackageArchiveInfo(part.absolutePath, 0)
                ?: throw IOException("下载的文件不是有效的 APK 安装包")
            if (archiveInfo.packageName != appContext.packageName) {
                throw IOException("下载的安装包不属于本应用")
            }
            if (!part.renameTo(target)) throw IOException("保存安装包失败")
        } finally {
            conn.disconnect()
            if (part.exists()) part.delete()
        }
    }

    private fun verifySha256(file: File, expected: String): Boolean = runCatching {
        HashUtils.sha256Hex(file).equals(expected, ignoreCase = true)
    }.getOrDefault(false)

    private fun openConnection(rawUrl: String, acceptJson: Boolean): HttpURLConnection {
        var current = URL(rawUrl)
        repeat(MAX_REDIRECTS) {
            val conn = (current.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("User-Agent", "TabletMusicPlayer/${currentVersionName}")
                if (acceptJson) {
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                }
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) throw IOException("HTTP $code 缺少跳转地址")
                current = URL(current, location)
                return@repeat
            }
            return conn
        }
        throw IOException("重定向次数过多")
    }

    companion object {
        /** 与 GitHub 仓库保持一致；仓库改名后需同步修改这里。 */
        private const val REPOSITORY = "streesobrs/TabletMusicPlayer"
        private const val GITHUB_WEB = "https://github.com/$REPOSITORY"
        private const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPOSITORY/releases/latest"

        /** Debug 渠道对应的滚动预发布标签，由 release 工作流每次构建自动更新。 */
        private const val DEBUG_LATEST_TAG = "debug-latest"
        private const val DEBUG_LATEST_API = "https://api.github.com/repos/$REPOSITORY/releases/tags/$DEBUG_LATEST_TAG"

        /** 不经过 API 的更新清单地址：正式版用 releases/latest/download 固定地址，测试版用滚动标签。 */
        private const val RELEASE_MANIFEST_URL = "$GITHUB_WEB/releases/latest/download/update.json"
        private const val DEBUG_MANIFEST_URL = "$GITHUB_WEB/releases/download/$DEBUG_LATEST_TAG/update.json"
        /** Debug 预发布正文中标记版本号的行前缀。 */
        private const val DEBUG_VERSION_PREFIX = "VERSION:"
        /** 测试版 versionName 的后缀，如 0.0.1-debug.12。 */
        private const val DEBUG_SUFFIX = "-debug"

        private const val PREFS_NAME = "update_prefs"
        private const val KEY_CHANNEL = "channel"

        private const val APK_FILE_NAME = "TabletMusicPlayer-update.apk"
        private const val PART_FILE_NAME = "$APK_FILE_NAME.part"
        private const val MAX_REDIRECTS = 5
    }
}
