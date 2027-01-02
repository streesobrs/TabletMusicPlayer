package com.streesobrs.tabletmusicplayer.util

import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/** 计算文件的 SHA256（小写十六进制），用于校验下载的安装包与更新清单是否一致 */
object HashUtils {

    fun sha256Hex(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(1 shl 16)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
        return digest.digest().joinToString("") { byte ->
            val value = byte.toInt() and 0xFF
            if (value < 16) "0${value.toString(16)}" else value.toString(16)
        }
    }

    fun sha256Hex(file: File): String = file.inputStream().use { sha256Hex(it) }
}
