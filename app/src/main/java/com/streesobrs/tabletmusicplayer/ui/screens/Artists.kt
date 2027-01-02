package com.streesobrs.tabletmusicplayer.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.streesobrs.tabletmusicplayer.data.ArtistGroup
import com.streesobrs.tabletmusicplayer.data.model.Music
import com.streesobrs.tabletmusicplayer.playback.PlayerState
import com.streesobrs.tabletmusicplayer.ui.components.ArtistAvatar
import com.streesobrs.tabletmusicplayer.ui.components.EmptyState
import com.streesobrs.tabletmusicplayer.ui.components.ScreenHeader
import com.streesobrs.tabletmusicplayer.ui.components.SongRow
import com.streesobrs.tabletmusicplayer.util.MusicUtils

@Composable
fun ArtistsScreen(
    artists: List<ArtistGroup>,
    onOpenArtist: (ArtistGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(artists, query) {
        val q = query.trim()
        if (q.isEmpty()) {
            artists
        } else {
            artists.filter { artist ->
                artist.name.contains(q, ignoreCase = true) ||
                    artist.songs.any { it.album.contains(q, ignoreCase = true) }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 28.dp, end = 28.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            Column {
                Text(text = "歌手", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (query.isBlank()) {
                        "共 ${artists.size} 位歌手"
                    } else {
                        "找到 ${filtered.size} / ${artists.size} 位歌手"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("搜索歌手或专辑") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "清空搜索")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                )
                Spacer(Modifier.height(10.dp))
            }
        }
        when {
            artists.isEmpty() -> {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Person,
                        title = "还没有歌手信息",
                        subtitle = "扫描到本地歌曲后，会自动按歌手归类显示在这里",
                    )
                }
            }

            filtered.isEmpty() -> {
                item {
                    EmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = "没有匹配的歌手",
                        subtitle = "换个关键词试试，也可以搜索专辑名",
                    )
                }
            }

            else -> {
                items(filtered, key = { it.name }) { artist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onOpenArtist(artist) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArtistAvatar(name = artist.name, cover = artist.coverSong, size = 54.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = artist.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${artist.songs.size} 首歌曲 · ${artist.albumCount} 张专辑",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ArtistDetailScreen(
    artist: ArtistGroup,
    favorites: Set<Long>,
    playerState: PlayerState,
    onBack: () -> Unit,
    onPlayAll: (List<Music>, Int, Boolean) -> Unit,
    onPlayNext: (Music) -> Unit,
    onAddToPlaylist: (Music) -> Unit,
    onToggleFavorite: (Music) -> Unit,
    onShare: (Music) -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalDuration = artist.songs.sumOf { it.duration }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 28.dp, end = 28.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            ScreenHeader(title = "歌手", onBack = onBack)
            Spacer(Modifier.height(8.dp))
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ArtistAvatar(name = artist.name, cover = artist.coverSong, size = 88.dp)
                        Spacer(Modifier.width(18.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = artist.name,
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 2,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${artist.songs.size} 首歌曲 · ${artist.albumCount} 张专辑",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (totalDuration > 0) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "总时长 ${MusicUtils.formatDuration(totalDuration)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onPlayAll(artist.songs, 0, false) },
                            enabled = artist.songs.isNotEmpty(),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("播放全部")
                        }
                        FilledTonalButton(
                            onClick = { onPlayAll(artist.songs, 0, true) },
                            enabled = artist.songs.isNotEmpty(),
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("随机播放")
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        if (artist.songs.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Person,
                    title = "这位歌手还没有歌曲",
                    subtitle = "扫描到该歌手的本地歌曲后会显示在这里",
                )
            }
        } else {
            itemsIndexed(artist.songs, key = { _, song -> song.id }) { index, song ->
                SongRow(
                    song = song,
                    index = index + 1,
                    isCurrent = playerState.current?.id == song.id,
                    isPlaying = playerState.isPlaying && playerState.current?.id == song.id,
                    isFavorite = song.id in favorites,
                    onClick = { onPlayAll(artist.songs, index, false) },
                    onPlay = { onPlayAll(artist.songs, index, false) },
                    onPlayNext = { onPlayNext(song) },
                    onAddToPlaylist = { onAddToPlaylist(song) },
                    onToggleFavorite = { onToggleFavorite(song) },
                    onShare = { onShare(song) },
                )
            }
        }
    }
}
