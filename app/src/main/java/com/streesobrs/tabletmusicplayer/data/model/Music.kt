package com.streesobrs.tabletmusicplayer.data.model

/**
 * 歌曲数据模型，字段来自 MediaStore 扫描结果。
 * 播放地址统一使用 content://media/external/audio/media/<id>，不依赖已废弃的 DATA 路径列。
 */
data class Music(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val duration: Long,
    val size: Long,
    val trackNumber: Int,
    val year: Int,
    val dateAdded: Long,
    val format: String,
    val uri: String,
    val relativePath: String = "",
)
