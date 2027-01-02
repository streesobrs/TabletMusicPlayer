package com.streesobrs.tabletmusicplayer.data

import org.json.JSONObject

/** 数据备份与恢复：把收藏、最近播放、自建歌单、设置和听歌数据打包成一个 JSON 文件 */
object DataBackupManager {

    private const val APP_TAG = "TabletMusicPlayer"
    private const val BACKUP_VERSION = 1

    fun exportJson(
        repository: MusicRepository,
        settings: AppSettings,
        playStatsRepository: PlayStatsRepository,
    ): String = JSONObject().apply {
        put("app", APP_TAG)
        put("backupVersion", BACKUP_VERSION)
        put("exportedAt", System.currentTimeMillis())
        put("library", repository.exportState())
        put("settings", settings.exportSettings())
        put("stats", playStatsRepository.exportState())
    }.toString(2)

    /** 解析并恢复备份；不是本应用备份文件时返回 false */
    fun importJson(
        raw: String,
        repository: MusicRepository,
        settings: AppSettings,
        playStatsRepository: PlayStatsRepository,
    ): Boolean {
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return false
        if (root.optString("app") != APP_TAG) return false
        val library = root.optJSONObject("library")
        val settingsObj = root.optJSONObject("settings")
        val stats = root.optJSONObject("stats")
        if (library == null && settingsObj == null && stats == null) return false
        library?.let { repository.importState(it) }
        settingsObj?.let { settings.importSettings(it) }
        stats?.let { playStatsRepository.importState(it) }
        return true
    }
}
