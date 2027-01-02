package com.streesobrs.tabletmusicplayer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.streesobrs.tabletmusicplayer.data.PlayStatsSnapshot
import com.streesobrs.tabletmusicplayer.data.PeriodSongStats
import com.streesobrs.tabletmusicplayer.data.availableYears
import com.streesobrs.tabletmusicplayer.data.dayStats
import com.streesobrs.tabletmusicplayer.data.formatListeningDuration
import com.streesobrs.tabletmusicplayer.data.model.Music
import com.streesobrs.tabletmusicplayer.data.summarize
import com.streesobrs.tabletmusicplayer.ui.components.AlbumArt
import com.streesobrs.tabletmusicplayer.ui.components.EmptyState
import com.streesobrs.tabletmusicplayer.ui.components.ScreenHeader
import com.streesobrs.tabletmusicplayer.ui.components.SectionTitle
import com.streesobrs.tabletmusicplayer.ui.theme.gradientFor
import java.time.LocalDate

@Composable
fun ListeningStatsScreen(
    songs: List<Music>,
    stats: PlayStatsSnapshot,
    onBack: () -> Unit,
    onPlayAll: (List<Music>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now() }
    val currentYear = today.year
    val years = remember(stats) { stats.availableYears() }
    val chipYears = remember(years, currentYear) {
        (listOf(currentYear) + years).distinct().sortedDescending()
    }
    var selectedYear by remember { mutableStateOf<Int?>(currentYear) }

    val summary = remember(stats, selectedYear) { stats.summarize(selectedYear) }
    val todayStats = remember(stats, today) { stats.dayStats(today.toString()) }
    val songById = remember(songs) { songs.associateBy { it.id } }
    val topSongs = remember(summary, songById) {
        summary.topSongs.mapNotNull { entry ->
            songById[entry.songId]?.let { song -> song to entry }
        }
    }
    val periodLabel = selectedYear?.let { "$it 年" } ?: "全部时间"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 28.dp, end = 28.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                title = "听歌数据",
                subtitle = "播放次数与收听时长会保存在本机，用于统计与年度总结",
                onBack = onBack,
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                chipYears.forEach { year ->
                    FilterChip(
                        selected = selectedYear == year,
                        onClick = { selectedYear = year },
                        label = { Text("$year 年") },
                    )
                }
                FilterChip(
                    selected = selectedYear == null,
                    onClick = { selectedYear = null },
                    label = { Text("全部") },
                )
            }
        }

        item {
            val colors = gradientFor(selectedYear?.toLong() ?: 7L)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(colors))
                    .padding(22.dp),
            ) {
                Column {
                    Text(
                        text = "$periodLabel 听歌总结",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.86f),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = formatListeningDuration(summary.listenedMs),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "累计收听时长",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(Modifier.fillMaxWidth()) {
                        MetricCell("播放次数", "${summary.playCount} 次", Modifier.weight(1f))
                        MetricCell("完整收听", "${summary.completedCount} 首", Modifier.weight(1f))
                        MetricCell("收听天数", "${summary.activeDays} 天", Modifier.weight(1f))
                        MetricCell("听过歌曲", "${summary.songCount} 首", Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "今天 · ${today}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (todayStats.playCount == 0 && todayStats.listenedMs == 0L) {
                                "今天还没有听歌"
                            } else {
                                "收听 ${formatListeningDuration(todayStats.listenedMs)}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${todayStats.playCount} 次播放",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${todayStats.completedCount} 首完整收听",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            SectionTitle(
                title = "最常收听",
                trailing = if (topSongs.isNotEmpty()) {
                    { Text("${periodLabel}排行", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else null,
            )
        }

        if (topSongs.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.BarChart,
                    title = "还没有听歌数据",
                    subtitle = "播放几首歌之后，这里会自动记录播放次数、收听时长和最常听的歌曲",
                )
            }
        } else {
            val playable = topSongs.take(20)
            itemsIndexed(playable, key = { _, item -> item.first.id }) { index, (song, entry) ->
                TopSongRow(
                    rank = index + 1,
                    song = song,
                    entry = entry,
                    onClick = { onPlayAll(playable.map { it.first }, index) },
                )
            }
        }
    }
}

@Composable
private fun MetricCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f),
            maxLines = 1,
        )
    }
}

@Composable
private fun TopSongRow(
    rank: Int,
    song: Music,
    entry: PeriodSongStats,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = rank.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (rank <= 3) FontWeight.Bold else FontWeight.Normal,
            color = if (rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(30.dp),
        )
        AlbumArt(
            albumId = song.albumId,
            songUri = song.uri,
            modifier = Modifier.size(48.dp),
            cornerRadius = 12.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${entry.playCount} 次",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = formatListeningDuration(entry.listenedMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
