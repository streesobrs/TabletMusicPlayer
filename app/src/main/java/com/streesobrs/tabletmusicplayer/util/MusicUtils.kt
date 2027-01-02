package com.streesobrs.tabletmusicplayer.util

import android.content.ContentResolver
import android.content.ContentUris
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import com.streesobrs.tabletmusicplayer.data.model.Music
import java.util.Locale

object MusicUtils {

    private const val UNKNOWN_ARTIST = "<unknown>"
    private const val MIN_DURATION_MS = 5_000L

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0) return "00:00"
        val totalSeconds = durationMs / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatFileSize(size: Long): String {
        return when {
            size >= 1024L * 1024 * 1024 -> String.format(Locale.US, "%.1f GB", size / (1024.0 * 1024 * 1024))
            size >= 1024L * 1024 -> String.format(Locale.US, "%.1f MB", size / (1024.0 * 1024))
            size >= 1024L -> String.format(Locale.US, "%.1f KB", size / 1024.0)
            else -> "$size B"
        }
    }

    /**
     * 通过 MediaStore 查询设备上的音频文件。
     * 只读公开的媒体列，不使用已废弃的 DATA 列，兼容 Android 10+ 分区存储。
     */
    fun queryDeviceMusic(
        contentResolver: ContentResolver,
        minDurationMs: Long = MIN_DURATION_MS,
    ): List<Music> {
        val result = mutableListOf<Music>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.MIME_TYPE,
        )
        // IS_MUSIC 过滤非音乐音频；铃声/闹钟/通知/播客/有声书即使被标成音乐也排除
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND " +
            "${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND " +
            "${MediaStore.Audio.Media.IS_ALARM} = 0 AND " +
            "${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 AND " +
            "${MediaStore.Audio.Media.IS_PODCAST} = 0 AND " +
            "${MediaStore.Audio.Media.IS_AUDIOBOOK} = 0 AND " +
            "${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf(minDurationMs.coerceAtLeast(0L).toString())
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        val cursor: Cursor? = try {
            contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )
        } catch (e: SecurityException) {
            null
        }

        cursor?.use { c ->
            val idIndex = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleIndex = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistIndex = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumIndex = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdIndex = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationIndex = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val sizeIndex = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val trackIndex = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearIndex = c.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val dateAddedIndex = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val nameIndex = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val relativePathIndex = c.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            val mimeIndex = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)

            while (c.moveToNext()) {
                val id = c.getLong(idIndex)
                val rawTitle = c.getString(titleIndex)
                val rawArtist = c.getString(artistIndex)
                val rawAlbum = c.getString(albumIndex)
                val displayName = c.getString(nameIndex).orEmpty()

                val relativePath = c.getString(relativePathIndex).orEmpty()
                // 排除通话录音、录音机、语音备忘录等非音乐音频
                if (AudioFilter.isRecording(
                        relativePath = relativePath,
                        album = rawAlbum,
                        displayName = displayName,
                        mimeType = c.getString(mimeIndex),
                    )
                ) continue

                val title = rawTitle?.takeIf { it.isNotBlank() } ?: displayName.substringBeforeLast('.')
                val artist = rawArtist?.takeIf { it.isNotBlank() && it != UNKNOWN_ARTIST } ?: "未知歌手"
                val album = rawAlbum?.takeIf { it.isNotBlank() && it != UNKNOWN_ARTIST } ?: "未知专辑"

                result.add(
                    Music(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        albumId = c.getLong(albumIdIndex),
                        duration = c.getLong(durationIndex),
                        size = c.getLong(sizeIndex),
                        trackNumber = c.getInt(trackIndex),
                        year = c.getInt(yearIndex),
                        dateAdded = c.getLong(dateAddedIndex),
                        format = displayName.substringAfterLast('.', "").uppercase(Locale.US),
                        uri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id
                        ).toString(),
                        relativePath = relativePath,
                    )
                )
            }
        }
        return result
    }

    fun albumArtUri(albumId: Long): Uri =
        ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
}
