package com.resourcemonitor.app.data

import java.util.Locale
import kotlin.math.abs

fun formatBytes(bytes: Long): String {
    val value = bytes.coerceAtLeast(0L).toDouble()
    return when {
        value >= 1024.0 * 1024.0 * 1024.0 -> String.format(Locale.US, "%.2f GB", value / (1024.0 * 1024.0 * 1024.0))
        value >= 1024.0 * 1024.0 -> String.format(Locale.US, "%.1f MB", value / (1024.0 * 1024.0))
        value >= 1024.0 -> String.format(Locale.US, "%.0f KB", value / 1024.0)
        else -> "${value.toLong()} B"
    }
}

fun formatSpeed(bps: Long): String {
    val value = bps.coerceAtLeast(0L).toDouble()
    return when {
        value >= 1024.0 * 1024.0 -> String.format(Locale.US, "%.1f MB/s", value / (1024.0 * 1024.0))
        value >= 1024.0 -> String.format(Locale.US, "%.0f KB/s", value / 1024.0)
        else -> "${value.toLong()} B/s"
    }
}

/** Splits a speed into a compact number and unit, for large dashboard figures. */
fun splitSpeed(bps: Long): Pair<String, String> {
    val value = bps.coerceAtLeast(0L).toDouble()
    return when {
        value >= 1024.0 * 1024.0 -> String.format(Locale.US, "%.1f", value / (1024.0 * 1024.0)) to "MB/s"
        value >= 1024.0 -> String.format(Locale.US, "%.0f", value / 1024.0) to "KB/s"
        else -> value.toLong().toString() to "B/s"
    }
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    if (totalSeconds <= 0L) return "0m"
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0L -> "${hours}h ${minutes}m"
        minutes > 0L -> "${minutes}m"
        else -> "${seconds}s"
    }
}

fun formatRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (timestampMs <= 0L) return "never"
    val diff = (nowMs - timestampMs).coerceAtLeast(0L)
    return when {
        diff < 5_000L -> "just now"
        diff < 60_000L -> "${diff / 1000L}s ago"
        diff < 3_600_000L -> "${diff / 60_000L}m ago"
        diff < 86_400_000L -> "${diff / 3_600_000L}h ago"
        else -> "${diff / 86_400_000L}d ago"
    }
}

fun formatSignedCurrentMilliAmp(currentMa: Int): String = "${if (currentMa > 0) "+" else ""}${currentMa} mA"

fun formatGhz(mhz: Int): String = String.format(Locale.US, "%.2f GHz", mhz / 1000.0)

fun formatPower(watts: Double): String = String.format(Locale.US, "%.2f W", abs(watts))
