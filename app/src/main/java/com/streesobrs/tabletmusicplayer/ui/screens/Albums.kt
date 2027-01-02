package com.streesobrs.tabletmusicplayer.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.streesobrs.tabletmusicplayer.data.AlbumGroup
import com.streesobrs.tabletmusicplayer.data.model.Music
import com.streesobrs.tabletmusicplayer.playback.PlayerState
import com.streesobrs.tabletmusicplayer.ui.components.AlbumArt
import com.streesobrs.tabletmusicplayer.ui.components.EmptyState
import com.streesobrs.tabletmusicplayer.ui.components.ScreenHeader
import com.streesobrs.tabletmusicplayer.ui.components.SongRow
import com.streesobrs.tabletmusicplayer.util.MusicUtils

@Composable
fun AlbumsScreen(
    albums: List<AlbumGroup>,
    onOpenAlbum: (AlbumGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(albums, query) {
        val q = query.trim()
        if (q.isEmpty()) {
            albums
        } else {
            albums.filter { album ->
                album.name.contains(q, ignoreCase = true) ||
                    album.artist.contains(q, ignoreCase = true)
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compact = maxWidth < 600.dp
        val hPadding = if (compact) 16.dp else 28.dp
        val hSpacing = if (compact) 12.dp else 18.dp
        // 手机竖屏固定三列，平板按可用宽度自适应列数
        val columns = if (compact) {
            3
        } else {
            ((maxWidth - hPadding * 2) / 150.dp).toInt().coerceAtLeast(3)
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = hPadding, end = hPadding, top = 20.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(hSpacing),
            verticalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 20.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text(text = "专辑", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (query.isBlank()) {
                            "共 ${albums.size} 张专辑"
                        } else {
                            "找到 ${filtered.size} / ${albums.size} 张专辑"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("搜索专辑或歌手") },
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
                    Spacer(Modifier.height(6.dp))
                }
            }
            when {
                albums.isEmpty() -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            icon = Icons.Rounded.Album,
                            title = "还没有专辑",
                            subtitle = "扫描到本地歌曲后，会自动按专辑归类显示在这里",
                        )
                    }
                }

                filtered.isEmpty() -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            icon = Icons.Rounded.SearchOff,
                            title = "没有匹配的专辑",
                            subtitle = "换个关键词试试，也可以搜索歌手的名字",
                        )
                    }
                }

                else -> {
                    items(filtered, key = { it.key }) { album ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(if (compact) 16.dp else 20.dp))
                                .clickable { onOpenAlbum(album) }
                                .padding(if (compact) 2.dp else 4.dp),
                        ) {
                            AlbumArt(
                                albumId = album.albumId,
                                songUri = album.coverSong.uri,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .shadow(if (compact) 4.dp else 8.dp, RoundedCornerShape(if (compact) 16.dp else 20.dp)),
                                cornerRadius = if (compact) 16.dp else 20.dp,
                            )
                            Spacer(Modifier.height(if (compact) 7.dp else 10.dp))
                            Text(
                                text = album.name,
                                style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (compact) "${album.songs.size} 首" else "${album.artist} · ${album.songs.size} 首",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlbumDetailScreen(
    album: AlbumGroup,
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
    val totalDuration = album.songs.sumOf { it.duration }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 28.dp, end = 28.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            ScreenHeader(title = "专辑", onBack = onBack)
            Spacer(Modifier.height(8.dp))
        }
        item {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 560.dp
                val artModifier = Modifier
                    .size(if (wide) 208.dp else 168.dp)
                    .shadow(14.dp, RoundedCornerShape(24.dp))
                val info: @Composable () -> Unit = {
                    Column {
                        Text(
                            text = album.name,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = album.artist,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${album.songs.size} 首歌曲 · ${MusicUtils.formatDuration(totalDuration)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { onPlayAll(album.songs, 0, false) }) {
                                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("播放全部")
                            }
                            FilledTonalButton(onClick = { onPlayAll(album.songs, 0, true) }) {
                                Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("随机播放")
                            }
                        }
                    }
                }
                if (wide) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        AlbumArt(
                            albumId = album.albumId,
                            songUri = album.coverSong.uri,
                            modifier = artModifier,
                            cornerRadius = 24.dp,
                        )
                        Box(Modifier.weight(1f)) { info() }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AlbumArt(
                            albumId = album.albumId,
                            songUri = album.coverSong.uri,
                            modifier = artModifier,
                            cornerRadius = 24.dp,
                        )
                        Spacer(Modifier.height(18.dp))
                        Column(Modifier.fillMaxWidth()) { info() }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        itemsIndexed(album.songs, key = { _, song -> song.id }) { index, song ->
            SongRow(
                song = song,
                index = index + 1,
                isCurrent = playerState.current?.id == song.id,
                isPlaying = playerState.isPlaying && playerState.current?.id == song.id,
                isFavorite = song.id in favorites,
                subtitle = song.artist,
                onClick = { onPlayAll(album.songs, index, false) },
                onPlay = { onPlayAll(album.songs, index, false) },
                onPlayNext = { onPlayNext(song) },
                onAddToPlaylist = { onAddToPlaylist(song) },
                onToggleFavorite = { onToggleFavorite(song) },
                onShare = { onShare(song) },
            )
        }
    }
}
