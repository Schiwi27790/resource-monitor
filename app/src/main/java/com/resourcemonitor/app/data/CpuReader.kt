package com.resourcemonitor.app.data

import java.io.File
import kotlin.math.roundToInt

/**
 * Reads device-wide CPU load from /proc/stat when the OS allows it, plus per-core
 * clock speeds from sysfs when those files are exposed. Everything is best-effort:
 * Android 8+ normally denies /proc/stat to non-system apps, in which case
 * [readCpuPercent] reports that it is unsupported instead of guessing.
 */
class CpuReader {

    private var cpuStatSupported: Boolean? = null
    private var prevTotal: Long = 0L
    private var prevIdle: Long = 0L
    private var hasSample: Boolean = false
    private val coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
    private val maxFreqKhz = LongArray(coreCount) { 0L }
    private var freqSupported: Boolean? = null

    fun readCpuPercent(): Pair<Boolean, Int?> {
        if (cpuStatSupported == false) return false to null
        val ticks = readProcStat()
        if (ticks == null) {
            cpuStatSupported = false
            return false to null
        }
        cpuStatSupported = true
        val (total, idle) = ticks
        if (!hasSample) {
            prevTotal = total
            prevIdle = idle
            hasSample = true
            return true to null
        }
        val deltaTotal = total - prevTotal
        val deltaIdle = idle - prevIdle
        prevTotal = total
        prevIdle = idle
        if (deltaTotal <= 0L) return true to null
        val percent = (((deltaTotal - deltaIdle).toDouble() / deltaTotal) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)
        return true to percent
    }

    private fun readProcStat(): Pair<Long, Long>? {
        return runCatching {
            val line = File("/proc/stat").bufferedReader().use { it.readLine() } ?: return null
            if (!line.startsWith("cpu ")) return null
            val parts = line.trim().split(Regex("\\s+"))
            val values = parts.drop(1).mapNotNull { it.toLongOrNull() }
            if (values.size < 4) return null
            val idle = values[3] + (values.getOrNull(4) ?: 0L)
            // user, nice, system, idle, iowait, irq, softirq, steal (guest is already in user)
            val total = values.take(8).sum()
            total to idle
        }.getOrNull()
    }

    fun readFrequenciesMhz(): List<Int> {
        if (freqSupported == false) return emptyList()
        val result = ArrayList<Int>(coreCount)
        for (i in 0 until coreCount) {
            val currentKhz = readFreqKhz("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq") ?: continue
            if (maxFreqKhz[i] == 0L) {
                maxFreqKhz[i] = readFreqKhz("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq")
                    ?: currentKhz
            }
            result.add((currentKhz / 1000L).toInt())
        }
        if (result.isEmpty()) {
            freqSupported = false
            return emptyList()
        }
        freqSupported = true
        return result
    }

    fun maxFrequencyMhz(): Int? {
        val max = maxFreqKhz.maxOrNull()?.takeIf { it > 0L } ?: return null
        return (max / 1000L).toInt()
    }

    private fun readFreqKhz(path: String): Long? {
        return runCatching { File(path).readText().trim().toLong() }
            .getOrNull()
            ?.takeIf { it > 0L }
    }
}
