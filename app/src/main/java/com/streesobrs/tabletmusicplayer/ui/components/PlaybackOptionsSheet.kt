package com.streesobrs.tabletmusicplayer.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.streesobrs.tabletmusicplayer.playback.PlayerState
import com.streesobrs.tabletmusicplayer.util.MusicUtils

private val SLEEP_MINUTES = listOf(15L, 30L, 45L, 60L)
private val SPEEDS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SleepTimerSheet(
    state: PlayerState,
    onDismiss: () -> Unit,
    onSelectMinutes: (Long) -> Unit,
    onUntilEndOfSong: () -> Unit,
    onCancel: () -> Unit,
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
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("定时关闭", style = MaterialTheme.typography.titleLarge)
            }
            val timer = state.sleepTimer
            if (timer != null) {
                Spacer(Modifier.height(6.dp))
                val remaining = if (timer.untilEndOfSong) {
                    "当前歌曲播完后停止"
                } else {
                    "剩余 ${MusicUtils.formatDuration(state.sleepRemainingMs)}"
                }
                Text(
                    text = remaining,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SLEEP_MINUTES.forEach { minutes ->
                    val selected = timer != null && !timer.untilEndOfSong && timer.durationMs == minutes * 60_000L
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onSelectMinutes(minutes)
                            onDismiss()
                        },
                        label = { Text("$minutes 分钟") },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }
                        } else null,
                    )
                }
                FilterChip(
                    selected = timer?.untilEndOfSong == true,
                    onClick = {
                        onUntilEndOfSong()
                        onDismiss()
                    },
                    label = { Text("播完当前歌曲") },
                    leadingIcon = if (timer?.untilEndOfSong == true) {
                        { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }
                    } else null,
                )
            }
            Spacer(Modifier.height(12.dp))
            TextButton(
                onClick = {
                    onCancel()
                    onDismiss()
                },
                enabled = timer != null,
            ) { Text("取消定时") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlaybackSpeedSheet(
    state: PlayerState,
    onDismiss: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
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
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Text("播放速度", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SPEEDS.forEach { speed ->
                    val selected = kotlin.math.abs(state.playbackSpeed - speed) < 0.01f
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onSelectSpeed(speed)
                            onDismiss()
                        },
                        label = { Text(if (speed == 1.0f) "1.0x（正常）" else "${speed}x") },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }
                        } else null,
                    )
                }
            }
        }
    }
}
