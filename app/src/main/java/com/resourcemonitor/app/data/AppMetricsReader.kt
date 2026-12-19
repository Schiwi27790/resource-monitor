package com.resourcemonitor.app.data

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import android.os.Process
import android.os.storage.StorageManager
import android.os.UserHandle
import java.util.Calendar

/**
 * Reads the per-app information that Android exposes to an app with Usage Access:
 * installed packages (user + system), foreground time, per-package storage and
 * per-UID network usage buckets. CPU/RAM per app are not available here by design.
 */
class AppMetricsReader(context: Context) {

    private val appContext = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager
    private val storageStatsManager: StorageStatsManager? = runCatching {
        appContext.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
    }.getOrNull()
    private val networkStatsManager: NetworkStatsManager? = runCatching {
        appContext.getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager
    }.getOrNull()
    private val usageStatsManager: UsageStatsManager? = runCatching {
        appContext.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    }.getOrNull()

    fun loadInstalledApps(): List<AppInfo> {
        val installed = runCatching {
            packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
        }.getOrDefault(emptyList())
        return installed.map { appInfo ->
            val label = runCatching { appInfo.loadLabel(packageManager).toString() }
                .getOrDefault(appInfo.packageName)
                .ifBlank { appInfo.packageName }
            val version = runCatching {
                packageManager.getPackageInfo(appInfo.packageName, 0).versionName ?: ""
            }.getOrDefault("")
            val isSystem = (appInfo.flags and (
                ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
                )) != 0
            val hasLaunch = runCatching {
                packageManager.getLaunchIntentForPackage(appInfo.packageName) != null
            }.getOrDefault(false)
            AppInfo(
                packageName = appInfo.packageName,
                label = label,
                uid = appInfo.uid,
                isSystem = isSystem,
                versionName = version,
                hasLaunchIntent = hasLaunch
            )
        }.sortedBy { it.label.lowercase() }
    }

    fun loadUsageToday(): Map<String, AppUsageInfo> {
        val usm = usageStatsManager ?: return emptyMap()
        val now = System.currentTimeMillis()
        val start = startOfDayMillis()
        val stats = runCatching { usm.queryAndAggregateUsageStats(start, now) }.getOrNull() ?: return emptyMap()
        val result = HashMap<String, AppUsageInfo>()
        stats.forEach { (packageName, usage) ->
            val foreground = usage.totalTimeInForeground.coerceAtLeast(0L)
            val lastUsed = runCatching { usage.lastTimeUsed }.getOrDefault(0L)
            if (foreground > 0L || lastUsed > 0L) {
                result[packageName] = AppUsageInfo(foreground, lastUsed)
            }
        }
        return result
    }

    /**
     * Returns foreground (resumed) events in [beginMs, endMs]. Safe to call without
     * Usage Access: returns an empty list if the OS rejects the query.
     */
    fun pollForegroundEvents(beginMs: Long, endMs: Long): List<ForegroundEvent> {
        val usm = usageStatsManager ?: return emptyList()
        if (endMs <= beginMs) return emptyList()
        val events = runCatching { usm.queryEvents(beginMs, endMs) }.getOrNull() ?: return emptyList()
        val resumedType = if (Build.VERSION.SDK_INT >= 29) {
            UsageEvents.Event.ACTIVITY_RESUMED
        } else {
            @Suppress("DEPRECATION")
            UsageEvents.Event.MOVE_TO_FOREGROUND
        }
        val result = ArrayList<ForegroundEvent>()
        val event = UsageEvents.Event()
        runCatching {
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == resumedType) {
                    result.add(ForegroundEvent(event.packageName, event.timeStamp))
                }
            }
        }
        return result
    }

    /**
     * Per-package storage (APK + data + cache). Returns null entries for packages the
     * OS refuses to describe. Requires Usage Access to return anything useful.
     */
    fun loadStorage(apps: List<AppInfo>): Map<String, StorageBreakdown> {
        val ssm = storageStatsManager ?: return emptyMap()
        val user: UserHandle = Process.myUserHandle()
        val result = HashMap<String, StorageBreakdown>(apps.size)
        for (app in apps) {
            val breakdown = runCatching {
                val stats = ssm.queryStatsForPackage(StorageManager.UUID_DEFAULT, app.packageName, user)
                StorageBreakdown(
                    appBytes = stats.appBytes.coerceAtLeast(0L),
                    dataBytes = stats.dataBytes.coerceAtLeast(0L),
                    cacheBytes = stats.cacheBytes.coerceAtLeast(0L)
                )
            }.getOrNull()
            if (breakdown != null && breakdown.totalBytes > 0L) {
                result[app.packageName] = breakdown
            }
        }
        return result
    }

    /**
     * Today's network usage per UID across Wi-Fi and mobile, from Android's bucketed
     * NetworkStatsManager. This is a daily total, not a realtime speed.
     * Returns null when the queries fail (for example without Usage Access).
     */
    fun loadTodayNetworkUsage(): Map<Int, NetworkUsage>? {
        val nsm = networkStatsManager ?: return null
        val start = startOfDayMillis()
        val end = System.currentTimeMillis()
        val totals = HashMap<Int, LongArray>()
        var anySuccess = false
        val types = intArrayOf(ConnectivityManager.TYPE_WIFI, ConnectivityManager.TYPE_MOBILE)
        for (type in types) {
            val stats = runCatching {
                nsm.querySummary(type, null, start, end)
            }.getOrNull() ?: continue
            anySuccess = true
            try {
                val bucket = NetworkStats.Bucket()
                while (stats.hasNextBucket()) {
                    if (stats.getNextBucket(bucket)) {
                        val entry = totals.getOrPut(bucket.uid) { LongArray(2) }
                        entry[0] += bucket.rxBytes
                        entry[1] += bucket.txBytes
                    }
                }
            } catch (_: Throwable) {
                // Ignore a malformed bucket stream and keep whatever was read.
            } finally {
                runCatching { stats.close() }
            }
        }
        if (!anySuccess) return null
        return totals.mapValues { (_, v) -> NetworkUsage(v[0], v[1]) }
    }

    private fun startOfDayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
