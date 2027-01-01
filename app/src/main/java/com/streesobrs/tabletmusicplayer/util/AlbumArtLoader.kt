package com.streesobrs.tabletmusicplayer.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

/**
 * 专辑封面加载器：内存 LRU 缓存 + 去重（同一专辑不重复解码）。
 * 优先使用 MediaStore 提供的缩略图，失败时退回读取音频内嵌封面。
 */
object AlbumArtLoader {

    private val cache = LruCache<Long, ImageBitmap>(60)
    private val missing: MutableSet<Long> = Collections.newSetFromMap(ConcurrentHashMap())

    fun peek(albumId: Long): ImageBitmap? = if (albumId > 0) cache.get(albumId) else null

    suspend fun load(context: Context, albumId: Long, songUri: String, maxSizePx: Int = 400): ImageBitmap? {
        if (albumId <= 0 || songUri.isBlank()) return null
        cache.get(albumId)?.let { return it }
        if (albumId in missing) return null
        return withContext(Dispatchers.IO) {
            cache.get(albumId)?.let { return@withContext it }
            if (albumId in missing) return@withContext null
            val bitmap = decode(context, songUri, maxSizePx)
            if (bitmap != null) {
                val image = bitmap.asImageBitmap()
                cache.put(albumId, image)
                image
            } else {
                missing.add(albumId)
                null
            }
        }
    }

    private fun decode(context: Context, songUri: String, maxSizePx: Int): Bitmap? {
        val resolver = context.contentResolver
        val uri = Uri.parse(songUri)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val thumb = runCatching {
                resolver.loadThumbnail(uri, Size(maxSizePx, maxSizePx), null)
            }.getOrNull()
            if (thumb != null) return thumb
        }
        return runCatching {
            val afd = resolver.openAssetFileDescriptor(uri, "r") ?: return@runCatching null
            afd.use { fd ->
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                    val bytes = retriever.embeddedPicture
                    if (bytes != null) BitmapFactory.decodeByteArray(bytes, 0, bytes.size) else null
                } finally {
                    runCatching { retriever.release() }
                }
            }
        }.getOrNull()
    }
}
