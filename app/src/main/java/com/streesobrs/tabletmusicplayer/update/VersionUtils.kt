package com.streesobrs.tabletmusicplayer.update

/**
 * 比较两个版本名（如 "v0.0.2"、"0.1.0"、"0.1.0-beta"、"0.0.1-debug.12"）。
 *
 * 规则（兼容 SemVer 的常用子集）：
 * 1. 忽略前缀 v/V，先按点分段对主版本号做数值比较，缺失段视为 0；
 * 2. 主版本号相同时，不带后缀的正式版 > 带后缀的预发布版（0.0.1 > 0.0.1-debug.12）；
 * 3. 都带后缀时，把 '-' 后面的后缀按 '.' 分段比较：纯数字按数值比较，数字段小于文本段，
 *    文本段按字典序比较，前面的段相同而段数更多者更大（debug.10 > debug.9）。
 *
 * @return 负数表示 a < b，0 表示相等，正数表示 a > b
 */
fun compareVersions(a: String, b: String): Int {
    val pa = parseVersion(a)
    val pb = parseVersion(b)
    val mainCmp = compareNumberLists(pa.main, pb.main)
    if (mainCmp != 0) return mainCmp
    return when {
        pa.pre == null && pb.pre == null -> 0
        pa.pre == null -> 1
        pb.pre == null -> -1
        else -> comparePreRelease(pa.pre, pb.pre)
    }
}

/** 只比较主版本号（忽略 '-' 之后的后缀），用于判断两个包是否属于同一个发布版本。 */
fun compareMainVersions(a: String, b: String): Int =
    compareNumberLists(parseVersion(a).main, parseVersion(b).main)

/**
 * 按更新渠道从测试版 / 正式版两个候选中选出应推送的版本：
 * - 正式版渠道只看正式版；
 * - 测试版渠道按版本顺序取更高的一个（`0.0.3 > 0.0.3-debug.2`，
 *   `0.0.4-debug.1 > 0.0.3`），与发布顺序
 *   `0.0.2 → 0.0.3-debug.1 → 0.0.3-debug.2 → 0.0.3 → 0.0.4-debug.1` 保持一致；
 * - 同一主版本下（如正式版 `0.0.4` 与测试版 `0.0.4-debug.2`），以实际发布时间更晚者为准，
 *   避免正式版先发布、之后又推送同主版本测试版时被误判为“正式版更新”。
 */
fun pickUpdateCandidate(
    channel: UpdateChannel,
    debug: UpdateInfo?,
    release: UpdateInfo?,
): UpdateInfo? = when (channel) {
    UpdateChannel.RELEASE -> release
    UpdateChannel.DEBUG -> when {
        debug == null -> release
        release == null -> debug
        else -> pickNewerForDebugChannel(debug, release)
    }
}

private fun pickNewerForDebugChannel(debug: UpdateInfo, release: UpdateInfo): UpdateInfo {
    val mainCmp = compareMainVersions(release.versionName, debug.versionName)
    if (mainCmp != 0) return if (mainCmp > 0) release else debug
    val debugAt = parsePublishedAt(debug.publishedAt)
    val releaseAt = parsePublishedAt(release.publishedAt)
    if (debugAt != null && releaseAt != null && debugAt > releaseAt) return debug
    return release
}

/** 解析 ISO-8601 发布时间（如 2027-01-02T08:35:29Z）；无法解析或为空时返回 null。 */
fun parsePublishedAt(raw: String): Long? {
    val text = raw.trim()
    if (text.isEmpty()) return null
    return runCatching { java.time.Instant.parse(text).toEpochMilli() }.getOrNull()
}

private data class ParsedVersion(val main: List<Int>, val pre: List<String>?)

private fun parseVersion(raw: String): ParsedVersion {
    val trimmed = raw.trim().removePrefix("v").removePrefix("V")
    val mainPart = trimmed.substringBefore('-')
    val prePart = trimmed.substringAfter('-', "").trim()
    val main = mainPart.split('.').map { it.trim().toIntOrNull() ?: 0 }
    val pre = prePart.split('.')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .takeIf { it.isNotEmpty() }
    return ParsedVersion(main, pre)
}

private fun compareNumberLists(a: List<Int>, b: List<Int>): Int {
    val size = maxOf(a.size, b.size)
    for (i in 0 until size) {
        val va = a.getOrElse(i) { 0 }
        val vb = b.getOrElse(i) { 0 }
        if (va != vb) return va.compareTo(vb)
    }
    return 0
}

private fun comparePreRelease(a: List<String>, b: List<String>): Int {
    val size = minOf(a.size, b.size)
    for (i in 0 until size) {
        val cmp = comparePreIdentifier(a[i], b[i])
        if (cmp != 0) return cmp
    }
    return a.size.compareTo(b.size)
}

private fun comparePreIdentifier(a: String, b: String): Int {
    val na = a.toIntOrNull()
    val nb = b.toIntOrNull()
    return when {
        na != null && nb != null -> na.compareTo(nb)
        na != null -> -1 // 数字标识符优先级低于文本标识符
        nb != null -> 1
        else -> a.compareTo(b)
    }
}
