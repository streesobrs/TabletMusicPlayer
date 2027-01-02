package com.streesobrs.tabletmusicplayer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.streesobrs.tabletmusicplayer.data.AlbumGroup
import com.streesobrs.tabletmusicplayer.data.Playlist
import com.streesobrs.tabletmusicplayer.data.model.Music
import com.streesobrs.tabletmusicplayer.playback.PlayerState
import com.streesobrs.tabletmusicplayer.ui.components.AddPlaylistTile
import com.streesobrs.tabletmusicplayer.ui.components.AlbumArt
import com.streesobrs.tabletmusicplayer.ui.components.ArtCard
import com.streesobrs.tabletmusicplayer.ui.components.PillButton
import com.streesobrs.tabletmusicplayer.ui.components.PlaylistTile
import com.streesobrs.tabletmusicplayer.ui.components.SectionTitle
import com.streesobrs.tabletmusicplayer.ui.components.StatCard
import com.streesobrs.tabletmusicplayer.ui.theme.gradientFor
import java.util.Calendar

@Composable
fun HomeScreen(
    songs: List<Music>,
    albums: List<AlbumGroup>,
    artists: List<com.streesobrs.tabletmusicplayer.data.ArtistGroup>,
    recentSongs: List<Music>,
    favoriteSongs: List<Music>,
    playlists: List<Playlist>,
    playerState: PlayerState,
    isLoading: Boolean,
    onPlayAll: (List<Music>, Int, Boolean) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenRecent: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onOpenAlbum: (AlbumGroup) -> Unit,
    onNavigateSongs: () -> Unit,
    onNavigateAlbums: () -> Unit,
    onNavigateArtists: () -> Unit,
    onNavigatePlaylists: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenSearch: () -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val recentlyAdded = songs.sortedByDescending { it.dateAdded }
    val currentSong = playerState.current
    val heroSong = currentSong ?: recentSongs.firstOrNull() ?: songs.firstOrNull()

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 28.dp, end = 28.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // 顶部问候
        item {
            val greeting = rememberGreeting()
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(text = greeting, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "共 ${songs.size} 首歌曲 · ${albums.size} 张专辑 · ${artists.size} 位歌手",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onOpenSearch) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "全局搜索",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // 主视觉卡片
        item {
            HeroCard(
                song = heroSong,
                isPlaying = playerState.isPlaying && currentSong?.id == heroSong?.id,
                hasCurrent = currentSong != null,
                isLoading = isLoading,
                onPlay = {
                    if (currentSong != null) {
                        onOpenNowPlaying()
                    } else {
                        heroSong?.let { onPlayAll(songs, songs.indexOf(it).coerceAtLeast(0), false) }
                    }
                },
                onShuffle = { if (songs.isNotEmpty()) onPlayAll(songs, 0, true) },
                onRescan = onRescan,
            )
        }

        // 统计
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard(
                    value = songs.size.toString(),
                    label = "歌曲",
                    icon = Icons.Rounded.LibraryMusic,
                    onClick = onNavigateSongs,
                    modifier = Modifier.weight(1f),
                )
                StatCard(
                    value = albums.size.toString(),
                    label = "专辑",
                    icon = Icons.Rounded.Album,
                    onClick = onNavigateAlbums,
                    modifier = Modifier.weight(1f),
                )
                StatCard(
                    value = artists.size.toString(),
                    label = "歌手",
                    icon = Icons.Rounded.Person,
                    onClick = onNavigateArtists,
                    modifier = Modifier.weight(1f),
                )
                StatCard(
                    value = favoriteSongs.size.toString(),
                    label = "收藏",
                    icon = Icons.Rounded.Favorite,
                    onClick = onOpenFavorites,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 最近播放
        item {
            SectionTitle(
                title = "最近播放",
                trailing = if (recentSongs.isNotEmpty()) {
                    { TextButton(onClick = onOpenRecent) { Text("查看全部") } }
                } else null,
            )
        }
        item {
            if (recentSongs.isEmpty()) {
                HintCard("还没有播放记录，从“歌曲”里挑一首开始吧", onClick = onNavigateSongs, actionLabel = "去选歌")
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(recentSongs, key = { _, s -> s.id }) { index, song ->
                        ArtCard(
                            song = song,
                            onClick = { onPlayAll(recentSongs, index, false) },
                            isCurrent = currentSong?.id == song.id,
                        )
                    }
                }
            }
        }

        // 最近添加
        if (recentlyAdded.isNotEmpty()) {
            item {
                SectionTitle(
                    title = "最近添加",
                    trailing = {
                        TextButton(onClick = onNavigateSongs) { Text("查看全部") }
                    },
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(recentlyAdded.take(12), key = { _, s -> s.id }) { index, song ->
                        ArtCard(
                            song = song,
                            onClick = { onPlayAll(recentlyAdded.take(12), index, false) },
                            isCurrent = currentSong?.id == song.id,
                        )
                    }
                }
            }
        }

        // 我的歌单
        item {
            SectionTitle(
                title = "我的歌单",
                trailing = {
                    TextButton(onClick = onNavigatePlaylists) { Text("管理") }
                },
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    PlaylistTile(
                        name = "我的收藏",
                        count = favoriteSongs.size,
                        onClick = onOpenFavorites,
                        modifier = Modifier.width(150.dp),
                        icon = androidx.compose.material.icons.Icons.Rounded.Favorite,
                    )
                }
                items(playlists, key = { it.id }) { pl ->
                    PlaylistTile(
                        name = pl.name,
                        count = pl.songIds.size,
                        onClick = { onOpenPlaylist(pl) },
                        modifier = Modifier.width(150.dp),
                    )
                }
                item {
                    AddPlaylistTile(onClick = onCreatePlaylist, modifier = Modifier.width(150.dp))
                }
            }
        }

        // 专辑
        if (albums.isNotEmpty()) {
            item {
                SectionTitle(
                    title = "专辑",
                    trailing = {
                        TextButton(onClick = onNavigateAlbums) { Text("查看全部") }
                    },
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(albums.take(12), key = { it.key }) { album ->
                        Column(
                            modifier = Modifier
                                .width(150.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenAlbum(album) }
                                .padding(4.dp),
                        ) {
                            AlbumArt(
                                albumId = album.albumId,
                                songUri = album.coverSong.uri,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .shadow(6.dp, RoundedCornerShape(16.dp)),
                                cornerRadius = 16.dp,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = album.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = album.artist,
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
private fun rememberGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "上午好"
        in 12..13 -> "中午好"
        in 14..17 -> "下午好"
        in 18..22 -> "晚上好"
        else -> "夜深了"
    }
}

@Composable
private fun HeroCard(
    song: Music?,
    isPlaying: Boolean,
    hasCurrent: Boolean,
    isLoading: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onRescan: () -> Unit,
) {
    if (song == null) {
        val colors = gradientFor(7L)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(colors))
                .padding(26.dp),
        ) {
            Column {
                Text(
                    text = if (isLoading) "正在扫描音乐库…" else "音乐库还是空的",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "把音乐文件放进设备后点击下方按钮重新扫描，也能在“设置”里重新扫描",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f),
                )
                Spacer(Modifier.height(18.dp))
                PillButton(text = "重新扫描", icon = Icons.Rounded.Refresh, onClick = onRescan)
            }
        }
        return
    }

    val colors = gradientFor(song.albumId)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(colors))
            .padding(24.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (hasCurrent) "继续播放" else "推荐歌曲",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${song.artist} · ${song.album}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(16.dp))
                AlbumArt(
                    albumId = song.albumId,
                    songUri = song.uri,
                    modifier = Modifier
                        .size(104.dp)
                        .shadow(12.dp, RoundedCornerShape(20.dp)),
                    cornerRadius = 20.dp,
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(
                    text = if (!hasCurrent) "播放" else if (isPlaying) "正在播放" else "继续播放",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onPlay,
                )
                PillButton(text = "随机播放", icon = Icons.Rounded.Shuffle, onClick = onShuffle)
            }
        }
    }
}

@Composable
private fun HintCard(text: String, actionLabel: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
