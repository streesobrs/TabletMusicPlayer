package com.streesobrs.tabletmusicplayer.util

import java.util.Locale

/**
 * 过滤非音乐音频（通话录音、录音机、语音备忘录等），避免它们混进歌曲列表。
 * 纯 Kotlin 逻辑，便于单元测试。
 */
object AudioFilter {

    /** 录音设备常用的容器格式，基本不会用于音乐发行。 */
    private val RECORDING_MIME_TYPES = setOf(
        "audio/amr", "audio/amr-wb", "audio/amr-nb", "audio/x-amr",
        "audio/3gpp", "audio/3gpp2", "audio/qcelp",
    )

    /** 出现在相对路径分段中的录音目录关键词。 */
    private val RECORDING_DIR_KEYWORDS = listOf(
        "recording", "recordings", "recorder",
        "call rec", "callrec", "call_rec", "call-rec",
        "sound rec", "soundrec", "sound_rec", "sound-rec",
        "voice rec", "voicerec", "voice_rec", "voice-rec",
        "voicememo", "voice memo", "voice notes", "voicemail",
        "录音", "通话录", "录制", "语音备忘录", "录音机",
    )

    /** 出现在专辑名中的录音关键词（MediaStore 常把录音所在文件夹名填进 album）。 */
    private val RECORDING_ALBUM_KEYWORDS = listOf(
        "call recording", "call recordings", "recording", "recordings",
        "voice recording", "voice memo", "sound recording", "recorder",
        "录音", "通话录音", "语音备忘录",
    )

    /** 通话录音常见的「号码-时间戳」命名，如 02131084435-2606170844.m4a。 */
    private val RECORDING_NAME_REGEX = Regex("""^\d{5,}[-_]\d{6,}""")

    fun isRecording(
        relativePath: String?,
        album: String?,
        displayName: String?,
        mimeType: String?,
    ): Boolean {
        val mime = mimeType?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (mime in RECORDING_MIME_TYPES || mime.startsWith("audio/amr")) return true

        val path = relativePath.orEmpty().replace('\\', '/').lowercase(Locale.ROOT)
        if (path.isNotBlank()) {
            for (rawSegment in path.split('/')) {
                val segment = rawSegment.trim()
                if (segment.isNotEmpty() && RECORDING_DIR_KEYWORDS.any { segment.contains(it) }) {
                    return true
                }
            }
        }

        val albumName = album.orEmpty().trim().lowercase(Locale.ROOT)
        if (albumName.isNotEmpty() && RECORDING_ALBUM_KEYWORDS.any { albumName.contains(it) }) {
            return true
        }

        val fileName = displayName.orEmpty().substringBeforeLast('.').trim()
        return RECORDING_NAME_REGEX.containsMatchIn(fileName)
    }
}
