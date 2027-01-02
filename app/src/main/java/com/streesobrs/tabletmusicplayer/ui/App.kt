package com.streesobrs.tabletmusicplayer.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.streesobrs.tabletmusicplayer.data.AlbumGroup
import com.streesobrs.tabletmusicplayer.data.AppSettings
import com.streesobrs.tabletmusicplayer.data.ArtistGroup
import com.streesobrs.tabletmusicplayer.data.DataBackupManager
import com.streesobrs.tabletmusicplayer.data.LyricsRepository
import com.streesobrs.tabletmusicplayer.data.PlayStatsRepository
import com.streesobrs.tabletmusicplayer.data.formatListeningDuration
import com.streesobrs.tabletmusicplayer.data.summarize
import com.streesobrs.tabletmusicplayer.data.MusicRepository
import com.streesobrs.tabletmusicplayer.data.Playlist
import com.streesobrs.tabletmusicplayer.data.model.Music
import com.streesobrs.tabletmusicplayer.playback.PlayerManager
import com.streesobrs.tabletmusicplayer.ui.components.MiniPlayer
import com.streesobrs.tabletmusicplayer.ui.components.UpdateDialog
import com.streesobrs.tabletmusicplayer.ui.components.shareSong
import com.streesobrs.tabletmusicplayer.ui.screens.AlbumDetailScreen
import com.streesobrs.tabletmusicplayer.ui.screens.AlbumsScreen
import com.streesobrs.tabletmusicplayer.ui.screens.ArtistDetailScreen
import com.streesobrs.tabletmusicplayer.ui.screens.ArtistsScreen
import com.streesobrs.tabletmusicplayer.ui.screens.FeedbackScreen
import com.streesobrs.tabletmusicplayer.ui.screens.FoldersScreen
import com.streesobrs.tabletmusicplayer.ui.screens.GlobalSearchScreen
import com.streesobrs.tabletmusicplayer.ui.screens.HomeScreen
import com.streesobrs.tabletmusicplayer.ui.screens.NowPlayingScreen
import com.streesobrs.tabletmusicplayer.ui.screens.ListeningStatsScreen
import com.streesobrs.tabletmusicplayer.ui.screens.PlaylistDetailScreen
import com.streesobrs.tabletmusicplayer.ui.screens.PlaylistsScreen
import com.streesobrs.tabletmusicplayer.ui.screens.SettingsScreen
import com.streesobrs.tabletmusicplayer.ui.screens.SongsScreen
import com.streesobrs.tabletmusicplayer.ui.theme.gradientFor
import com.streesobrs.tabletmusicplayer.update.UpdateManager
import com.streesobrs.tabletmusicplayer.update.UpdateStatus
import com.streesobrs.tabletmusicplayer.util.Lyrics
import kotlinx.coroutines.launch

enum class Section(val label: String, val icon: ImageVector) {
    HOME("首页", Icons.Rounded.Home),
    SONGS("歌曲", Icons.Rounded.LibraryMusic),
    ALBUMS("专辑", Icons.Rounded.Album),
    ARTISTS("歌手", Icons.Rounded.Person),
    PLAYLISTS("歌单", Icons.AutoMirrored.Rounded.QueueMusic),
    SETTINGS("设置", Icons.Rounded.Settings),
}

sealed interface Detail {
    data class AlbumDetail(val album: AlbumGroup) : Detail
    data class ArtistDetail(val artist: ArtistGroup) : Detail
    data class PlaylistDetail(val playlist: Playlist) : Detail
    data class FolderDetail(val path: String) : Detail
    data object Folders : Detail
    data object GlobalSearch : Detail
    data object Favorites : Detail
    data object Recent : Detail
    data object Feedback : Detail
    data object ListeningStats : Detail
}

@Composable
fun TabletMusicApp(
    repository: MusicRepository,
    playerManager: PlayerManager,
    updateManager: UpdateManager,
    lyricsRepository: LyricsRepository,
    settings: AppSettings,
    playStatsRepository: PlayStatsRepository,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onPickLrc: (Long) -> Unit,
) {
    val songs by repository.songs.collectAsStateWithLifecycle()
    val isLoading by repository.isLoading.collectAsStateWithLifecycle()
    val favorites by repository.favorites.collectAsStateWithLifecycle()
    val recentSongs by repository.recentSongs.collectAsStateWithLifecycle()
    val favoriteSongs by repository.favoriteSongs.collectAsStateWithLifecycle()
    val playlists by repository.playlists.collectAsStateWithLifecycle()
    val albums by repository.albums.collectAsStateWithLifecycle()
    val artists by repository.artists.collectAsStateWithLifecycle()
    val folders by repository.folders.collectAsStateWithLifecycle()
    val playerState by playerManager.state.collectAsStateWithLifecycle()
    val equalizerState by playerManager.equalizerState.collectAsStateWithLifecycle()
    val updateState by updateManager.state.collectAsStateWithLifecycle()
    val updateChannel by updateManager.channel.collectAsStateWithLifecycle()
    val lrcVersion by lyricsRepository.customLrcVersion.collectAsStateWithLifecycle()
    val themeMode by settings.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by settings.dynamicColor.collectAsStateWithLifecycle()
    val pureBlackDark by settings.pureBlackDark.collectAsStateWithLifecycle()
    val lyricsTextSize by settings.lyricsTextSize.collectAsStateWithLifecycle()
    val lyricsAlignment by settings.lyricsAlignment.collectAsStateWithLifecycle()
    val lyricsSpacing by settings.lyricsSpacing.collectAsStateWithLifecycle()
    val lyricsOffsetMs by settings.lyricsOffsetMs.collectAsStateWithLifecycle()
    val restoreLastSession by settings.restoreLastSession.collectAsStateWithLifecycle()
    val fadeInOut by settings.fadeInOut.collectAsStateWithLifecycle()
    val scanMinDuration by settings.scanMinDuration.collectAsStateWithLifecycle()
    val songSortOrder by settings.songSortOrder.collectAsStateWithLifecycle()
    val playStats by playStatsRepository.stats.collectAsStateWithLifecycle()
    val playStatsSummary = remember(playStats) { playStats.summarize(null) }
    val statsSubtitle = if (playStatsSummary.playCount == 0 && playStatsSummary.listenedMs == 0L) {
        "还没有听歌记录，播放歌曲后自动统计播放次数与时长"
    } else {
        "累计收听 ${formatListeningDuration(playStatsSummary.listenedMs)} · 播放 ${playStatsSummary.playCount} 次 · 查看年度排行"
    }

    val currentSong = playerState.current
    var lyrics by remember { mutableStateOf<Lyrics?>(null) }
    var lyricsLoading by remember { mutableStateOf(false) }
    LaunchedEffect(currentSong?.id, lrcVersion) {
        if (currentSong == null) {
            lyrics = null
            lyricsLoading = false
            return@LaunchedEffect
        }
        lyricsLoading = true
        lyrics = lyricsRepository.load(currentSong)
        lyricsLoading = false
    }
    val hasCustomLrc = remember(currentSong?.id, lrcVersion) {
        currentSong?.id?.let { lyricsRepository.hasCustomLrc(it) } == true
    }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        playerManager.messages.collect { message ->
            launch { snackbarHostState.showSnackbar(message) }
        }
    }

    LaunchedEffect(Unit) {
        updateManager.messages.collect { message ->
            launch { snackbarHostState.showSnackbar(message) }
        }
    }

    // 启动时静默检查一次更新；发现新版本才会弹出更新对话框
    LaunchedEffect(Unit) { updateManager.checkForUpdates(manual = false) }

    // 从「安装未知应用」授权页返回时，若已授权则自动继续安装
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> updateManager.onAppResume()
                Lifecycle.Event.ON_PAUSE -> updateManager.onAppBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var section by rememberSaveable { mutableStateOf(Section.HOME) }
    var detail by remember { mutableStateOf<Detail?>(null) }
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var playlistToRename by remember { mutableStateOf<Playlist?>(null) }
    var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }
    var songsForPlaylist by remember { mutableStateOf<List<Music>?>(null) }
    var pendingAddSongs by remember { mutableStateOf<List<Music>?>(null) }

    fun toast(text: String) {
        scope.launch { snackbarHostState.showSnackbar(text) }
    }

    fun writeTextToUri(uri: Uri, text: String): Boolean = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            ?: error("无法写入文件")
    }.isSuccess

    fun readTextFromUri(uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
    }.getOrNull()

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                DataBackupManager.exportJson(repository, settings, playStatsRepository)
            }.getOrNull()
            val ok = text != null && writeTextToUri(uri, text)
            toast(if (ok) "备份已导出" else "备份导出失败")
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = readTextFromUri(uri)
            if (raw == null) {
                toast("读取备份文件失败")
            } else {
                val ok = runCatching {
                    DataBackupManager.importJson(raw, repository, settings, playStatsRepository)
                }.getOrDefault(false)
                toast(if (ok) "已恢复备份" else "无法识别的备份文件")
            }
        }
    }
    val exportM3uLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri ->
        if (uri != null) {
            val ok = writeTextToUri(uri, repository.exportPlaylistsM3u())
            toast(if (ok) "歌单已导出为 M3U" else "歌单导出失败")
        }
    }
    val importM3uLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = readTextFromUri(uri)
            if (raw == null) {
                toast("读取 M3U 文件失败")
            } else {
                val result = runCatching { repository.importPlaylistsFromM3u(raw) }.getOrNull()
                toast(
                    when {
                        result == null -> "导入歌单失败"
                        result.playlists == 0 -> "没有解析到歌单"
                        else -> "已导入 ${result.playlists} 个歌单（匹配 ${result.songs} 首歌曲）"
                    }
                )
            }
        }
    }

    val playAll: (List<Music>, Int, Boolean) -> Unit = { list, index, shuffle ->
        if (list.isNotEmpty()) {
            playerManager.playQueue(list, index.coerceIn(0, list.lastIndex), shuffle)
        }
    }

    val toggleFavorite: (Music) -> Unit = { song ->
        val wasFavorite = song.id in favorites
        repository.toggleFavorite(song.id)
        toast(if (wasFavorite) "已取消收藏" else "已收藏")
    }

    val playNext: (Music) -> Unit = { song ->
        playerManager.playNext(song)
        toast("已加入下一首播放")
    }

    val askAddToPlaylist: (Music) -> Unit = { song -> songsForPlaylist = listOf(song) }
    val askAddSongsToPlaylist: (List<Music>) -> Unit = { list ->
        if (list.isNotEmpty()) songsForPlaylist = list
    }

    // 应用内更新弹窗（检查到新版本 / 下载进度 / 安装引导），在权限引导页也可见
    UpdateDialog(
        state = updateState,
        currentVersion = updateManager.currentVersionName,
        onDismiss = { updateManager.dismissDialog() },
        onDownload = { updateManager.downloadUpdate() },
        onCancelDownload = { updateManager.cancelDownload() },
        onInstall = { updateManager.installDownloadedUpdate() },
        onOpenPermissionSettings = { updateManager.openInstallPermissionSettings() },
    )

    if (!hasPermission) {
        PermissionScreen(onRequestPermission = onRequestPermission)
        return
    }

    BackHandler(enabled = showNowPlaying) { showNowPlaying = false }
    BackHandler(enabled = !showNowPlaying && detail != null) { detail = null }

    // 全屏与双栏右侧面板共用同一套播放界面，避免功能分叉
    val nowPlayingContent: @Composable (embedded: Boolean, modifier: Modifier) -> Unit = { embedded, mod ->
        NowPlayingScreen(
            state = playerState,
            favorites = favorites,
            onClose = { showNowPlaying = false },
            onToggle = { playerManager.togglePlayPause() },
            onNext = { playerManager.next() },
            onPrevious = { playerManager.previous() },
            onSeek = { playerManager.seekTo(it) },
            onToggleShuffle = { playerManager.toggleShuffle() },
            onCycleRepeat = { playerManager.cycleRepeatMode() },
            onToggleFavorite = toggleFavorite,
            onAddToPlaylist = askAddToPlaylist,
            onShare = { shareSong(context, it) },
            onJumpTo = { playerManager.jumpToIndex(it) },
            onRemoveFromQueue = { playerManager.removeFromQueue(it) },
            onClearQueue = { playerManager.clearQueue() },
            onMoveQueueItem = { from, to -> playerManager.moveInQueue(from, to) },
            onCycleAbRepeat = { playerManager.cycleAbRepeat() },
            onSetSleepTimerMinutes = { playerManager.setSleepTimerMinutes(it) },
            onSetSleepTimerUntilEndOfSong = { playerManager.setSleepTimerUntilEndOfSong() },
            onCancelSleepTimer = { playerManager.cancelSleepTimer() },
            onSetPlaybackSpeed = { playerManager.setPlaybackSpeed(it) },
            lyrics = lyrics,
            lyricsLoading = lyricsLoading,
            hasCustomLrc = hasCustomLrc,
            onPickLrc = { playerState.current?.id?.let { songId -> onPickLrc(songId) } },
            onClearCustomLrc = {
                playerState.current?.id?.let { songId -> lyricsRepository.clearCustomLrc(songId) }
            },
            equalizerState = equalizerState,
            onEqualizerPreset = { playerManager.setEqualizerPreset(it) },
            onEqualizerBand = { band, level -> playerManager.setEqualizerBand(band, level) },
            onEqualizerEnabled = { playerManager.setEqualizerEnabled(it) },
            lyricsTextScale = lyricsTextSize.scale,
            lyricsOffsetMs = lyricsOffsetMs,
            onLyricsOffsetChange = { settings.setLyricsOffsetMs(it) },
            lyricsAlignment = lyricsAlignment,
            lyricsSpacingFactor = lyricsSpacing.factor,
            embedded = embedded,
            modifier = mod,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            val splitView = useRail && maxWidth >= 960.dp && section == Section.SONGS && detail == null
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        Column {
                            AnimatedVisibility(
                                visible = playerState.current != null,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                MiniPlayer(
                                    state = playerState,
                                    onToggle = { playerManager.togglePlayPause() },
                                    onNext = { playerManager.next() },
                                    onPrevious = { playerManager.previous() },
                                    onOpen = { showNowPlaying = true },
                                )
                            }
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                                Section.entries.forEach { item ->
                                    NavigationBarItem(
                                        selected = section == item && detail == null,
                                        onClick = {
                                            section = item
                                            detail = null
                                            showNowPlaying = false
                                        },
                                        icon = { Icon(item.icon, item.label) },
                                        label = { Text(item.label) },
                                    )
                                }
                            }
                        }
                    }
                },
            ) { padding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            header = { RailHeader() },
                        ) {
                            Section.entries.forEach { item ->
                                NavigationRailItem(
                                    selected = section == item && detail == null,
                                    onClick = {
                                        section = item
                                        detail = null
                                        showNowPlaying = false
                                    },
                                    icon = { Icon(item.icon, item.label) },
                                    label = { Text(item.label) },
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            when (val currentDetail = detail) {
                                is Detail.AlbumDetail -> AlbumDetailScreen(
                                    album = currentDetail.album,
                                    favorites = favorites,
                                    playerState = playerState,
                                    onBack = { detail = null },
                                    onPlayAll = playAll,
                                    onPlayNext = playNext,
                                    onAddToPlaylist = askAddToPlaylist,
                                    onToggleFavorite = toggleFavorite,
                                    onShare = { shareSong(context, it) },
                                )

                                is Detail.ArtistDetail -> ArtistDetailScreen(
                                    artist = currentDetail.artist,
                                    favorites = favorites,
                                    playerState = playerState,
                                    onBack = { detail = null },
                                    onPlayAll = playAll,
                                    onPlayNext = playNext,
                                    onAddToPlaylist = askAddToPlaylist,
                                    onToggleFavorite = toggleFavorite,
                                    onShare = { shareSong(context, it) },
                                )

                                Detail.Favorites -> PlaylistDetailScreen(
                                    title = "我的收藏",
                                    subtitle = "${favoriteSongs.size} 首歌曲",
                                    songs = favoriteSongs,
                                    favorites = favorites,
                                    playerState = playerState,
                                    onBack = { detail = null },
                                    onPlayAll = playAll,
                                    onPlayNext = playNext,
                                    onAddToPlaylist = askAddToPlaylist,
                                    onToggleFavorite = toggleFavorite,
                                    onShare = { shareSong(context, it) },
                                    onBrowseSongs = {
                                        detail = null
                                        section = Section.SONGS
                                    },
                                )

                                Detail.Recent -> PlaylistDetailScreen(
                                    title = "最近播放",
                                    subtitle = "${recentSongs.size} 首歌曲",
                                    songs = recentSongs,
                                    favorites = favorites,
                                    playerState = playerState,
                                    onBack = { detail = null },
                                    onPlayAll = playAll,
                                    onPlayNext = playNext,
                                    onAddToPlaylist = askAddToPlaylist,
                                    onToggleFavorite = toggleFavorite,
                                    onShare = { shareSong(context, it) },
                                    onBrowseSongs = {
                                        detail = null
                                        section = Section.SONGS
                                    },
                                )

                                is Detail.PlaylistDetail -> {
                                    val live = playlists.firstOrNull { it.id == currentDetail.playlist.id }
                                        ?: currentDetail.playlist
                                    val playlistSongs = live.songIds.mapNotNull { id ->
                                        songs.firstOrNull { it.id == id }
                                    }
                                    PlaylistDetailScreen(
                                        title = live.name,
                                        subtitle = "${playlistSongs.size} 首歌曲",
                                        songs = playlistSongs,
                                        favorites = favorites,
                                        playerState = playerState,
                                        onBack = { detail = null },
                                        onPlayAll = playAll,
                                        onPlayNext = playNext,
                                        onAddToPlaylist = askAddToPlaylist,
                                        onToggleFavorite = toggleFavorite,
                                        onShare = { shareSong(context, it) },
                                        onRemove = { song ->
                                            repository.removeFromPlaylist(live.id, song.id)
                                            toast("已从歌单移除")
                                        },
                                        onBrowseSongs = {
                                            detail = null
                                            section = Section.SONGS
                                        },
                                    )
                                }

                                Detail.Feedback -> FeedbackScreen(
                                    versionName = updateManager.currentVersionName,
                                    buildTypeLabel = if (
                                        updateManager.currentVersionName.contains("-debug", ignoreCase = true)
                                    ) "Debug 测试版" else "Release 正式版",
                                    songsCount = songs.size,
                                    albumsCount = albums.size,
                                    onBack = { detail = null },
                                    onMessage = { toast(it) },
                                )

                                Detail.ListeningStats -> ListeningStatsScreen(
                                    songs = songs,
                                    stats = playStats,
                                    onBack = { detail = null },
                                    onPlayAll = { list, index -> playAll(list, index, false) },
                                )

                                Detail.Folders -> FoldersScreen(
                                    folders = folders,
                                    onOpenFolder = { detail = Detail.FolderDetail(it.path) },
                                    onBack = { detail = null },
                                )

                                is Detail.FolderDetail -> {
                                    val folder = folders.firstOrNull { it.path == currentDetail.path }
                                    if (folder == null) {
                                        LaunchedEffect(currentDetail.path, folders) {
                                            if (folders.isNotEmpty()) detail = Detail.Folders
                                        }
                                    } else {
                                        PlaylistDetailScreen(
                                            title = folder.name,
                                            subtitle = if (folder.path.isEmpty()) {
                                                "${folder.songs.size} 首歌曲"
                                            } else {
                                                "${folder.path} · ${folder.songs.size} 首歌曲"
                                            },
                                            songs = folder.songs,
                                            favorites = favorites,
                                            playerState = playerState,
                                            onBack = { detail = Detail.Folders },
                                            onPlayAll = playAll,
                                            onPlayNext = playNext,
                                            onAddToPlaylist = askAddToPlaylist,
                                            onToggleFavorite = toggleFavorite,
                                            onShare = { shareSong(context, it) },
                                        )
                                    }
                                }

                                Detail.GlobalSearch -> GlobalSearchScreen(
                                    songs = songs,
                                    albums = albums,
                                    artists = artists,
                                    playlists = playlists,
                                    onBack = { detail = null },
                                    onPlayAll = { list, index -> playAll(list, index, false) },
                                    onOpenAlbum = { detail = Detail.AlbumDetail(it) },
                                    onOpenArtist = { detail = Detail.ArtistDetail(it) },
                                    onOpenPlaylist = { detail = Detail.PlaylistDetail(it) },
                                )

                                null -> when (section) {
                                    Section.HOME -> HomeScreen(
                                        songs = songs,
                                        albums = albums,
                                        artists = artists,
                                        recentSongs = recentSongs,
                                        favoriteSongs = favoriteSongs,
                                        playlists = playlists,
                                        playerState = playerState,
                                        isLoading = isLoading,
                                        onPlayAll = playAll,
                                        onOpenPlaylist = { detail = Detail.PlaylistDetail(it) },
                                        onOpenFavorites = { detail = Detail.Favorites },
                                        onOpenRecent = { detail = Detail.Recent },
                                        onCreatePlaylist = { showCreatePlaylist = true },
                                        onOpenAlbum = { detail = Detail.AlbumDetail(it) },
                                        onNavigateSongs = {
                                            section = Section.SONGS
                                            detail = null
                                        },
                                        onNavigateAlbums = {
                                            section = Section.ALBUMS
                                            detail = null
                                        },
                                        onNavigateArtists = {
                                            section = Section.ARTISTS
                                            detail = null
                                        },
                                        onNavigatePlaylists = {
                                            section = Section.PLAYLISTS
                                            detail = null
                                        },
                                        onOpenNowPlaying = { showNowPlaying = true },
                                        onOpenSearch = { detail = Detail.GlobalSearch },
                                        onRescan = {
                                            repository.refresh()
                                            toast("正在重新扫描音乐库…")
                                        },
                                    )

                                    Section.SONGS -> if (splitView) {
                                        Row(Modifier.fillMaxSize()) {
                                            SongsScreen(
                                                songs = songs,
                                                favorites = favorites,
                                                playerState = playerState,
                                                isLoading = isLoading,
                                                sortOrder = songSortOrder,
                                                onSortOrderChange = { settings.setSongSortOrder(it) },
                                                onPlayAll = playAll,
                                                onPlayNext = playNext,
                                                onAddToPlaylist = askAddToPlaylist,
                                                onAddSongsToPlaylist = askAddSongsToPlaylist,
                                                onToggleFavorite = toggleFavorite,
                                                onShare = { shareSong(context, it) },
                                                onRescan = {
                                                    repository.refresh()
                                                    toast("正在重新扫描音乐库…")
                                                },
                                                onOpenFolders = { detail = Detail.Folders },
                                                modifier = Modifier.weight(1f),
                                            )
                                            VerticalDivider()
                                            Box(
                                                modifier = Modifier
                                                    .width(400.dp)
                                                    .fillMaxHeight(),
                                            ) {
                                                if (playerState.current != null) {
                                                    nowPlayingContent(true, Modifier.fillMaxSize())
                                                } else {
                                                    Column(
                                                        modifier = Modifier.fillMaxSize(),
                                                        verticalArrangement = Arrangement.Center,
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.MusicNote,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(48.dp),
                                                        )
                                                        Spacer(Modifier.height(12.dp))
                                                        Text(
                                                            text = "点击左侧歌曲开始播放",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        SongsScreen(
                                            songs = songs,
                                            favorites = favorites,
                                            playerState = playerState,
                                            isLoading = isLoading,
                                            sortOrder = songSortOrder,
                                            onSortOrderChange = { settings.setSongSortOrder(it) },
                                            onPlayAll = playAll,
                                            onPlayNext = playNext,
                                            onAddToPlaylist = askAddToPlaylist,
                                            onAddSongsToPlaylist = askAddSongsToPlaylist,
                                            onToggleFavorite = toggleFavorite,
                                            onShare = { shareSong(context, it) },
                                            onRescan = {
                                                repository.refresh()
                                                toast("正在重新扫描音乐库…")
                                            },
                                            onOpenFolders = { detail = Detail.Folders },
                                        )
                                    }

                                    Section.ALBUMS -> AlbumsScreen(
                                        albums = albums,
                                        onOpenAlbum = { detail = Detail.AlbumDetail(it) },
                                    )

                                    Section.ARTISTS -> ArtistsScreen(
                                        artists = artists,
                                        onOpenArtist = { detail = Detail.ArtistDetail(it) },
                                    )

                                    Section.PLAYLISTS -> PlaylistsScreen(
                                        playlists = playlists,
                                        favoriteCount = favoriteSongs.size,
                                        recentCount = recentSongs.size,
                                        onOpenPlaylist = { detail = Detail.PlaylistDetail(it) },
                                        onOpenFavorites = { detail = Detail.Favorites },
                                        onOpenRecent = { detail = Detail.Recent },
                                        onCreatePlaylist = { showCreatePlaylist = true },
                                        onRenamePlaylist = { playlistToRename = it },
                                        onDeletePlaylist = { playlistToDelete = it },
                                    )

                                    Section.SETTINGS -> SettingsScreen(
                                        songsCount = songs.size,
                                        albumsCount = albums.size,
                                        artistsCount = artists.size,
                                        playlistsCount = playlists.size,
                                        favoritesCount = favorites.size,
                                        recentCount = recentSongs.size,
                                        isLoading = isLoading,
                                        versionName = updateManager.currentVersionName,
                                        updateState = updateState,
                                        updateChannel = updateChannel,
                                        onSelectChannel = { updateManager.setChannel(it) },
                                        onRescan = { repository.refresh() },
                                        onClearRecent = { repository.clearRecent() },
                                        onCheckUpdate = {
                                            when (updateState.status) {
                                                is UpdateStatus.Available,
                                                is UpdateStatus.Downloaded,
                                                is UpdateStatus.NeedsPermission -> updateManager.showDialog()
                                                else -> updateManager.checkForUpdates(manual = true)
                                            }
                                        },
                                        onMessage = { toast(it) },
                                        playerState = playerState,
                                        onSetPlaybackSpeed = { playerManager.setPlaybackSpeed(it) },
                                        onSetSleepTimerMinutes = { playerManager.setSleepTimerMinutes(it) },
                                        onSetSleepTimerUntilEndOfSong = { playerManager.setSleepTimerUntilEndOfSong() },
                                        onCancelSleepTimer = { playerManager.cancelSleepTimer() },
                                        equalizerState = equalizerState,
                                        onEqualizerPreset = { playerManager.setEqualizerPreset(it) },
                                        onEqualizerBand = { band, level -> playerManager.setEqualizerBand(band, level) },
                                        onEqualizerEnabled = { playerManager.setEqualizerEnabled(it) },
                                        themeMode = themeMode,
                                        dynamicColor = dynamicColor,
                                        lyricsTextSize = lyricsTextSize,
                                        onSelectThemeMode = { settings.setThemeMode(it) },
                                        onSetDynamicColor = { settings.setDynamicColor(it) },
                                        onSelectLyricsTextSize = { settings.setLyricsTextSize(it) },
                                        onOpenFeedback = { detail = Detail.Feedback },
                                        statsSubtitle = statsSubtitle,
                                        onOpenListeningStats = { detail = Detail.ListeningStats },
                                        onOpenFolders = { detail = Detail.Folders },
                                        onOpenGlobalSearch = { detail = Detail.GlobalSearch },
                                        pureBlackDark = pureBlackDark,
                                        onSetPureBlackDark = { settings.setPureBlackDark(it) },
                                        restoreLastSession = restoreLastSession,
                                        onSetRestoreLastSession = { settings.setRestoreLastSession(it) },
                                        fadeInOut = fadeInOut,
                                        onSetFadeInOut = { settings.setFadeInOut(it) },
                                        lyricsAlignment = lyricsAlignment,
                                        onSelectLyricsAlignment = { settings.setLyricsAlignment(it) },
                                        lyricsSpacing = lyricsSpacing,
                                        onSelectLyricsSpacing = { settings.setLyricsSpacing(it) },
                                        lyricsOffsetMs = lyricsOffsetMs,
                                        onLyricsOffsetChange = { settings.setLyricsOffsetMs(it) },
                                        scanMinDuration = scanMinDuration,
                                        onSelectScanMinDuration = { duration ->
                                            settings.setScanMinDuration(duration)
                                            repository.refresh()
                                            toast("已设为忽略短于 ${duration.label} 的音频，正在重新扫描")
                                        },
                                        onExportBackup = { exportBackupLauncher.launch("tablet-music-backup.json") },
                                        onImportBackup = { importBackupLauncher.launch(arrayOf("*/*")) },
                                        onExportM3u = { exportM3uLauncher.launch("playlists.m3u") },
                                        onImportM3u = { importM3uLauncher.launch(arrayOf("*/*")) },
                                    )
                                }
                            }
                        }
                        if (useRail) {
                            AnimatedVisibility(
                                visible = playerState.current != null && !splitView,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                MiniPlayer(
                                    state = playerState,
                                    onToggle = { playerManager.togglePlayPause() },
                                    onNext = { playerManager.next() },
                                    onPrevious = { playerManager.previous() },
                                    onOpen = { showNowPlaying = true },
                                )
                            }
                        }
                    }
                }
            }
        }

        // 全屏正在播放页（宽屏歌曲页由右侧常驻面板替代）
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val fullScreenSplit = maxWidth >= 960.dp && section == Section.SONGS && detail == null
            AnimatedVisibility(
                visible = showNowPlaying && playerState.current != null && !fullScreenSplit,
                enter = slideInVertically(
                    animationSpec = tween(320),
                    initialOffsetY = { it },
                ) + fadeIn(tween(220)),
                exit = slideOutVertically(
                    animationSpec = tween(280),
                    targetOffsetY = { it },
                ) + fadeOut(tween(200)),
                modifier = Modifier.fillMaxSize(),
            ) {
                nowPlayingContent(false, Modifier.fillMaxSize())
            }
        }
    }

    // 新建歌单 / 重命名对话框
    if (showCreatePlaylist) {
        PlaylistNameDialog(
            title = "新建歌单",
            confirmLabel = "创建",
            initialName = "",
            onDismiss = {
                showCreatePlaylist = false
                pendingAddSongs = null
            },
            onConfirm = { name ->
                val created = repository.createPlaylist(name)
                val pending = pendingAddSongs
                if (pending != null) {
                    pending.forEach { repository.addToPlaylist(created.id, it.id) }
                    pendingAddSongs = null
                    toast("已添加 ${pending.size} 首歌曲到歌单「${created.name}」")
                } else {
                    toast("已创建歌单「${created.name}」")
                }
                showCreatePlaylist = false
            },
        )
    }

    playlistToRename?.let { playlist ->
        PlaylistNameDialog(
            title = "重命名歌单",
            confirmLabel = "保存",
            initialName = playlist.name,
            onDismiss = { playlistToRename = null },
            onConfirm = { name ->
                repository.renamePlaylist(playlist.id, name)
                playlistToRename = null
                toast("已重命名为「$name」")
            },
        )
    }

    playlistToDelete?.let { playlist ->
        AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            title = { Text("删除歌单") },
            text = { Text("确定删除歌单「${playlist.name}」吗？歌单里的歌曲文件不会被删除。") },
            confirmButton = {
                TextButton(onClick = {
                    repository.deletePlaylist(playlist.id)
                    playlistToDelete = null
                    if (detail is Detail.PlaylistDetail && (detail as Detail.PlaylistDetail).playlist.id == playlist.id) {
                        detail = null
                    }
                    toast("已删除歌单「${playlist.name}」")
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { playlistToDelete = null }) { Text("取消") }
            },
        )
    }

    songsForPlaylist?.let { selected ->
        AddToPlaylistDialog(
            songs = selected,
            playlists = playlists,
            onDismiss = { songsForPlaylist = null },
            onSelect = { playlist ->
                selected.forEach { repository.addToPlaylist(playlist.id, it.id) }
                songsForPlaylist = null
                toast("已添加 ${selected.size} 首歌曲到歌单「${playlist.name}」")
            },
            onCreateNew = {
                pendingAddSongs = selected
                songsForPlaylist = null
                showCreatePlaylist = true
            },
        )
    }
}

@Composable
private fun RailHeader() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(gradientFor(0))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "音乐",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PermissionScreen(onRequestPermission: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(32.dp)
                .widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(108.dp)
                    .clip(RoundedCornerShape(34.dp))
                    .background(Brush.linearGradient(gradientFor(0))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.LibraryMusic,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(54.dp),
                )
            }
            Spacer(Modifier.height(26.dp))
            Text(
                text = "让本地音乐响起来",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "需要读取设备上的音频文件权限，才能扫描并播放本机音乐。所有数据仅保存在本机，不会上传。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "· 音乐和音频权限：用于扫描本机歌曲与内嵌歌词\n· 通知权限（Android 13+）：用于显示播放控制与更新下载进度\n如果之前拒绝过权限，可在系统「设置 → 应用 → Tablet Music Player → 权限」中重新开启。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
            )
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
            ) {
                Text("授予权限", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun PlaylistNameDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("歌单名称") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim()) },
                enabled = name.isNotBlank(),
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun AddToPlaylistDialog(
    songs: List<Music>,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelect: (Playlist) -> Unit,
    onCreateNew: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加到歌单") },
        text = {
            Column {
                Text(
                    text = if (songs.size == 1) {
                        songs.first().title
                    } else {
                        "${songs.firstOrNull()?.title.orEmpty()} 等 ${songs.size} 首歌曲"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(12.dp))
                if (playlists.isEmpty()) {
                    Text(
                        text = "还没有歌单，点击下方“新建歌单”创建一个吧",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        playlists.forEach { playlist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelect(playlist) }
                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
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
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCreateNew) { Text("新建歌单") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}
