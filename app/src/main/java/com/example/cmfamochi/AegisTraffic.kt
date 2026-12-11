package com.example.cmfamochi

/**
 * The core packs upload (high 32 bits) and download (low 32 bits) into one `Traffic`
 * Long, and each half stores a 30-bit magnitude plus a 2-bit unit selector. Reading the
 * packed value as a plain byte count is what produced absurd totals like "4194309 TB".
 */
internal fun decodeTrafficHalf(value: Long): Long {
    val unit = (value ushr 30) and 0x3
    val magnitude = value and 0x3FFFFFFFL
    return when (unit) {
        0L -> magnitude
        1L -> magnitude shl 10
        2L -> magnitude shl 20
        else -> magnitude shl 30
    }
}

internal fun trafficUploadBytes(packed: Long): Long =
    decodeTrafficHalf((packed ushr 32) and 0xFFFFFFFFL)

internal fun trafficDownloadBytes(packed: Long): Long =
    decodeTrafficHalf(packed and 0xFFFFFFFFL)

internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val gb = bytes.toDouble() / 1024 / 1024 / 1024
    if (gb >= 1) return "%.2f GB".format(gb)
    val mb = bytes.toDouble() / 1024 / 1024
    if (mb >= 1) return "%.1f MB".format(mb)
    val kb = bytes.toDouble() / 1024
    if (kb >= 1) return "%.1f KB".format(kb)
    return "$bytes B"
}

/** Session total of upload plus download. */
internal fun formatTraffic(packed: Long): String {
    if (packed == 0L) return "0 B"
    return formatBytes(trafficUploadBytes(packed) + trafficDownloadBytes(packed))
}

/** Live transfer rate, in bytes per second. */
internal fun formatRate(bytesPerSecond: Long): String =
    formatBytes(bytesPerSecond).let { if (it == "0 B") "0 B/s" else "$it/s" }
