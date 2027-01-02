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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.streesobrs.tabletmusicplayer.data.AlbumGroup
import com.streesobrs.tabletmusicplayer.data.ArtistGroup
import com.streesobrs.tabletmusicplayer.data.Playlist
import com.streesobrs.tabletmusicplayer.data.model.Music
import com.streesobrs.tabletmusicplayer.ui.components.AlbumArt
import com.streesobrs.tabletmusicplayer.ui.components.ArtistAvatar
import com.streesobrs.tabletmusicplayer.ui.components.EmptyState
import com.streesobrs.tabletmusicplayer.ui.components.ScreenHeader
import com.streesobrs.tabletmusicplayer.ui.components.SectionTitle
import com.streesobrs.tabletmusicplayer.ui.theme.gradientFor

@Composable
fun GlobalSearchScreen(
    songs: List<Music>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    playlists: List<Playlist>,
    onBack: () -> Unit,
    onPlayAll: (List<Music>, Int) -> Unit,
    onOpenAlbum: (AlbumGroup) -> Unit,
    onOpenArtist: (ArtistGroup) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val q = query.trim()
    val matchedSongs = remember(songs, q) {
        if (q.isEmpty()) emptyList() else songs.filter {
            it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true)
        }
    }
    val matchedAlbums = remember(albums, q) {
        if (q.isEmpty()) emptyList() else albums.filter {
            it.name.contains(q, true) || it.artist.contains(q, true)
        }
    }
    val matchedArtists = remember(artists, q) {
        if (q.isEmpty()) emptyList() else artists.filter { it.name.contains(q, true) }
    }
    val matchedPlaylists = remember(playlists, q) {
        if (q.isEmpty()) emptyList() else playlists.filter { it.name.contains(q, true) }
    }
    val hasResults = matchedSongs.isNotEmpty() || matchedAlbums.isNotEmpty() ||
        matchedArtists.isNotEmpty() || matchedPlaylists.isNotEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 28.dp, end = 28.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            ScreenHeader(
                title = "全局搜索",
                subtitle = "一次搜索歌曲、专辑、歌手和歌单",
                onBack = onBack,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("搜索歌曲、专辑、歌手或歌单") },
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
            Spacer(Modifier.height(12.dp))
        }

        if (q.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "输入关键词开始搜索",
                    subtitle = "支持按歌名、歌手、专辑和歌单名称搜索，结果会分类展示",
                )
            }
        } else if (!hasResults) {
            item {
                EmptyState(
                    icon = Icons.Rounded.SearchOff,
                    title = "没有找到“$q”",
                    subtitle = "换个关键词试试，或只输入其中一部分字",
                )
            }
        } else {
            if (matchedSongs.isNotEmpty()) {
                item { SectionTitle(title = "歌曲 · ${matchedSongs.size}") }
                val shown = matchedSongs.take(12)
                itemsIndexed(shown, key = { _, s -> "song-${s.id}" }) { index, song ->
                    SearchSongRow(
                        song = song,
                        onClick = { onPlayAll(shown, index) },
                    )
                }
                if (matchedSongs.size > shown.size) {
                    item {
                        Text(
                            text = "还有 ${matchedSongs.size - shown.size} 首，输入更精确的关键词可缩小范围",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            if (matchedAlbums.isNotEmpty()) {
                item { SectionTitle(title = "专辑 · ${matchedAlbums.size}") }
                items(matchedAlbums.take(10), key = { "album-${it.key}" }) { album ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenAlbum(album) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AlbumArt(
                            albumId = album.albumId,
                            songUri = album.coverSong.uri,
                            modifier = Modifier.size(48.dp),
                            cornerRadius = 12.dp,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = album.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${album.artist} · ${album.songs.size} 首",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (matchedArtists.isNotEmpty()) {
                item { SectionTitle(title = "歌手 · ${matchedArtists.size}") }
                items(matchedArtists.take(10), key = { "artist-${it.name}" }) { artist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenArtist(artist) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArtistAvatar(name = artist.name, cover = artist.coverSong, size = 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = artist.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${artist.songs.size} 首歌曲 · ${artist.albumCount} 张专辑",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (matchedPlaylists.isNotEmpty()) {
                item { SectionTitle(title = "歌单 · ${matchedPlaylists.size}") }
                items(matchedPlaylists.take(10), key = { "playlist-${it.id}" }) { playlist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenPlaylist(playlist) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(gradientFor(playlist.name.hashCode().toLong()))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = Color.White,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${playlist.songIds.size} 首歌曲",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSongRow(
    song: Music,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
            Text(
                text = "${song.artist} · ${song.album}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
