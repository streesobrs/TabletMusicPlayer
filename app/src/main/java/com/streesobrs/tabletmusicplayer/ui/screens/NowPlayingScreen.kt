package com.streesobrs.tabletmusicplayer.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.streesobrs.tabletmusicplayer.data.LyricsAlignment
import com.streesobrs.tabletmusicplayer.data.model.Music
import com.streesobrs.tabletmusicplayer.playback.EqualizerState
import com.streesobrs.tabletmusicplayer.playback.PlayerState
import com.streesobrs.tabletmusicplayer.ui.components.AlbumArt
import com.streesobrs.tabletmusicplayer.ui.components.EqualizerSheet
import com.streesobrs.tabletmusicplayer.ui.components.LyricsView
import com.streesobrs.tabletmusicplayer.ui.components.PlaybackSpeedSheet
import com.streesobrs.tabletmusicplayer.ui.components.SleepTimerSheet
import com.streesobrs.tabletmusicplayer.ui.components.rememberAlbumArt
import com.streesobrs.tabletmusicplayer.ui.theme.LocalDarkTheme
import com.streesobrs.tabletmusicplayer.ui.theme.gradientFor
import com.streesobrs.tabletmusicplayer.util.Lyrics
import com.streesobrs.tabletmusicplayer.util.MusicUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    state: PlayerState,
    favorites: Set<Long>,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Music) -> Unit,
    onAddToPlaylist: (Music) -> Unit,
    onShare: (Music) -> Unit,
    onJumpTo: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onClearQueue: () -> Unit = {},
    onMoveQueueItem: (Int, Int) -> Unit = { _, _ -> },
    onCycleAbRepeat: () -> Unit = {},
    onSetSleepTimerMinutes: (Long) -> Unit,
    onSetSleepTimerUntilEndOfSong: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    lyrics: Lyrics? = null,
    lyricsLoading: Boolean = false,
    hasCustomLrc: Boolean = false,
    onPickLrc: () -> Unit = {},
    onClearCustomLrc: () -> Unit = {},
    equalizerState: EqualizerState = EqualizerState(),
    onEqualizerPreset: (Int) -> Unit = {},
    onEqualizerBand: (Int, Int) -> Unit = { _, _ -> },
    onEqualizerEnabled: (Boolean) -> Unit = {},
    lyricsTextScale: Float = 1f,
    lyricsOffsetMs: Int = 0,
    onLyricsOffsetChange: ((Int) -> Unit)? = null,
    lyricsAlignment: LyricsAlignment = LyricsAlignment.CENTER,
    lyricsSpacingFactor: Float = 1f,
    embedded: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val song = state.current ?: return
    val dark = LocalDarkTheme.current
    val art = rememberAlbumArt(song.albumId, song.uri, 512)
    val dominant = remember(art, song.albumId) {
        art?.let { averageColor(it) } ?: gradientFor(song.albumId).first()
    }
    val bottomColor = MaterialTheme.colorScheme.background
    val topColor = if (dark) {
        lerp(dominant, Color(0xFF121016), 0.68f)
    } else {
        lerp(dominant, Color.White, 0.78f)
    }
    val midColor = lerp(topColor, bottomColor, 0.55f)

    var dragValue by remember { mutableStateOf<Float?>(null) }
    var showQueue by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    LaunchedEffect(song.id) { dragValue = null }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(topColor, midColor, bottomColor))),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (embedded) Modifier
                    else Modifier.statusBarsPadding().navigationBarsPadding()
                ),
        ) {
            // 顶栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (embedded) 12.dp else 24.dp,
                        vertical = if (embedded) 8.dp else 12.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (embedded) {
                    Spacer(Modifier.size(48.dp))
                } else {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "收起",
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "正在播放",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (state.queue.isNotEmpty() && state.queueIndex >= 0) {
                        Text(
                            text = "第 ${state.queueIndex + 1} / ${state.queue.size} 首",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row {
                    IconButton(onClick = { showLyrics = !showLyrics }) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = "歌词",
                            tint = if (showLyrics) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    IconButton(onClick = { showQueue = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = "播放队列",
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val wide = maxWidth >= 720.dp
                if (showLyrics) {
                    LyricsView(
                        lyrics = lyrics,
                        isLoading = lyricsLoading,
                        positionMs = state.positionMs,
                        hasCustomLrc = hasCustomLrc,
                        onSeek = onSeek,
                        onPickLrc = onPickLrc,
                        onClearCustomLrc = onClearCustomLrc,
                        onBack = { showLyrics = false },
                        textScale = lyricsTextScale,
                        offsetMs = lyricsOffsetMs,
                        alignment = lyricsAlignment,
                        spacingFactor = lyricsSpacingFactor,
                        onOffsetChange = onLyricsOffsetChange,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (wide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 56.dp, vertical = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(64.dp),
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center,
                        ) {
                            val side = minOf(maxWidth, maxHeight * 0.74f, 460.dp)
                            AlbumArt(
                                albumId = song.albumId,
                                songUri = song.uri,
                                modifier = Modifier
                                    .size(side)
                                    .shadow(24.dp, RoundedCornerShape(32.dp))
                                    .clickable { showLyrics = true },
                                cornerRadius = 32.dp,
                                iconFraction = 0.34f,
                            )
                        }
                        NowPlayingDetails(
                            modifier = Modifier.weight(1f),
                            wide = true,
                            lyrics = lyrics,
                            lyricsOffsetMs = lyricsOffsetMs,
                            onOpenLyrics = { showLyrics = true },
                            song = song,
                            state = state,
                            isFavorite = song.id in favorites,
                            dragValue = dragValue,
                            onDragChange = { dragValue = it },
                            onToggle = onToggle,
                            onNext = onNext,
                            onPrevious = onPrevious,
                            onSeek = onSeek,
                            onToggleShuffle = onToggleShuffle,
                            onCycleRepeat = onCycleRepeat,
                            onCycleAbRepeat = onCycleAbRepeat,
                            onToggleFavorite = { onToggleFavorite(song) },
                            onAddToPlaylist = { onAddToPlaylist(song) },
                            onShare = { onShare(song) },
                            onOpenSleepTimer = { showSleepTimer = true },
                            onOpenSpeed = { showSpeed = true },
                            onOpenEqualizer = { showEqualizer = true },
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(Modifier.height(8.dp))
                        AlbumArt(
                            albumId = song.albumId,
                            songUri = song.uri,
                            modifier = Modifier
                                .fillMaxWidth(0.82f)
                                .aspectRatio(1f)
                                .shadow(22.dp, RoundedCornerShape(28.dp))
                                .clickable { showLyrics = true },
                            cornerRadius = 28.dp,
                            iconFraction = 0.34f,
                        )
                        Spacer(Modifier.height(24.dp))
                        NowPlayingDetails(
                            modifier = Modifier.fillMaxWidth(),
                            lyricsOffsetMs = lyricsOffsetMs,
                            song = song,
                            state = state,
                            isFavorite = song.id in favorites,
                            dragValue = dragValue,
                            onDragChange = { dragValue = it },
                            onToggle = onToggle,
                            onNext = onNext,
                            onPrevious = onPrevious,
                            onSeek = onSeek,
                            onToggleShuffle = onToggleShuffle,
                            onCycleRepeat = onCycleRepeat,
                            onCycleAbRepeat = onCycleAbRepeat,
                            onToggleFavorite = { onToggleFavorite(song) },
                            onAddToPlaylist = { onAddToPlaylist(song) },
                            onShare = { onShare(song) },
                            onOpenSleepTimer = { showSleepTimer = true },
                            onOpenSpeed = { showSpeed = true },
                            onOpenEqualizer = { showEqualizer = true },
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }

        if (showQueue) {
            QueueSheet(
                state = state,
                onDismiss = { showQueue = false },
                onJumpTo = { index ->
                    onJumpTo(index)
                    showQueue = false
                },
                onRemove = onRemoveFromQueue,
                onClear = onClearQueue,
                onMove = onMoveQueueItem,
            )
        }
        if (showSleepTimer) {
            SleepTimerSheet(
                state = state,
                onDismiss = { showSleepTimer = false },
                onSelectMinutes = onSetSleepTimerMinutes,
                onUntilEndOfSong = onSetSleepTimerUntilEndOfSong,
                onCancel = onCancelSleepTimer,
            )
        }
        if (showSpeed) {
            PlaybackSpeedSheet(
                state = state,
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NowPlayingDetails(
    song: Music,
    state: PlayerState,
    isFavorite: Boolean,
    dragValue: Float?,
    onDragChange: (Float?) -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onCycleAbRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenEqualizer: () -> Unit,
    wide: Boolean = false,
    lyrics: Lyrics? = null,
    lyricsOffsetMs: Int = 0,
    onOpenLyrics: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val progress = dragValue ?: state.progress
    val shownPosition = if (dragValue != null) (dragValue * state.durationMs).toLong() else state.positionMs

    Column(modifier = modifier) {
        if (wide) Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = if (wide) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(if (wide) 8.dp else 4.dp))
                Text(
                    text = "${song.artist} · ${song.album}",
                    style = if (wide) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "取消收藏" else "收藏",
                    tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(if (wide) 32.dp else 24.dp),
                )
            }
        }

        if (wide) {
            Spacer(Modifier.height(24.dp))
            LyricsPreview(
                lyrics = lyrics,
                positionMs = state.positionMs,
                offsetMs = lyricsOffsetMs,
                onOpenLyrics = onOpenLyrics,
            )
            Spacer(Modifier.height(24.dp))
        } else {
            Spacer(Modifier.height(10.dp))
        }

        Slider(
            value = progress.coerceIn(0f, 1f),
            onValueChange = { onDragChange(it) },
            onValueChangeFinished = {
                val target = ((dragValue ?: state.progress) * state.durationMs).toLong()
                onSeek(target)
                onDragChange(null)
            },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
            ),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = MusicUtils.formatDuration(shownPosition),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = MusicUtils.formatDuration(state.durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggleShuffle) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "随机播放",
                    tint = if (state.shuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp),
                )
            }
            IconButton(onClick = onPrevious, modifier = Modifier.size(56.dp)) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "上一曲",
                    modifier = Modifier.size(40.dp),
                )
            }
            FilledIconButton(
                onClick = onToggle,
                modifier = Modifier.size(76.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.isPlaying) "暂停" else "播放",
                    modifier = Modifier.size(44.dp),
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "下一曲",
                    modifier = Modifier.size(40.dp),
                )
            }
            IconButton(onClick = onCycleRepeat) {
                val (icon, enabled) = when (state.repeatMode) {
                    Player.REPEAT_MODE_ONE -> Icons.Rounded.RepeatOne to true
                    Player.REPEAT_MODE_ALL -> Icons.Rounded.Repeat to true
                    else -> Icons.Rounded.Repeat to false
                }
                Icon(
                    imageVector = icon,
                    contentDescription = "循环模式",
                    tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        val timer = state.sleepTimer
        val speedCustom = kotlin.math.abs(state.playbackSpeed - 1f) > 0.01f
        val abActive = state.abStartMs != null
        if (timer != null || speedCustom || abActive) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (timer != null) {
                    val text = if (timer.untilEndOfSong) {
                        "定时 · 播完本曲"
                    } else {
                        "定时 · ${MusicUtils.formatDuration(state.sleepRemainingMs)}"
                    }
                    Icon(Icons.Rounded.Timer, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(4.dp))
                    Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                if (timer != null && (speedCustom || abActive)) {
                    Text("  ·  ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (speedCustom) {
                    Icon(Icons.Rounded.Speed, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${state.playbackSpeed}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (speedCustom && abActive) {
                    Text("  ·  ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (abActive) {
                    val start = state.abStartMs
                    val end = state.abEndMs
                    val text = if (start != null && end != null) {
                        "A-B · ${MusicUtils.formatDuration(start)} - ${MusicUtils.formatDuration(end)}"
                    } else {
                        "A-B · 已设 A 点，等待 B 点"
                    }
                    Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        val actionColors = ButtonDefaults.textButtonColors(
            contentColor = if (wide) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.primary,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (wide) Arrangement.spacedBy(4.dp) else Arrangement.Center,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TextButton(onClick = onOpenSleepTimer, colors = actionColors) {
                Icon(Icons.Rounded.Timer, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("定时关闭")
            }
            TextButton(onClick = onOpenSpeed, colors = actionColors) {
                Icon(Icons.Rounded.Speed, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("倍速")
            }
            TextButton(onClick = onCycleAbRepeat, colors = actionColors) {
                Icon(Icons.Rounded.Repeat, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    when {
                        state.abEndMs != null -> "取消 A-B"
                        state.abStartMs != null -> "设置 B 点"
                        else -> "A-B 重复"
                    }
                )
            }
            TextButton(onClick = onOpenEqualizer, colors = actionColors) {
                Icon(Icons.Rounded.Equalizer, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("音效")
            }
            TextButton(onClick = onAddToPlaylist, colors = actionColors) {
                Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("添加到歌单")
            }
            TextButton(onClick = onShare, colors = actionColors) {
                Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("分享")
            }
        }
    }
}

/** 宽屏播放页的同步歌词预览：展示当前行与下一行，点击展开完整歌词 */
@Composable
private fun LyricsPreview(
    lyrics: Lyrics?,
    positionMs: Long,
    offsetMs: Int,
    onOpenLyrics: () -> Unit,
) {
    val effectivePosition = (positionMs + offsetMs).coerceAtLeast(0L)
    val activeIndex = lyrics?.activeIndex(effectivePosition) ?: -1
    val activeLine = lyrics?.lines?.getOrNull(activeIndex)
    val current = activeLine?.text.orEmpty()
    val translation = activeLine?.translation.orEmpty()
    val next = lyrics?.lines?.getOrNull(activeIndex + 1)?.text.orEmpty()
    val hasLyrics = current.isNotBlank() || next.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.48f))
            .clickable(onClick = onOpenLyrics)
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        if (hasLyrics) {
            Text(
                text = current.ifBlank { "♪" },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (translation.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = translation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (next.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = next,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "暂无歌词，点击选择或关联 .lrc 文件",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueSheet(
    state: PlayerState,
    onDismiss: () -> Unit,
    onJumpTo: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit,
    onMove: (Int, Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "播放队列",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                if (state.queue.isNotEmpty()) {
                    TextButton(onClick = onClear) { Text("清空") }
                }
                Text(
                    text = "${state.queue.size} 首",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(6.dp))
            if (state.queue.isEmpty()) {
                Text(
                    text = "播放队列是空的",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                ) {
                    itemsIndexed(state.queue, key = { index, s -> "${s.id}-$index" }) { index, item ->
                        val isCurrent = index == state.queueIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else Color.Transparent
                                )
                                .clickable { onJumpTo(index) }
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArt(
                                albumId = item.albumId,
                                songUri = item.uri,
                                modifier = Modifier.size(44.dp),
                                cornerRadius = 10.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isCurrent) {
                                Icon(
                                    imageVector = Icons.Rounded.Equalizer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = { onMove(index, index - 1) },
                                enabled = index > 0,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "上移",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = { onMove(index, index + 1) },
                                enabled = index < state.queue.lastIndex,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "下移",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = { onRemove(index) },
                                enabled = state.queue.size > 1,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "移出队列",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 提取封面主色调并提升饱和度，用于正在播放页的渐变背景 */
private fun averageColor(image: ImageBitmap): Color = runCatching {
    val source = image.asAndroidBitmap()
    val small = Bitmap.createScaledBitmap(source, 24, 24, false)
    var r = 0.0
    var g = 0.0
    var b = 0.0
    var count = 0
    for (y in 0 until small.height) {
        for (x in 0 until small.width) {
            val pixel = small.getPixel(x, y)
            if (android.graphics.Color.alpha(pixel) > 128) {
                r += android.graphics.Color.red(pixel)
                g += android.graphics.Color.green(pixel)
                b += android.graphics.Color.blue(pixel)
                count++
            }
        }
    }
    if (count == 0) return@runCatching Color(0xFF6D5BFF)
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(
        android.graphics.Color.rgb((r / count).toInt(), (g / count).toInt(), (b / count).toInt()),
        hsv,
    )
    Color.hsv(
        hue = hsv[0],
        saturation = hsv[1].coerceAtLeast(0.38f),
        value = hsv[2].coerceIn(0.5f, 0.86f),
    )
}.getOrDefault(Color(0xFF6D5BFF))
