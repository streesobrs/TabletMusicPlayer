package com.streesobrs.tabletmusicplayer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.streesobrs.tabletmusicplayer.update.UpdateChannel
import com.streesobrs.tabletmusicplayer.update.UpdateStatus
import com.streesobrs.tabletmusicplayer.update.UpdateUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    songsCount: Int,
    albumsCount: Int,
    isLoading: Boolean,
    versionName: String,
    updateState: UpdateUiState,
    updateChannel: UpdateChannel,
    onSelectChannel: (UpdateChannel) -> Unit,
    onRescan: () -> Unit,
    onClearRecent: () -> Unit,
    onCheckUpdate: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val updateSubtitle = when (val status = updateState.status) {
        UpdateStatus.Idle -> "当前版本 v$versionName，点击检查${updateChannel.shortName}更新"
        UpdateStatus.Checking -> "正在检查更新…"
        UpdateStatus.UpToDate -> "当前已是最新${updateChannel.shortName} v$versionName"
        is UpdateStatus.Available -> "发现新${updateChannel.shortName} v${status.info.versionName}，点击查看"
        is UpdateStatus.Downloading -> "后台下载新版本 ${(status.progress * 100f).roundToInt()}%，息屏不中断"
        is UpdateStatus.Downloaded -> "新版本 v${status.info.versionName} 已下载，点击安装"
        is UpdateStatus.NeedsPermission -> "新版本 v${status.info.versionName} 待安装，需允许安装未知应用"
        is UpdateStatus.Failed -> "上次检查失败：${status.message}，点击重试"
    }
    var showChannelDialog by remember { mutableStateOf(false) }
    val buildTypeLabel = if (versionName.contains("-debug", ignoreCase = true)) "Debug 测试版" else "Release 正式版"
    val updateBusy = updateState.status is UpdateStatus.Checking ||
        updateState.status is UpdateStatus.Downloading
    val hasUpdate = updateState.status is UpdateStatus.Available ||
        updateState.status is UpdateStatus.Downloaded ||
        updateState.status is UpdateStatus.NeedsPermission

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 28.dp, end = 28.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column {
                Text(text = "设置", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "音乐库与播放器信息",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        item {
            SectionLabel("音乐库")
            SettingGroup {
                SettingRow(
                    icon = Icons.Rounded.Refresh,
                    title = "重新扫描音乐库",
                    subtitle = "当前共 $songsCount 首歌曲 · $albumsCount 张专辑",
                    onClick = {
                        if (!isLoading) {
                            onRescan()
                            onMessage("正在重新扫描音乐库…")
                        }
                    },
                    trailing = if (isLoading) {
                        { CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp) }
                    } else null,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                SettingRow(
                    icon = Icons.Rounded.History,
                    title = "清除最近播放",
                    subtitle = "清空“最近播放”列表，不影响歌单与收藏",
                    onClick = {
                        onClearRecent()
                        onMessage("已清除最近播放记录")
                    },
                )
            }
        }
        item {
            SectionLabel("播放")
            SettingGroup {
                SettingRow(
                    icon = Icons.Rounded.Headphones,
                    title = "后台播放",
                    subtitle = "支持通知栏、锁屏与耳机按键控制，切换应用后音乐继续播放",
                )
            }
        }
        item {
            SectionLabel("关于")
            SettingGroup {
                SettingRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = "检查更新",
                    subtitle = updateSubtitle,
                    onClick = { if (!updateBusy) onCheckUpdate() },
                    trailing = when {
                        updateBusy -> {
                            { CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp) }
                        }
                        hasUpdate -> {
                            {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                ) {
                                    Text(
                                        text = "新版本",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                        else -> null
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                SettingRow(
                    icon = Icons.Rounded.SwapHoriz,
                    title = "更新渠道",
                    subtitle = "当前：${updateChannel.label} · ${updateChannel.summary}",
                    onClick = { showChannelDialog = true },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                SettingRow(
                    icon = Icons.Rounded.Info,
                    title = "Tablet Music Player",
                    subtitle = "版本 v$versionName（$buildTypeLabel）· 为平板打造的本地音乐播放器\nJetpack Compose · Material 3 · Media3",
                )
            }
        }
        item {
            Text(
                text = "本地播放 · 仅检查更新时访问网络 · 所有数据仅保存在本机",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }

    if (showChannelDialog) {
        UpdateChannelDialog(
            current = updateChannel,
            onSelect = { channel ->
                showChannelDialog = false
                if (channel != updateChannel) onSelectChannel(channel)
            },
            onDismiss = { showChannelDialog = false },
        )
    }
}

@Composable
private fun UpdateChannelDialog(
    current: UpdateChannel,
    onSelect: (UpdateChannel) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("更新渠道") },
        text = {
            Column {
                UpdateChannel.entries.forEach { channel ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(channel) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = channel == current, onClick = { onSelect(channel) })
                        Spacer(Modifier.width(4.dp))
                        Column(Modifier.weight(1f)) {
                            Text(text = channel.label, style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = channel.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "两个渠道共用同一签名，可互相覆盖安装；切换后会立即重新检查更新。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        },
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 4.dp),
    )
}

@Composable
private fun SettingGroup(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column { content() }
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        } else if (onClick != null) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
