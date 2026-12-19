package com.resourcemonitor.app.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.resourcemonitor.app.data.AppInfo
import com.resourcemonitor.app.data.AppMetricsReader
import com.resourcemonitor.app.data.AppRow
import com.resourcemonitor.app.data.AppUsageInfo
import com.resourcemonitor.app.data.ForegroundEvent
import com.resourcemonitor.app.data.HistoryPoint
import com.resourcemonitor.app.data.LastActiveApp
import com.resourcemonitor.app.data.MonitorUiState
import com.resourcemonitor.app.data.NetworkUsage
import com.resourcemonitor.app.data.PermissionUtils
import com.resourcemonitor.app.data.StorageBreakdown
import com.resourcemonitor.app.data.SystemMetricsReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MonitorViewModel(app: Application) : AndroidViewModel(app) {

    private val appContext = app.applicationContext
    private val systemReader = SystemMetricsReader(appContext)
    private val appMetricsReader = AppMetricsReader(appContext)

    private val _state = MutableStateFlow(MonitorUiState())
    val state: StateFlow<MonitorUiState> = _state.asStateFlow()

    private var tickerJob: Job? = null
    private var appsJob: Job? = null
    private var usageJob: Job? = null
    private var storageJob: Job? = null
    private var dataJob: Job? = null

    private var hasLoadedApps = false
    private var lastKnownAccess = false
    private var lastUsageRefreshMs = 0L
    private var lastStorageAttemptMs = 0L
    private var lastDataRefreshMs = 0L
    private var lastForegroundQueryMs = 0L

    private val history = ArrayDeque<HistoryPoint>()
    private var appInfos: List<AppInfo> = emptyList()
    private var appLabels: Map<String, String> = emptyMap()
    private var usageToday: Map<String, AppUsageInfo> = emptyMap()
    private var storageMap: Map<String, StorageBreakdown>? = null
    private var dataMap: Map<Int, NetworkUsage>? = null
    private var lastActiveApp: LastActiveApp? = null

    /** Starts/stops the 1-second live ticker as the UI moves between resumed and paused. */
    fun setMonitoring(active: Boolean) {
        if (active) {
            if (!hasLoadedApps && appsJob?.isActive != true) loadApps()
            if (tickerJob?.isActive != true) {
                tickerJob = viewModelScope.launch { tickerLoop() }
            }
        } else {
            tickerJob?.cancel()
            tickerJob = null
        }
    }

    private suspend fun tickerLoop() {
        var tick = 0
        while (currentCoroutineContext().isActive) {
            val started = SystemClock.elapsedRealtime()
            tickOnce(tick)
            tick++
            val spent = SystemClock.elapsedRealtime() - started
            delay((1000L - spent).coerceAtLeast(120L))
        }
    }

    private suspend fun tickOnce(tick: Int) {
        val nowMs = System.currentTimeMillis()
        val hasAccess = PermissionUtils.hasUsageAccess(appContext)
        val snapshot = withContext(Dispatchers.IO) { systemReader.snapshot() }

        var activeApp = lastActiveApp
        if (hasAccess) {
            val gap = nowMs - lastForegroundQueryMs
            val fromMs = when {
                lastForegroundQueryMs == 0L -> nowMs - 60_000L
                gap > 6 * 60 * 60 * 1000L -> nowMs - 60_000L
                gap < 0L -> nowMs
                else -> lastForegroundQueryMs
            }
            lastForegroundQueryMs = nowMs
            val events: List<ForegroundEvent> = withContext(Dispatchers.IO) {
                appMetricsReader.pollForegroundEvents(fromMs, nowMs + 1L)
            }
            val latestOther = events.lastOrNull { it.packageName != appContext.packageName }
            if (latestOther != null) {
                activeApp = LastActiveApp(
                    packageName = latestOther.packageName,
                    label = appLabels[latestOther.packageName] ?: latestOther.packageName,
                    timestampMs = latestOther.timestampMs
                )
            }
        } else {
            lastForegroundQueryMs = 0L
            activeApp = null
        }
        lastActiveApp = activeApp

        history.addLast(
            HistoryPoint(
                ramPercent = snapshot.ramPercent,
                downBps = snapshot.downBytesPerSec,
                upBps = snapshot.upBytesPerSec,
                batteryTempC = snapshot.batteryTempC,
                batteryPowerW = snapshot.batteryPowerW,
                cpuPercent = snapshot.cpuPercent
            )
        )
        while (history.size > MAX_HISTORY) history.removeFirst()
        val historySnapshot = history.toList()

        val accessChanged = hasAccess != lastKnownAccess
        if (accessChanged) {
            lastKnownAccess = hasAccess
            lastUsageRefreshMs = 0L
            lastStorageAttemptMs = 0L
            lastDataRefreshMs = 0L
            if (!hasAccess) {
                usageToday = emptyMap()
                storageMap = null
                dataMap = null
            }
        }

        _state.update { current ->
            current.copy(
                snapshot = snapshot,
                history = historySnapshot,
                hasUsageAccess = hasAccess,
                lastActiveApp = activeApp,
                apps = if (accessChanged) buildRows() else current.apps,
                appCount = appInfos.size,
                appsLoading = current.appsLoading && !hasLoadedApps,
                dataAvailable = when {
                    !hasAccess -> null
                    accessChanged -> null
                    else -> current.dataAvailable
                }
            )
        }

        if (!hasAccess) return

        if (lastUsageRefreshMs == 0L || nowMs - lastUsageRefreshMs >= USAGE_REFRESH_MS) {
            refreshUsage(nowMs)
        }
        if (hasLoadedApps && storageMap == null && storageJob?.isActive != true &&
            (lastStorageAttemptMs == 0L || nowMs - lastStorageAttemptMs >= STORAGE_RETRY_MS)
        ) {
            refreshStorage(nowMs)
        }
        if (lastDataRefreshMs == 0L || nowMs - lastDataRefreshMs >= DATA_REFRESH_MS) {
            refreshDataUsage(nowMs)
        }
    }

    private fun loadApps() {
        if (appsJob?.isActive == true) return
        appsJob = viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) { appMetricsReader.loadInstalledApps() }
            appInfos = apps
            appLabels = apps.associate { it.packageName to it.label }
            hasLoadedApps = true
            lastActiveApp = lastActiveApp?.let { active ->
                active.copy(label = appLabels[active.packageName] ?: active.label)
            }
            _state.update { current ->
                current.copy(
                    apps = buildRows(),
                    appCount = appInfos.size,
                    appsLoading = false,
                    lastActiveApp = lastActiveApp
                )
            }
        }
    }

    private fun refreshUsage(nowMs: Long) {
        lastUsageRefreshMs = nowMs
        if (usageJob?.isActive == true) return
        usageJob = viewModelScope.launch {
            val usage = withContext(Dispatchers.IO) { appMetricsReader.loadUsageToday() }
            if (!lastKnownAccess) return@launch
            usageToday = usage
            _state.update { it.copy(apps = buildRows()) }
        }
    }

    private fun refreshStorage(nowMs: Long) {
        lastStorageAttemptMs = nowMs
        if (storageJob?.isActive == true) return
        val apps = appInfos
        if (apps.isEmpty()) return
        storageJob = viewModelScope.launch {
            val storage = withContext(Dispatchers.IO) { appMetricsReader.loadStorage(apps) }
            if (!lastKnownAccess) return@launch
            storageMap = storage
            _state.update { it.copy(apps = buildRows()) }
        }
    }

    private fun refreshDataUsage(nowMs: Long) {
        lastDataRefreshMs = nowMs
        if (dataJob?.isActive == true) return
        dataJob = viewModelScope.launch {
            _state.update { it.copy(dataLoading = true) }
            val data = withContext(Dispatchers.IO) { appMetricsReader.loadTodayNetworkUsage() }
            if (!lastKnownAccess) {
                _state.update { it.copy(dataLoading = false) }
                return@launch
            }
            if (data != null) dataMap = data
            _state.update { current ->
                current.copy(
                    apps = buildRows(),
                    dataLoading = false,
                    dataAvailable = dataMap != null
                )
            }
        }
    }

    private fun buildRows(): List<AppRow> {
        val rows = appInfos.map { info ->
            val usage = usageToday[info.packageName]
            AppRow(
                info = info,
                foregroundMsToday = usage?.foregroundMsToday ?: 0L,
                lastUsedMs = usage?.lastUsedMs ?: 0L,
                storage = storageMap?.get(info.packageName),
                dataUsage = dataMap?.get(info.uid)
            )
        }
        return rows.sortedWith(
            compareByDescending<AppRow> { it.foregroundMsToday }
                .thenByDescending { it.lastUsedMs }
                .thenByDescending { it.dataUsage?.totalBytes ?: -1L }
                .thenByDescending { it.storage?.totalBytes ?: -1L }
                .thenBy { it.info.label.lowercase() }
        )
    }

    private companion object {
        const val MAX_HISTORY = 60
        const val USAGE_REFRESH_MS = 15_000L
        const val STORAGE_RETRY_MS = 10_000L
        const val DATA_REFRESH_MS = 60_000L
    }
}
