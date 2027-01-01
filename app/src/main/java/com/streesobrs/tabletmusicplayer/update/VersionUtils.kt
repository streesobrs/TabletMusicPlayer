package com.streesobrs.tabletmusicplayer.update

/**
 * 比较两个版本名（如 "v0.0.2"、"0.1.0"、"0.1.0-beta"）。
 * 按点分段逐段做数值比较，缺失的段视为 0，忽略前缀 v 与 - 之后的后缀。
 *
 * @return 负数表示 a < b，0 表示相等，正数表示 a > b
 */
fun compareVersions(a: String, b: String): Int {
    val pa = parseVersion(a)
    val pb = parseVersion(b)
    val size = maxOf(pa.size, pb.size)
    for (i in 0 until size) {
        val va = pa.getOrElse(i) { 0 }
        val vb = pb.getOrElse(i) { 0 }
        if (va != vb) return va.compareTo(vb)
    }
    return 0
}

private fun parseVersion(raw: String): List<Int> =
    raw.trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringBefore('-')
        .split('.')
        .map { it.trim().toIntOrNull() ?: 0 }
