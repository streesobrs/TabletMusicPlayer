package com.streesobrs.tabletmusicplayer.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.streesobrs.tabletmusicplayer.data.model.Music
import com.streesobrs.tabletmusicplayer.util.MusicUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** 歌单（本地保存，收藏与最近播放作为内置列表单独维护） */
data class Playlist(
    val id: String,
    val name: String,
    val songIds: List<Long>,
    val createdAt: Long = System.currentTimeMillis(),
)

/** 按专辑聚合的视图模型 */
data class AlbumGroup(
    val albumId: Long,
    val name: String,
    val artist: String,
    val songs: List<Music>,
) {
    val coverSong: Music get() = songs.first()
    val key: String get() = "$albumId|$name"
}

/** 按歌手聚合的视图模型 */
data class ArtistGroup(
    val name: String,
    val songs: List<Music>,
) {
    val albumCount: Int get() = songs.map { it.albumId to it.album }.distinct().size
    val coverSong: Music get() = songs.first()
}

/**
 * 音乐库仓库：扫描设备音频、维护收藏 / 最近播放 / 歌单，并派生出专辑、歌手分组。
 */
class MusicRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _songs = MutableStateFlow<List<Music>>(emptyList())
    val songs: StateFlow<List<Music>> = _songs.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _favorites = MutableStateFlow(readLongSet(KEY_FAVORITES))
    val favorites: StateFlow<Set<Long>> = _favorites.asStateFlow()

    private val _recentIds = MutableStateFlow(readLongList(KEY_RECENT))
    val recentIds: StateFlow<List<Long>> = _recentIds.asStateFlow()

    private val _playlists = MutableStateFlow(readPlaylists())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    /** 最近播放的歌曲，按播放时间倒序，只保留仍在音乐库中的条目 */
    val recentSongs: StateFlow<List<Music>> =
        combine(_songs, _recentIds) { songs, ids ->
            val byId = songs.associateBy { it.id }
            ids.mapNotNull { byId[it] }
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val favoriteSongs: StateFlow<List<Music>> =
        combine(_songs, _favorites) { songs, favs -> songs.filter { it.id in favs } }
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    /** 专辑列表，按专辑名排序 */
    val albums: StateFlow<List<AlbumGroup>> =
        combine(_songs) { arr ->
            val list = arr[0].groupBy { it.albumId to it.album }.map { (key, list) ->
                val sorted = list.sortedWith(compareBy({ it.trackNumber.takeIf { t -> t > 0 } ?: Int.MAX_VALUE }, { it.title.lowercase() }))
                val albumArtists = sorted.map { it.artist }.distinct()
                AlbumGroup(
                    albumId = key.first,
                    name = key.second,
                    artist = if (albumArtists.size <= 1) albumArtists.firstOrNull() ?: "未知歌手"
                    else "${albumArtists.first()} 等 ${albumArtists.size} 位歌手",
                    songs = sorted,
                )
            }.sortedBy { it.name.lowercase() }
            list
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    /** 歌手列表，按歌曲数量倒序 */
    val artists: StateFlow<List<ArtistGroup>> =
        combine(_songs) { arr ->
            arr[0].groupBy { it.artist }.map { (name, list) ->
                ArtistGroup(name, list.sortedBy { it.title.lowercase() })
            }.sortedWith(compareByDescending<ArtistGroup> { it.songs.size }.thenBy { it.name.lowercase() })
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun hasAudioPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    /** 重新扫描设备音乐库（异步，结果通过 songs 流推送） */
    fun refresh() {
        if (_isLoading.value) return
        _isLoading.value = true
        scope.launch {
            try {
                val scanned = withContext(Dispatchers.IO) {
                    if (hasAudioPermission()) MusicUtils.queryDeviceMusic(context.contentResolver) else emptyList()
                }
                _songs.value = scanned
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ---------- 收藏 ----------

    fun toggleFavorite(songId: Long) {
        _favorites.update { current -> if (songId in current) current - songId else current + songId }
        prefs.edit()
            .putStringSet(KEY_FAVORITES, _favorites.value.map { it.toString() }.toSet())
            .apply()
    }

    // ---------- 最近播放 ----------

    fun recordPlay(songId: Long) {
        _recentIds.update { current -> (listOf(songId) + current.filter { it != songId }).take(MAX_RECENT) }
        prefs.edit().putString(KEY_RECENT, _recentIds.value.joinToString(",")).apply()
    }

    fun clearRecent() {
        _recentIds.value = emptyList()
        prefs.edit().remove(KEY_RECENT).apply()
    }

    // ---------- 歌单 ----------

    fun createPlaylist(name: String): Playlist {
        val clean = name.trim().ifBlank { "未命名歌单" }
        val playlist = Playlist(id = UUID.randomUUID().toString(), name = clean, songIds = emptyList())
        _playlists.update { it + playlist }
        persistPlaylists()
        return playlist
    }

    fun renamePlaylist(id: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        _playlists.update { list -> list.map { if (it.id == id) it.copy(name = clean) else it } }
        persistPlaylists()
    }

    fun deletePlaylist(id: String) {
        _playlists.update { list -> list.filterNot { it.id == id } }
        persistPlaylists()
    }

    fun addToPlaylist(playlistId: String, songId: Long) {
        _playlists.update { list ->
            list.map { pl ->
                if (pl.id == playlistId && songId !in pl.songIds) pl.copy(songIds = pl.songIds + songId) else pl
            }
        }
        persistPlaylists()
    }

    fun removeFromPlaylist(playlistId: String, songId: Long) {
        _playlists.update { list ->
            list.map { pl -> if (pl.id == playlistId) pl.copy(songIds = pl.songIds - songId) else pl }
        }
        persistPlaylists()
    }

    fun songsOfPlaylist(playlist: Playlist): List<Music> {
        val byId = _songs.value.associateBy { it.id }
        return playlist.songIds.mapNotNull { byId[it] }
    }

    // ---------- 持久化 ----------

    private fun readLongSet(key: String): Set<Long> =
        prefs.getStringSet(key, null)?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()

    private fun readLongList(key: String): List<Long> =
        prefs.getString(key, null)?.split(',')?.mapNotNull { it.trim().toLongOrNull() } ?: emptyList()

    private fun readPlaylists(): List<Playlist> {
        val raw = prefs.getString(KEY_PLAYLISTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val ids = o.optJSONArray("songIds") ?: JSONArray()
                Playlist(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    songIds = (0 until ids.length()).mapNotNull { idx -> ids.optLong(idx).takeIf { it != 0L } },
                    createdAt = o.optLong("createdAt", 0L),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persistPlaylists() {
        val arr = JSONArray()
        _playlists.value.forEach { pl ->
            arr.put(
                JSONObject().apply {
                    put("id", pl.id)
                    put("name", pl.name)
                    put("createdAt", pl.createdAt)
                    put("songIds", JSONArray(pl.songIds))
                }
            )
        }
        prefs.edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "music_library_prefs"
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_RECENT = "recent_ids"
        private const val KEY_PLAYLISTS = "playlists"
        private const val MAX_RECENT = 20
    }
}
