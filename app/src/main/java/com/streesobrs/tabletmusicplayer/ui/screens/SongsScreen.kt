package com.streesobrs.tabletmusicplayer.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.streesobrs.tabletmusicplayer.data.SongSortOrder
import com.streesobrs.tabletmusicplayer.data.model.Music
import com.streesobrs.tabletmusicplayer.playback.PlayerState
import com.streesobrs.tabletmusicplayer.ui.components.EmptyState
import com.streesobrs.tabletmusicplayer.ui.components.SongRow

@Composable
fun SongsScreen(
    songs: List<Music>,
    favorites: Set<Long>,
    playerState: PlayerState,
    isLoading: Boolean,
    sortOrder: SongSortOrder,
    onSortOrderChange: (SongSortOrder) -> Unit,
    onPlayAll: (List<Music>, Int, Boolean) -> Unit,
    onPlayNext: (Music) -> Unit,
    onAddToPlaylist: (Music) -> Unit,
    onAddSongsToPlaylist: (List<Music>) -> Unit,
    onToggleFavorite: (Music) -> Unit,
    onShare: (Music) -> Unit,
    onRescan: () -> Unit,
    onOpenFolders: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var sortMenu by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val filtered = remember(songs, query, sortOrder) {
        val q = query.trim()
        val base = if (q.isEmpty()) songs else songs.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true)
        }
        when (sortOrder) {
            SongSortOrder.TITLE -> base.sortedBy { it.title.lowercase() }
            SongSortOrder.ARTIST -> base.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
            SongSortOrder.ALBUM -> base.sortedWith(compareBy({ it.album.lowercase() }, { it.trackNumber }, { it.title.lowercase() }))
            SongSortOrder.DURATION -> base.sortedByDescending { it.duration }
            SongSortOrder.DATE_ADDED -> base.sortedByDescending { it.dateAdded }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp, end = 28.dp, top = 20.dp),
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val subtitle = if (filtered.size == songs.size) {
                    "共 ${songs.size} 首歌曲"
                } else {
                    "找到 ${filtered.size} / ${songs.size} 首歌曲"
                }
                // 手机竖屏宽度不够时改为上下排布，避免标题被按钮挤成一字一行
                if (maxWidth < 480.dp) {
                    Column {
                        Text(
                            text = "歌曲",
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilledTonalButton(
                                onClick = { if (filtered.isNotEmpty()) onPlayAll(filtered, 0, true) },
                                enabled = filtered.isNotEmpty(),
                            ) {
                                Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("随机播放", maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = { if (filtered.isNotEmpty()) onPlayAll(filtered, 0, false) },
                                enabled = filtered.isNotEmpty(),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("播放全部", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(text = "歌曲", style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FilledTonalButton(
                            onClick = { if (filtered.isNotEmpty()) onPlayAll(filtered, 0, true) },
                            enabled = filtered.isNotEmpty(),
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("随机播放", maxLines = 1, softWrap = false)
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = { if (filtered.isNotEmpty()) onPlayAll(filtered, 0, false) },
                            enabled = filtered.isNotEmpty(),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("播放全部", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("搜索歌曲、歌手或专辑") },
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
                Spacer(Modifier.width(8.dp))
                Box {
                    IconButton(onClick = { sortMenu = true }) {
                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "排序")
                    }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        SongSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = { Text(order.label) },
                                leadingIcon = if (order == sortOrder) {
                                    { Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary) }
                                } else null,
                                onClick = {
                                    onSortOrderChange(order)
                                    sortMenu = false
                                },
                            )
                        }
                    }
                }
                IconButton(onClick = onOpenFolders) {
                    Icon(Icons.Rounded.Folder, contentDescription = "按文件夹浏览")
                }
            }
            Spacer(Modifier.height(10.dp))

            val selectedSongs = filtered.filter { it.id in selectedIds }
            if (selectionMode) {
                Column(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val allSelected = filtered.isNotEmpty() && selectedSongs.size == filtered.size
                        Checkbox(
                            checked = allSelected,
                            onCheckedChange = { checked ->
                                selectedIds = if (checked) filtered.map { it.id }.toSet() else emptySet()
                            },
                        )
                        Text(
                            text = "已选 ${selectedSongs.size} 首",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = {
                            selectionMode = false
                            selectedIds = emptySet()
                        }) { Text("取消") }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = {
                                selectedSongs.filter { it.id !in favorites }.forEach { onToggleFavorite(it) }
                                selectionMode = false
                                selectedIds = emptySet()
                            },
                            enabled = selectedSongs.isNotEmpty(),
                        ) {
                            Icon(Icons.Rounded.FavoriteBorder, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("收藏", maxLines = 1, softWrap = false)
                        }
                        FilledTonalButton(
                            onClick = {
                                selectedSongs.asReversed().forEach { onPlayNext(it) }
                                selectionMode = false
                                selectedIds = emptySet()
                            },
                            enabled = selectedSongs.isNotEmpty(),
                        ) {
                            Icon(Icons.Rounded.QueuePlayNext, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("下一首播放", maxLines = 1, softWrap = false)
                        }
                        FilledTonalButton(
                            onClick = {
                                val list = selectedSongs
                                selectionMode = false
                                selectedIds = emptySet()
                                if (list.isNotEmpty()) onAddSongsToPlaylist(list)
                            },
                            enabled = selectedSongs.isNotEmpty(),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("添加到歌单", maxLines = 1, softWrap = false)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }

        when {
            isLoading && songs.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(16.dp))
                        Text("正在扫描音乐库…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            songs.isEmpty() -> {
                EmptyState(
                    icon = Icons.Rounded.MusicNote,
                    title = "没有找到音乐文件",
                    subtitle = "请确认设备中已有音频文件，然后重新扫描音乐库",
                    actionText = "重新扫描",
                    onAction = onRescan,
                )
            }

            filtered.isEmpty() -> {
                EmptyState(
                    icon = Icons.Rounded.SearchOff,
                    title = "没有匹配的歌曲",
                    subtitle = "换个关键词试试，或者搜索歌手名、专辑名",
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(filtered, key = { _, song -> song.id }) { index, song ->
                        val selected = selectionMode && song.id in selectedIds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (selectionMode) {
                                Checkbox(
                                    checked = selected,
                                    onCheckedChange = { checked ->
                                        selectedIds = if (checked) selectedIds + song.id else selectedIds - song.id
                                    },
                                )
                            }
                            SongRow(
                                song = song,
                                modifier = Modifier.weight(1f),
                                index = if (selectionMode) null else index + 1,
                                isCurrent = playerState.current?.id == song.id,
                                isPlaying = playerState.isPlaying && playerState.current?.id == song.id,
                                isFavorite = song.id in favorites,
                                selected = selected,
                                onLongClick = {
                                    if (!selectionMode) {
                                        selectionMode = true
                                        selectedIds = setOf(song.id)
                                    }
                                },
                                onClick = {
                                    if (selectionMode) {
                                        selectedIds = if (selected) selectedIds - song.id else selectedIds + song.id
                                    } else {
                                        onPlayAll(filtered, index, false)
                                    }
                                },
                                onPlay = { onPlayAll(filtered, index, false) },
                                onPlayNext = { onPlayNext(song) },
                                onAddToPlaylist = { onAddToPlaylist(song) },
                                onToggleFavorite = { onToggleFavorite(song) },
                                onShare = { onShare(song) },
                            )
                        }
                    }
                }
            }
        }
    }
}
