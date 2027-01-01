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
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

@Composable
fun ArtistsScreen(
    artists: List<ArtistGroup>,
    onOpenArtist: (ArtistGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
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
                    text = "共 ${artists.size} 位歌手",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
            }
        }
        if (artists.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Person,
                    title = "还没有歌手信息",
                    subtitle = "扫描到本地歌曲后，会自动按歌手归类显示在这里",
                )
            }
        } else {
            items(artists, key = { it.name }) { artist ->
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtistAvatar(name = artist.name, cover = artist.coverSong, size = 104.dp)
                Spacer(Modifier.width(20.dp))
                Column(Modifier.weight(1f)) {
                    Text(text = artist.name, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${artist.songs.size} 首歌曲 · ${artist.albumCount} 张专辑",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { onPlayAll(artist.songs, 0, false) }) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("播放全部")
                        }
                        FilledTonalButton(onClick = { onPlayAll(artist.songs, 0, true) }) {
                            Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("随机播放")
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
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
