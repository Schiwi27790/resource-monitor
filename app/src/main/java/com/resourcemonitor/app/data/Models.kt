package com.resourcemonitor.app.data

data class SystemSnapshot(
    val ramUsedBytes: Long,
    val ramTotalBytes: Long,
    val ramAvailableBytes: Long,
    val ramPercent: Int,
    val lowMemory: Boolean,
    val lowMemoryThresholdBytes: Long,
    val downBytesPerSec: Long,
    val upBytesPerSec: Long,
    val sessionRxBytes: Long,
    val sessionTxBytes: Long,
    val networkLabel: String,
    val networkOnline: Boolean,
    val batteryPercent: Int,
    val batteryStatus: String,
    val batteryHealth: String,
    val batteryCharging: Boolean,
    val batteryTempC: Float,
    val batteryVoltageMv: Int,
    val batteryCurrentMa: Int?,
    val batteryPowerW: Double?,
    val batteryChargeCounterMah: Int?,
    val storageUsedBytes: Long,
    val storageTotalBytes: Long,
    val storageFreeBytes: Long,
    val storagePercent: Int,
    val cpuPercent: Int?,
    val cpuSupported: Boolean,
    val cpuCores: Int,
    val cpuFreqsMhz: List<Int>,
    val cpuFreqMaxMhz: Int?,
    val thermalStatus: String?,
    val uptimeSeconds: Long
)

data class AppInfo(
    val packageName: String,
    val label: String,
    val uid: Int,
    val isSystem: Boolean,
    val versionName: String,
    val hasLaunchIntent: Boolean
)

data class StorageBreakdown(
    val appBytes: Long,
    val dataBytes: Long,
    val cacheBytes: Long
) {
    val totalBytes: Long get() = appBytes + dataBytes + cacheBytes
}

data class NetworkUsage(
    val rxBytes: Long,
    val txBytes: Long
) {
    val totalBytes: Long get() = rxBytes + txBytes
}

data class AppUsageInfo(
    val foregroundMsToday: Long,
    val lastUsedMs: Long
)

data class AppRow(
    val info: AppInfo,
    val foregroundMsToday: Long,
    val lastUsedMs: Long,
    val storage: StorageBreakdown?,
    val dataUsage: NetworkUsage?
)

data class LastActiveApp(
    val packageName: String,
    val label: String,
    val timestampMs: Long
)

data class ForegroundEvent(
    val packageName: String,
    val timestampMs: Long
)

data class HistoryPoint(
    val ramPercent: Int,
    val downBps: Long,
    val upBps: Long,
    val batteryTempC: Float,
    val batteryPowerW: Double?,
    val cpuPercent: Int?
)

data class MonitorUiState(
    val snapshot: SystemSnapshot? = null,
    val history: List<HistoryPoint> = emptyList(),
    val hasUsageAccess: Boolean = false,
    val apps: List<AppRow> = emptyList(),
    val appCount: Int = 0,
    val appsLoading: Boolean = true,
    val dataLoading: Boolean = false,
    val dataAvailable: Boolean? = null,
    val lastActiveApp: LastActiveApp? = null
)
