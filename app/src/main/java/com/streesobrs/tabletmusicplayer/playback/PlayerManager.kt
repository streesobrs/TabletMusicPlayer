package com.streesobrs.tabletmusicplayer.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.streesobrs.tabletmusicplayer.data.MusicRepository
import com.streesobrs.tabletmusicplayer.data.model.Music
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** 界面订阅的完整播放状态 */
data class PlayerState(
    val current: Music? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val queue: List<Music> = emptyList(),
    val queueIndex: Int = -1,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
) {
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

/**
 * 界面层与 Media3 PlaybackService 之间的桥梁：
 * 通过 MediaController 控制播放，并把播放状态暴露为 StateFlow 供 Compose 订阅。
 */
class PlayerManager(
    private val context: Context,
    private val repository: MusicRepository,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var tickerJob: Job? = null

    /** 与 ExoPlayer 播放列表一一对应的歌曲队列 */
    private var queue: List<Music> = emptyList()

    private data class PendingPlay(val songs: List<Music>, val startIndex: Int, val shuffle: Boolean)

    private var pendingPlay: PendingPlay? = null

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val controllerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) = refreshState()

        override fun onPlaybackStateChanged(playbackState: Int) = refreshState()

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val song = resolveCurrent()
            if (song != null) repository.recordPlay(song.id)
            _state.update {
                it.copy(
                    current = song,
                    positionMs = 0L,
                    durationMs = song?.duration ?: it.durationMs,
                    queue = queue,
                )
            }
            refreshState()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = refreshState()

        override fun onRepeatModeChanged(repeatMode: Int) = refreshState()

        override fun onPlayerError(error: PlaybackException) {
            _messages.tryEmit("播放失败：${error.errorCodeName}")
        }
    }

    init {
        // 音乐库扫描完成后，如果当前队列为空而服务仍在播放，补齐队列信息
        scope.launch {
            repository.songs.collect {
                if (controller != null && queue.isEmpty()) {
                    rebuildQueueFromController()
                    refreshState()
                }
            }
        }
    }

    /** 连接播放服务（幂等），在界面可见时调用 */
    fun connect() {
        if (controller != null || controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            if (future.isCancelled) return@addListener
            try {
                val c = future.get()
                controller = c
                c.addListener(controllerListener)
                rebuildQueueFromController()
                refreshState()
                startTicker()
                pendingPlay?.let { pending ->
                    pendingPlay = null
                    playQueue(pending.songs, pending.startIndex, pending.shuffle)
                }
            } catch (e: Exception) {
                controllerFuture = null
                controller = null
                _messages.tryEmit("无法连接播放服务")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    /** 断开界面与服务连接（不影响后台播放） */
    fun disconnect() {
        tickerJob?.cancel()
        tickerJob = null
        pendingPlay = null
        controller?.removeListener(controllerListener)
        controller?.release()
        controller = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
    }

    /** 播放指定队列中的某一首；shuffle 为 true 时随机播放模式 */
    fun playQueue(songs: List<Music>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (songs.isEmpty() || startIndex !in songs.indices) return
        queue = songs
        _state.update {
            it.copy(
                queue = songs,
                queueIndex = startIndex,
                shuffle = shuffle,
                current = songs[startIndex],
                positionMs = 0L,
                durationMs = songs[startIndex].duration,
                isPlaying = true,
            )
        }
        val c = controller
        if (c == null) {
            pendingPlay = PendingPlay(songs, startIndex, shuffle)
            connect()
            return
        }
        c.setMediaItems(songs.map { it.toMediaItem() }, startIndex, 0L)
        c.shuffleModeEnabled = shuffle
        c.prepare()
        c.play()
        repository.recordPlay(songs[startIndex].id)
        refreshState()
    }

    /** 下一首播放 */
    fun playNext(song: Music) {
        val c = controller ?: return
        if (c.mediaItemCount == 0 || queue.isEmpty()) {
            playQueue(listOf(song), 0)
            return
        }
        val curIdx = c.currentMediaItemIndex
        val existing = queue.indexOfFirst { it.id == song.id }
        if (existing == curIdx) return
        if (existing >= 0 && c.mediaItemCount == queue.size) {
            // 已在队列中：移动到当前歌曲之后
            val mutable = queue.toMutableList()
            val removed = mutable.removeAt(existing)
            val insertAt = (curIdx + if (existing < curIdx) 0 else 1).coerceIn(0, mutable.size)
            mutable.add(insertAt, removed)
            queue = mutable
            c.moveMediaItem(existing, insertAt)
            refreshState()
            return
        }
        val insertAt = (curIdx + 1).coerceIn(0, queue.size)
        c.addMediaItem(insertAt, song.toMediaItem())
        queue = queue.toMutableList().apply { add(insertAt, song) }
        refreshState()
    }

    fun addToQueueEnd(song: Music) {
        val c = controller ?: return
        c.addMediaItem(song.toMediaItem())
        queue = queue + song
        refreshState()
    }

    fun removeFromQueue(index: Int) {
        val c = controller ?: return
        if (index !in queue.indices) return
        queue = queue.toMutableList().apply { removeAt(index) }
        c.removeMediaItem(index)
        refreshState()
    }

    fun jumpToIndex(index: Int) {
        val c = controller ?: return
        if (index !in queue.indices) return
        c.seekTo(index, 0L)
        c.play()
        refreshState()
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.playWhenReady) c.pause() else c.play()
        refreshState()
    }

    fun next() {
        val c = controller ?: return
        if (c.hasNextMediaItem()) c.seekToNextMediaItem()
    }

    fun previous() {
        val c = controller ?: return
        if (c.currentPosition > RESTART_THRESHOLD_MS) {
            c.seekTo(0L)
        } else if (c.hasPreviousMediaItem()) {
            c.seekToPreviousMediaItem()
        } else {
            c.seekTo(0L)
        }
        refreshState()
    }

    fun seekTo(positionMs: Long) {
        val c = controller ?: return
        val target = positionMs.coerceAtLeast(0L)
        c.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
        refreshState()
    }

    fun cycleRepeatMode() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        refreshState()
    }

    private fun resolveCurrent(): Music? {
        val c = controller ?: return null
        val index = c.currentMediaItemIndex
        queue.getOrNull(index)?.let { return it }
        val id = c.currentMediaItem?.mediaId?.toLongOrNull() ?: return null
        return queue.firstOrNull { it.id == id }
            ?: repository.songs.value.firstOrNull { it.id == id }
    }

    /** 重新绑定界面时，根据播放服务当前的播放列表恢复队列信息 */
    private fun rebuildQueueFromController() {
        val c = controller ?: return
        val count = c.mediaItemCount
        if (count == 0) return
        val byId = repository.songs.value.associateBy { it.id }
        val restored = (0 until count).mapNotNull { i ->
            c.getMediaItemAt(i).mediaId.toLongOrNull()?.let { byId[it] }
        }
        if (restored.size == count) queue = restored
    }

    private fun refreshState() {
        val c = controller ?: return
        val index = c.currentMediaItemIndex
        val current = resolveCurrent()
        val duration = c.duration.let { if (it != C.TIME_UNSET && it > 0L) it else current?.duration ?: 0L }
        _state.update {
            it.copy(
                current = current ?: it.current,
                isPlaying = c.isPlaying,
                positionMs = c.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                queue = if (queue.isNotEmpty()) queue else it.queue,
                queueIndex = index,
                shuffle = c.shuffleModeEnabled,
                repeatMode = c.repeatMode,
            )
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                refreshState()
                delay(PROGRESS_INTERVAL_MS)
            }
        }
    }

    private fun Music.toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .build()
        )
        .build()

    companion object {
        private const val PROGRESS_INTERVAL_MS = 500L
        private const val RESTART_THRESHOLD_MS = 3_000L
    }
}
