package com.streesobrs.tabletmusicplayer.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.streesobrs.tabletmusicplayer.data.LyricsTextSize
import com.streesobrs.tabletmusicplayer.data.ThemeMode
import com.streesobrs.tabletmusicplayer.playback.EqualizerState
import com.streesobrs.tabletmusicplayer.playback.PlayerState
import com.streesobrs.tabletmusicplayer.ui.components.EqualizerSheet
import com.streesobrs.tabletmusicplayer.ui.components.PlaybackSpeedSheet
import com.streesobrs.tabletmusicplayer.ui.components.SleepTimerSheet
import com.streesobrs.tabletmusicplayer.update.UpdateChannel
import com.streesobrs.tabletmusicplayer.update.UpdateStatus
import com.streesobrs.tabletmusicplayer.update.UpdateUiState
import com.streesobrs.tabletmusicplayer.util.MusicUtils
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    songsCount: Int,
    albumsCount: Int,
    artistsCount: Int,
    playlistsCount: Int,
    favoritesCount: Int,
    recentCount: Int,
    isLoading: Boolean,
    versionName: String,
    updateState: UpdateUiState,
    updateChannel: UpdateChannel,
    onSelectChannel: (UpdateChannel) -> Unit,
    onRescan: () -> Unit,
    onClearRecent: () -> Unit,
    onCheckUpdate: () -> Unit,
    onMessage: (String) -> Unit,
    playerState: PlayerState,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetSleepTimerMinutes: (Long) -> Unit,
    onSetSleepTimerUntilEndOfSong: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    equalizerState: EqualizerState,
    onEqualizerPreset: (Int) -> Unit,
    onEqualizerBand: (Int, Int) -> Unit,
    onEqualizerEnabled: (Boolean) -> Unit,
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    lyricsTextSize: LyricsTextSize,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSelectLyricsTextSize: (LyricsTextSize) -> Unit,
    onOpenFeedback: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var notificationsEnabled by remember {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val buildTypeLabel = if (versionName.contains("-debug", ignoreCase = true)) "Debug 测试版" else "Release 正式版"
    val dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    var showChannelDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLyricsSizeDialog by remember { mutableStateOf(false) }
    var showClearRecentDialog by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }

    val openNotificationSettings = {
        val candidates = listOf(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}"),
            ),
        )
        val started = candidates.any { intent ->
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }.isSuccess
        }
        if (!started) onMessage("无法打开系统通知设置")
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = maxWidth >= 920.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1180.dp)
                    .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 32.dp),
            ) {
                SettingsHeader(
                    versionName = versionName,
                    buildTypeLabel = buildTypeLabel,
                    songsCount = songsCount,
                    albumsCount = albumsCount,
                    artistsCount = artistsCount,
                    playlistsCount = playlistsCount,
                    favoritesCount = favoritesCount,
                )
                Spacer(Modifier.height(18.dp))
                if (wide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(Modifier.weight(1f)) {
                            LibrarySection(
                                songsCount = songsCount,
                                albumsCount = albumsCount,
                                artistsCount = artistsCount,
                                recentCount = recentCount,
                                isLoading = isLoading,
                                onRescan = onRescan,
                                onAskClearRecent = { showClearRecentDialog = true },
                            )
                            Spacer(Modifier.height(14.dp))
                            PlaybackSection(
                                playerState = playerState,
                                equalizerState = equalizerState,
                                onOpenSpeed = { showSpeed = true },
                                onOpenSleepTimer = { showSleepTimer = true },
                                onOpenEqualizer = { showEqualizer = true },
                            )
                            Spacer(Modifier.height(14.dp))
                            LyricsSection(
                                lyricsTextSize = lyricsTextSize,
                                onOpenLyricsSize = { showLyricsSizeDialog = true },
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            AppearanceSection(
                                themeMode = themeMode,
                                dynamicColor = dynamicColor,
                                dynamicColorSupported = dynamicColorSupported,
                                onOpenTheme = { showThemeDialog = true },
                                onSetDynamicColor = onSetDynamicColor,
                            )
                            Spacer(Modifier.height(14.dp))
                            FeedbackSection(onOpenFeedback = onOpenFeedback)
                            Spacer(Modifier.height(14.dp))
                            AboutSection(
                                versionName = versionName,
                                buildTypeLabel = buildTypeLabel,
                                updateState = updateState,
                                updateChannel = updateChannel,
                                notificationsEnabled = notificationsEnabled,
                                onOpenChannel = { showChannelDialog = true },
                                onCheckUpdate = onCheckUpdate,
                                onOpenNotificationSettings = openNotificationSettings,
                            )
                            Spacer(Modifier.height(14.dp))
                            FooterNote()
                        }
                    }
                } else {
                    LibrarySection(
                        songsCount = songsCount,
                        albumsCount = albumsCount,
                        artistsCount = artistsCount,
                        recentCount = recentCount,
                        isLoading = isLoading,
                        onRescan = onRescan,
                        onAskClearRecent = { showClearRecentDialog = true },
                    )
                    Spacer(Modifier.height(14.dp))
                    PlaybackSection(
                        playerState = playerState,
                        equalizerState = equalizerState,
                        onOpenSpeed = { showSpeed = true },
                        onOpenSleepTimer = { showSleepTimer = true },
                        onOpenEqualizer = { showEqualizer = true },
                    )
                    Spacer(Modifier.height(14.dp))
                    LyricsSection(
                        lyricsTextSize = lyricsTextSize,
                        onOpenLyricsSize = { showLyricsSizeDialog = true },
                    )
                    Spacer(Modifier.height(14.dp))
                    AppearanceSection(
                        themeMode = themeMode,
                        dynamicColor = dynamicColor,
                        dynamicColorSupported = dynamicColorSupported,
                        onOpenTheme = { showThemeDialog = true },
                        onSetDynamicColor = onSetDynamicColor,
                    )
                    Spacer(Modifier.height(14.dp))
                    FeedbackSection(onOpenFeedback = onOpenFeedback)
                    Spacer(Modifier.height(14.dp))
                    AboutSection(
                        versionName = versionName,
                        buildTypeLabel = buildTypeLabel,
                        updateState = updateState,
                        updateChannel = updateChannel,
                        notificationsEnabled = notificationsEnabled,
                        onOpenChannel = { showChannelDialog = true },
                        onCheckUpdate = onCheckUpdate,
                        onOpenNotificationSettings = openNotificationSettings,
                    )
                    Spacer(Modifier.height(14.dp))
                    FooterNote()
                }
            }
        }
    }

    if (showChannelDialog) {
        SingleChoiceDialog(
            title = "更新渠道",
            options = UpdateChannel.entries.map { channel ->
                ChoiceOption(
                    value = channel,
                    label = channel.label,
                    summary = channel.summary,
                )
            },
            selected = updateChannel,
            note = "两个渠道共用同一签名，可互相覆盖安装；切换后会立即重新检查更新。",
            onSelect = { channel ->
                showChannelDialog = false
                if (channel != updateChannel) onSelectChannel(channel)
            },
            onDismiss = { showChannelDialog = false },
        )
    }

    if (showThemeDialog) {
        SingleChoiceDialog(
            title = "主题模式",
            options = ThemeMode.entries.map { mode ->
                ChoiceOption(
                    value = mode,
                    label = mode.label,
                    summary = mode.summary,
                )
            },
            selected = themeMode,
            note = "主题切换会立即生效，并保存在本机。",
            onSelect = { mode ->
                showThemeDialog = false
                onSelectThemeMode(mode)
                onMessage("主题已切换为「${mode.label}」")
            },
            onDismiss = { showThemeDialog = false },
        )
    }

    if (showLyricsSizeDialog) {
        SingleChoiceDialog(
            title = "歌词字号",
            options = listOf(
                ChoiceOption(LyricsTextSize.SMALL, "小", "紧凑，一屏显示更多歌词"),
                ChoiceOption(LyricsTextSize.MEDIUM, "标准", "默认字号"),
                ChoiceOption(LyricsTextSize.LARGE, "大", "更大更清晰，适合远距离观看"),
            ),
            selected = lyricsTextSize,
            note = "调整后歌词页立即生效。",
            onSelect = { size ->
                showLyricsSizeDialog = false
                onSelectLyricsTextSize(size)
            },
            onDismiss = { showLyricsSizeDialog = false },
        )
    }

    if (showClearRecentDialog) {
        AlertDialog(
            onDismissRequest = { showClearRecentDialog = false },
            title = { Text("清除最近播放？") },
            text = {
                Text("将清空「最近播放」列表（共 $recentCount 条记录），收藏与歌单不受影响。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearRecentDialog = false
                        onClearRecent()
                        onMessage("已清除最近播放记录")
                    },
                ) { Text("清除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearRecentDialog = false }) { Text("取消") }
            },
        )
    }

    if (showSleepTimer) {
        SleepTimerSheet(
            state = playerState,
            onDismiss = { showSleepTimer = false },
            onSelectMinutes = onSetSleepTimerMinutes,
            onUntilEndOfSong = onSetSleepTimerUntilEndOfSong,
            onCancel = onCancelSleepTimer,
        )
    }

    if (showSpeed) {
        PlaybackSpeedSheet(
            state = playerState,
            onDismiss = { showSpeed = false },
            onSelectSpeed = onSetPlaybackSpeed,
        )
    }

    if (showEqualizer) {
        EqualizerSheet(
            state = equalizerState,
            onDismiss = { showEqualizer = false },
            onPreset = onEqualizerPreset,
            onBand = onEqualizerBand,
            onEnabled = onEqualizerEnabled,
        )
    }
}

@Composable
private fun SettingsHeader(
    versionName: String,
    buildTypeLabel: String,
    songsCount: Int,
    albumsCount: Int,
    artistsCount: Int,
    playlistsCount: Int,
    favoritesCount: Int,
) {
    Column {
        Text(text = "设置", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "个性化播放器外观、歌词与音乐库",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.tertiaryContainer,
                        )
                    )
                )
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Tablet Music Player",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HeaderChip("v$versionName")
                            HeaderChip(buildTypeLabel)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth()) {
                    StatCell("歌曲", songsCount, Modifier.weight(1f))
                    StatCell("专辑", albumsCount, Modifier.weight(1f))
                    StatCell("歌手", artistsCount, Modifier.weight(1f))
                    StatCell("歌单", playlistsCount, Modifier.weight(1f))
                    StatCell("收藏", favoritesCount, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HeaderChip(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.62f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun StatCell(label: String, value: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
        )
    }
}

@Composable
private fun LibrarySection(
    songsCount: Int,
    albumsCount: Int,
    artistsCount: Int,
    recentCount: Int,
    isLoading: Boolean,
    onRescan: () -> Unit,
    onAskClearRecent: () -> Unit,
) {
    Column {
        SectionLabel("音乐库")
        SettingGroup {
            SettingRow(
                icon = Icons.Rounded.Refresh,
                title = "重新扫描音乐库",
                subtitle = "当前共 $songsCount 首歌曲 · $albumsCount 张专辑 · $artistsCount 位歌手",
                onClick = { if (!isLoading) onRescan() },
                trailing = if (isLoading) {
                    { CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp) }
                } else null,
            )
            SettingDivider()
            SettingRow(
                icon = Icons.Rounded.History,
                title = "清除最近播放",
                subtitle = if (recentCount > 0) "共 $recentCount 条记录，清除不影响歌单与收藏" else "最近播放为空",
                onClick = { if (recentCount > 0) onAskClearRecent() },
                showChevron = recentCount > 0,
                enabled = recentCount > 0,
                destructive = true,
            )
        }
    }
}

@Composable
private fun PlaybackSection(
    playerState: PlayerState,
    equalizerState: EqualizerState,
    onOpenSpeed: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
) {
    val speedText = formatSpeed(playerState.playbackSpeed)
    val timer = playerState.sleepTimer
    val sleepSubtitle = when {
        timer == null -> "到点或播完当前歌曲后自动暂停"
        timer.untilEndOfSong -> "当前歌曲播完后自动暂停"
        else -> "剩余 ${MusicUtils.formatDuration(playerState.sleepRemainingMs)}，到点后自动暂停"
    }
    val presetName = equalizerState.presetNames.getOrNull(equalizerState.preset)
    val equalizerSubtitle = when {
        !equalizerState.supported -> "当前设备或音频输出不支持系统均衡器"
        equalizerState.enabled -> "已开启${if (presetName != null) " · $presetName" else ""}，点击调节预设与频段"
        else -> "未开启，点击选择预设或调节频段"
    }
    Column {
        SectionLabel("播放与音效")
        SettingGroup {
            SettingRow(
                icon = Icons.Rounded.Speed,
                title = "播放速度",
                subtitle = "当前 $speedText，调整后对所有歌曲生效",
                onClick = onOpenSpeed,
                trailingText = speedText,
            )
            SettingDivider()
            SettingRow(
                icon = Icons.Rounded.Timer,
                title = "定时关闭",
                subtitle = sleepSubtitle,
                onClick = onOpenSleepTimer,
                trailingText = if (timer != null) "已开启" else null,
            )
            SettingDivider()
            SettingRow(
                icon = Icons.Rounded.Equalizer,
                title = "音效均衡器",
                subtitle = equalizerSubtitle,
                onClick = onOpenEqualizer,
                trailingText = if (equalizerState.supported && equalizerState.enabled) "已开启" else null,
            )
            SettingDivider()
            SettingRow(
                icon = Icons.Rounded.Headphones,
                title = "后台播放",
                subtitle = "支持通知栏、锁屏与耳机按键控制，切换应用后音乐继续播放",
            )
        }
    }
}

@Composable
private fun LyricsSection(
    lyricsTextSize: LyricsTextSize,
    onOpenLyricsSize: () -> Unit,
) {
    Column {
        SectionLabel("歌词")
        SettingGroup {
            SettingRow(
                icon = Icons.Rounded.TextFields,
                title = "歌词字号",
                subtitle = "当前：${lyricsTextSize.label}，调整后歌词页立即生效",
                onClick = onOpenLyricsSize,
                trailingText = lyricsTextSize.label,
            )
            SettingDivider()
            SettingRow(
                icon = Icons.Rounded.Lyrics,
                title = "歌词来源",
                subtitle = "优先使用手动关联的 .lrc，其次是音频内嵌歌词，最后自动匹配同目录同名 .lrc",
            )
        }
    }
}

@Composable
private fun AppearanceSection(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    dynamicColorSupported: Boolean,
    onOpenTheme: () -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
) {
    Column {
        SectionLabel("外观")
        SettingGroup {
            SettingRow(
                icon = Icons.Rounded.DarkMode,
                title = "主题模式",
                subtitle = "当前：${themeMode.label} · ${themeMode.summary}",
                onClick = onOpenTheme,
                trailingText = themeMode.label,
            )
            SettingDivider()
            SettingRow(
                icon = Icons.Rounded.Palette,
                title = "动态取色",
                subtitle = if (dynamicColorSupported) {
                    "使用壁纸提取的 Material You 配色，关闭则使用应用默认配色"
                } else {
                    "需要 Android 12 及以上系统"
                },
                onClick = if (dynamicColorSupported) {
                    { onSetDynamicColor(!dynamicColor) }
                } else null,
                showChevron = false,
                enabled = dynamicColorSupported,
                trailing = {
                    Switch(
                        checked = dynamicColor && dynamicColorSupported,
                        onCheckedChange = { if (dynamicColorSupported) onSetDynamicColor(it) },
                        enabled = dynamicColorSupported,
                    )
                },
            )
        }
    }
}

@Composable
private fun FeedbackSection(onOpenFeedback: () -> Unit) {
    Column {
        SectionLabel("反馈与帮助")
        SettingGroup {
            SettingRow(
                icon = Icons.Rounded.Feedback,
                title = "意见反馈",
                subtitle = "问题反馈、功能建议与使用体验，也可以查看常见问题自查",
                onClick = onOpenFeedback,
            )
        }
    }
}

@Composable
private fun AboutSection(
    versionName: String,
    buildTypeLabel: String,
    updateState: UpdateUiState,
    updateChannel: UpdateChannel,
    notificationsEnabled: Boolean,
    onOpenChannel: () -> Unit,
    onCheckUpdate: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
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
    val updateBusy = updateState.status is UpdateStatus.Checking ||
        updateState.status is UpdateStatus.Downloading
    val hasUpdate = updateState.status is UpdateStatus.Available ||
        updateState.status is UpdateStatus.Downloaded ||
        updateState.status is UpdateStatus.NeedsPermission

    Column {
        SectionLabel("关于")
        SettingGroup {
            SettingRow(
                icon = Icons.Rounded.SystemUpdate,
                title = "检查更新",
                subtitle = updateSubtitle,
                onClick = { if (!updateBusy) onCheckUpdate() },
                showChevron = !updateBusy,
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
            SettingDivider()
            SettingRow(
                icon = Icons.Rounded.SwapHoriz,
                title = "更新渠道",
                subtitle = "当前：${updateChannel.label} · ${updateChannel.summary}",
                onClick = onOpenChannel,
            )
            SettingDivider()
            SettingRow(
                icon = if (notificationsEnabled) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff,
                title = "通知权限",
                subtitle = if (notificationsEnabled) {
                    "已开启，可正常显示播放控制与更新下载进度通知"
                } else {
                    "未开启，播放控制与更新下载通知可能不显示，点击前往系统设置"
                },
                onClick = onOpenNotificationSettings,
                trailingText = if (notificationsEnabled) "已开启" else "去开启",
            )
            SettingDivider()
            SettingRow(
                icon = Icons.Rounded.Info,
                title = "Tablet Music Player",
                subtitle = "版本 v$versionName（$buildTypeLabel）· 为平板打造的本地音乐播放器\nJetpack Compose · Material 3 · Media3",
            )
        }
    }
}

@Composable
private fun FooterNote() {
    Text(
        text = "本地播放 · 仅检查更新时访问网络 · 所有数据仅保存在本机",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
}

private data class ChoiceOption<T>(
    val value: T,
    val label: String,
    val summary: String,
)

@Composable
private fun <T> SingleChoiceDialog(
    title: String,
    options: List<ChoiceOption<T>>,
    selected: T,
    note: String? = null,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(option.value) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = option.value == selected,
                            onClick = { onSelect(option.value) },
                        )
                        Spacer(Modifier.width(4.dp))
                        Column(Modifier.weight(1f)) {
                            Text(text = option.label, style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = option.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (note != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
private fun SettingDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    trailingText: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = onClick != null,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val containerColor = if (destructive) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val iconTint = if (destructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(containerColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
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
        if (trailingText != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
        if (showChevron && onClick != null) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatSpeed(speed: Float): String {
    val rounded = (speed * 100f).roundToInt() / 100f
    return if (abs(rounded - rounded.toInt()) < 0.001f) {
        "${rounded.toInt()}.0x"
    } else {
        "${rounded}x"
    }
}
