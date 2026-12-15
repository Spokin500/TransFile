package com.esp32.transfile.data

/** Bayt -> okunabilir boyut. */
fun fmtSize(b: Long): String = when {
    b < 0 -> "-"
    b < 1024L -> "$b B"
    b < 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f KB", b / 1024.0)
    b < 1024L * 1024L * 1024L -> String.format(java.util.Locale.US, "%.2f MB", b / 1048576.0)
    else -> String.format(java.util.Locale.US, "%.2f GB", b / 1073741824.0)
}

/** Saniye -> "1g 2s 3d" */
fun fmtUptime(sec: Long): String {
    var s = sec
    val d = s / 86400; s %= 86400
    val h = s / 3600; s %= 3600
    val m = s / 60; s %= 60
    return when {
        d > 0 -> "${d}g ${h}s ${m}dk"
        h > 0 -> "${h}s ${m}dk"
        m > 0 -> "${m}dk ${s}sn"
        else -> "${s}sn"
    }
}
