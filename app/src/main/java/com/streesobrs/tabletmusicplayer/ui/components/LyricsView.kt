package com.streesobrs.tabletmusicplayer.ui.components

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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.streesobrs.tabletmusicplayer.util.LyricLine
import com.streesobrs.tabletmusicplayer.util.Lyrics

@Composable
fun LyricsView(
    lyrics: Lyrics?,
    isLoading: Boolean,
    positionMs: Long,
    hasCustomLrc: Boolean,
    onSeek: (Long) -> Unit,
    onPickLrc: () -> Unit,
    onClearCustomLrc: () -> Unit,
    onBack: () -> Unit,
    textScale: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val activeIndex = lyrics?.activeIndex(positionMs) ?: -1
    val listState = rememberLazyListState()

    LaunchedEffect(activeIndex, lyrics) {
        if (activeIndex >= 0) {
            val target = (activeIndex - 2).coerceAtLeast(0)
            listState.animateScrollToItem(target)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = onBack) {
                Icon(Icons.Rounded.Close, null, Modifier.padding(end = 4.dp))
                Text("返回封面")
            }
            Row {
                if (hasCustomLrc) {
                    TextButton(onClick = onClearCustomLrc) { Text("清除关联") }
                }
                TextButton(onClick = onPickLrc) {
                    Icon(Icons.Rounded.Lyrics, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("选择 .lrc")
                }
            }
        }

        when {
            isLoading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            lyrics == null || lyrics.isEmpty -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                        Text(
                            text = "暂无歌词",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "支持音频内嵌歌词、同目录同名 .lrc，也可手动选择本地 .lrc 文件关联到这首歌",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        TextButton(onClick = onPickLrc) { Text("选择本地 .lrc 文件") }
                    }
                }
            }

            else -> {
                LyricLines(
                    lines = lyrics.lines,
                    activeIndex = activeIndex,
                    listState = listState,
                    onSeek = onSeek,
                    textScale = textScale,
                )
            }
        }
    }
}

@Composable
private fun LyricLines(
    lines: List<LyricLine>,
    activeIndex: Int,
    listState: LazyListState,
    onSeek: (Long) -> Unit,
    textScale: Float,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        itemsIndexed(lines, key = { index, line -> "$index-${line.timeMs}" }) { index, line ->
            val active = index == activeIndex
            val baseStyle =
                if (active) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium
            val lineStyle = baseStyle.copy(
                fontSize = baseStyle.fontSize * textScale,
                lineHeight = baseStyle.lineHeight * textScale,
            )
            Text(
                text = line.text.ifBlank { "♪" },
                style = lineStyle,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color = if (active) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSeek(line.timeMs) }
                    .padding(vertical = 4.dp),
            )
        }
    }
}
