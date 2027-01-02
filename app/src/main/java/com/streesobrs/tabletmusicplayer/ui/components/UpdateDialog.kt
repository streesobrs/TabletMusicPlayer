package com.streesobrs.tabletmusicplayer.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.streesobrs.tabletmusicplayer.update.UpdateStatus
import com.streesobrs.tabletmusicplayer.update.UpdateUiState
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 应用内更新弹窗：展示新版本信息与更新日志、下载进度、安装引导。
 */
@Composable
fun UpdateDialog(
    state: UpdateUiState,
    currentVersion: String,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
) {
    if (!state.dialogVisible) return
    val status = state.status

    if (status is UpdateStatus.Checking) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("检查更新") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(14.dp))
                    Text("正在获取最新版本信息…")
                }
            },
            confirmButton = {},
        )
        return
    }

    val info = when (status) {
        is UpdateStatus.Available -> status.info
        is UpdateStatus.Downloading -> status.info
        is UpdateStatus.Downloaded -> status.info
        is UpdateStatus.NeedsPermission -> status.info
        else -> null
    } ?: return

    val downloading = status is UpdateStatus.Downloading
    val titleText = when (status) {
        is UpdateStatus.Downloaded, is UpdateStatus.NeedsPermission -> "新版本已下载"
        else -> "发现新版本 v${info.versionName}"
    }

    AlertDialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        title = { Text(titleText) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "当前版本 v$currentVersion  →  新版本 v${info.versionName}",
                    style = MaterialTheme.typography.titleSmall,
                )
                if (info.sizeBytes > 0L) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "安装包大小 ${formatSize(info.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))

                when (status) {
                    is UpdateStatus.Downloading -> {
                        val percent = (status.progress * 100f).roundToInt().coerceIn(0, 100)
                        LinearProgressIndicator(
                            progress = { status.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "正在下载 $percent% · ${formatSize(status.downloadedBytes)} / ${formatSize(status.totalBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "息屏或切到后台也会继续下载，可在通知栏查看进度或取消",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    is UpdateStatus.Downloaded -> {
                        Text(
                            text = "安装包已下载完成，点击“立即安装”打开系统安装程序。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    is UpdateStatus.NeedsPermission -> {
                        Text(
                            text = "安装包已下载完成。请在系统设置中允许本应用“安装未知应用”，返回后会自动继续安装。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    else -> Unit
                }

                if (status is UpdateStatus.Available || status is UpdateStatus.Downloading) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "更新内容",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatReleaseNotes(info.releaseNotes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            when (status) {
                is UpdateStatus.Available -> Button(onClick = onDownload) { Text("立即更新") }
                is UpdateStatus.Downloading -> TextButton(onClick = onCancelDownload) { Text("取消下载") }
                is UpdateStatus.Downloaded -> Button(onClick = onInstall) { Text("立即安装") }
                is UpdateStatus.NeedsPermission -> Button(onClick = onOpenPermissionSettings) { Text("去设置") }
                else -> Unit
            }
        },
        dismissButton = {
            if (!downloading) {
                TextButton(onClick = onDismiss) {
                    Text(if (status is UpdateStatus.NeedsPermission) "取消" else "稍后")
                }
            }
        },
    )
}

private fun formatSize(bytes: Long): String = when {
    bytes <= 0L -> "未知"
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / 1024.0 / 1024.0)
    bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}

/** 把 GitHub 自动生成的 Markdown 更新说明转成简洁的纯文本。 */
private fun formatReleaseNotes(raw: String): String {
    if (raw.isBlank()) return "暂无更新说明"
    val lines = mutableListOf<String>()
    for (rawLine in raw.lines()) {
        val line = rawLine.trim()
        if (line.isEmpty()) continue
        val cleaned = line
            .removePrefix("### ")
            .removePrefix("## ")
            .removePrefix("# ")
            .replace("**", "")
        if (cleaned.startsWith("Full Changelog", ignoreCase = true)) continue
        val bullet = line.startsWith("* ") || line.startsWith("- ")
        val content = if (bullet) cleaned.removePrefix("* ").removePrefix("- ") else cleaned
        lines += if (bullet) "• $content" else content
    }
    return lines.joinToString("\n").ifBlank { "暂无更新说明" }
}
