package com.resourcemonitor.app.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Collects device-wide resource readings. Everything here comes from public Android
 * APIs (plus optional /proc/stat + cpufreq reads that are allowed on some devices).
 */
class SystemMetricsReader(context: Context) {

    private val appContext = context.applicationContext
    private val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val connectivityManager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val batteryManager = appContext.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    private val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val cpuReader = CpuReader()

    private var prevRxBytes: Long = -1L
    private var prevTxBytes: Long = -1L
    private var prevTimeNs: Long = -1L
    private var sessionStartRxBytes: Long? = null
    private var sessionStartTxBytes: Long? = null

    fun snapshot(): SystemSnapshot {
        val nowNs = System.nanoTime()

        // RAM
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        val ramTotal = memInfo.totalMem.coerceAtLeast(0L)
        val ramAvailable = memInfo.availMem.coerceIn(0L, ramTotal)
        val ramUsed = (ramTotal - ramAvailable).coerceAtLeast(0L)
        val ramPercent = if (ramTotal > 0L) {
            ((ramUsed.toDouble() / ramTotal) * 100.0).roundToInt().coerceIn(0, 100)
        } else 0

        // Network speed from boot counters
        val totalRx = runCatching { TrafficStats.getTotalRxBytes() }.getOrDefault(-1L)
        val totalTx = runCatching { TrafficStats.getTotalTxBytes() }.getOrDefault(-1L)
        val rxOk = totalRx >= 0L
        val txOk = totalTx >= 0L

        var downBps = 0L
        var upBps = 0L
        if (prevTimeNs > 0L && (rxOk || txOk)) {
            val dtSeconds = (nowNs - prevTimeNs) / 1_000_000_000.0
            if (dtSeconds > 0.05) {
                if (rxOk && prevRxBytes >= 0L) {
                    downBps = ((totalRx - prevRxBytes) / dtSeconds).toLong().coerceAtLeast(0L)
                }
                if (txOk && prevTxBytes >= 0L) {
                    upBps = ((totalTx - prevTxBytes) / dtSeconds).toLong().coerceAtLeast(0L)
                }
            }
        }
        if (rxOk) {
            if (sessionStartRxBytes == null) sessionStartRxBytes = totalRx
            prevRxBytes = totalRx
        }
        if (txOk) {
            if (sessionStartTxBytes == null) sessionStartTxBytes = totalTx
            prevTxBytes = totalTx
        }
        if (rxOk || txOk) prevTimeNs = nowNs

        val sessionRx = if (rxOk && sessionStartRxBytes != null) {
            (totalRx - sessionStartRxBytes!!).coerceAtLeast(0L)
        } else 0L
        val sessionTx = if (txOk && sessionStartTxBytes != null) {
            (totalTx - sessionStartTxBytes!!).coerceAtLeast(0L)
        } else 0L

        val (networkLabel, networkOnline) = readNetworkState()

        // Battery
        val batteryIntent = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPercent = if (level >= 0 && scale > 0) {
            ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
        } else 0
        val statusCode = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = statusCode == BatteryManager.BATTERY_STATUS_CHARGING ||
            statusCode == BatteryManager.BATTERY_STATUS_FULL
        val healthCode = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1) ?: -1
        val health = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheating"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }
        val pluggedCode = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val plugged = when (pluggedCode) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC adapter"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> "Not plugged"
        }
        val statusLabel = when (statusCode) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging · $plugged"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
            else -> "Unknown"
        }
        val batteryTempC = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0

        // BatteryManager returns microamps for BATTERY_PROPERTY_CURRENT_NOW.
        val currentRaw = runCatching {
            batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        }.getOrDefault(Int.MIN_VALUE)
        val currentMa: Int? = if (currentRaw == Int.MIN_VALUE || currentRaw == 0) {
            null
        } else {
            currentRaw / 1000
        }
        val powerW: Double? = if (currentMa != null && voltageMv > 0) {
            (voltageMv / 1000.0) * (abs(currentMa) / 1000.0)
        } else null

        val chargeCounterRaw = runCatching {
            batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        }.getOrDefault(Int.MIN_VALUE)
        val chargeCounterMah: Int? = if (chargeCounterRaw == Int.MIN_VALUE || chargeCounterRaw <= 0) {
            null
        } else {
            chargeCounterRaw / 1000
        }

        // Internal storage
        val statFs = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val storageTotal = statFs?.let { it.blockSizeLong * it.blockCountLong } ?: 0L
        val storageFree = statFs?.let { it.blockSizeLong * it.availableBlocksLong } ?: 0L
        val storageUsed = (storageTotal - storageFree).coerceAtLeast(0L)
        val storagePercent = if (storageTotal > 0L) {
            ((storageUsed.toDouble() / storageTotal) * 100.0).roundToInt().coerceIn(0, 100)
        } else 0

        // CPU + thermal
        val (cpuSupported, cpuPercent) = cpuReader.readCpuPercent()
        val cpuFreqs = cpuReader.readFrequenciesMhz()
        val cpuFreqMax = cpuReader.maxFrequencyMhz()
        val thermal = readThermalStatus()

        return SystemSnapshot(
            ramUsedBytes = ramUsed,
            ramTotalBytes = ramTotal,
            ramAvailableBytes = ramAvailable,
            ramPercent = ramPercent,
            lowMemory = memInfo.lowMemory,
            lowMemoryThresholdBytes = memInfo.threshold.coerceAtLeast(0L),
            downBytesPerSec = downBps,
            upBytesPerSec = upBps,
            sessionRxBytes = sessionRx,
            sessionTxBytes = sessionTx,
            networkLabel = networkLabel,
            networkOnline = networkOnline,
            batteryPercent = batteryPercent,
            batteryStatus = statusLabel,
            batteryHealth = health,
            batteryCharging = charging,
            batteryTempC = batteryTempC,
            batteryVoltageMv = voltageMv,
            batteryCurrentMa = currentMa,
            batteryPowerW = powerW,
            batteryChargeCounterMah = chargeCounterMah,
            storageUsedBytes = storageUsed,
            storageTotalBytes = storageTotal,
            storageFreeBytes = storageFree,
            storagePercent = storagePercent,
            cpuPercent = cpuPercent,
            cpuSupported = cpuSupported,
            cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            cpuFreqsMhz = cpuFreqs,
            cpuFreqMaxMhz = cpuFreqMax,
            thermalStatus = thermal,
            uptimeSeconds = SystemClock.elapsedRealtime() / 1000L
        )
    }

    private fun readNetworkState(): Pair<String, Boolean> {
        return runCatching {
            val network = connectivityManager.activeNetwork ?: return "Offline" to false
            val caps = connectivityManager.getNetworkCapabilities(network) ?: return "Offline" to false
            val online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val label = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth"
                else -> "Other"
            }
            if (online) label to true else "No internet" to false
        }.getOrDefault("Offline" to false)
    }

    private fun readThermalStatus(): String? {
        if (Build.VERSION.SDK_INT < 29) return null
        return runCatching {
            when (powerManager.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Normal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
                else -> "Unknown"
            }
        }.getOrNull()
    }
}
