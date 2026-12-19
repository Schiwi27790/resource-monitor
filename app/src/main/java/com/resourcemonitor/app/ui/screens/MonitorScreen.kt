package com.resourcemonitor.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resourcemonitor.app.data.MonitorUiState
import com.resourcemonitor.app.data.SystemSnapshot
import com.resourcemonitor.app.data.formatBytes
import com.resourcemonitor.app.data.formatDuration
import com.resourcemonitor.app.data.formatGhz
import com.resourcemonitor.app.data.formatPower
import com.resourcemonitor.app.data.formatRelativeTime
import com.resourcemonitor.app.data.splitSpeed
import com.resourcemonitor.app.ui.components.AppIcon
import com.resourcemonitor.app.ui.components.DualSparkline
import com.resourcemonitor.app.ui.components.GlassCard
import com.resourcemonitor.app.ui.components.LiveTag
import com.resourcemonitor.app.ui.components.MetricRing
import com.resourcemonitor.app.ui.components.Sparkline
import com.resourcemonitor.app.ui.components.Tag
import com.resourcemonitor.app.ui.components.ThinBar
import com.resourcemonitor.app.ui.components.UsageAccessCard
import com.resourcemonitor.app.ui.theme.Amber
import com.resourcemonitor.app.ui.theme.Blue
import com.resourcemonitor.app.ui.theme.CardRaised
import com.resourcemonitor.app.ui.theme.Green
import com.resourcemonitor.app.ui.theme.Mint
import com.resourcemonitor.app.ui.theme.Purple
import com.resourcemonitor.app.ui.theme.Red
import com.resourcemonitor.app.ui.theme.StrokeDark
import com.resourcemonitor.app.ui.theme.TextPrimary
import com.resourcemonitor.app.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun MonitorScreen(
    state: MonitorUiState,
    onGrantUsageAccess: () -> Unit
) {
    val snapshot = state.snapshot
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Resource Monitor",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Live device activity, refreshed every second.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            Spacer(Modifier.width(10.dp))
            LiveTag()
        }

        if (!state.hasUsageAccess) {
            Spacer(Modifier.height(16.dp))
            UsageAccessCard(onGrant = onGrantUsageAccess)
        }

        if (snapshot == null) {
            Spacer(Modifier.height(40.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 60.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = Mint)
                Spacer(Modifier.height(14.dp))
                Text("Reading system stats…", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            return@Column
        }

        Spacer(Modifier.height(16.dp))
        NetworkCard(state = state, snapshot = snapshot)
        Spacer(Modifier.height(12.dp))
        MemoryCard(state = state, snapshot = snapshot)
        Spacer(Modifier.height(12.dp))
        BatteryCard(snapshot = snapshot)
        Spacer(Modifier.height(12.dp))
        ComputeCard(snapshot = snapshot)
        Spacer(Modifier.height(12.dp))
        StorageCard(snapshot = snapshot)
        if (state.hasUsageAccess) {
            Spacer(Modifier.height(12.dp))
            ActiveTodayCard(state = state)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun NetworkCard(state: MonitorUiState, snapshot: SystemSnapshot) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Network", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (snapshot.networkOnline) Mint else Red)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = snapshot.networkLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (snapshot.networkOnline) Mint else Red
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            SpeedColumn(
                label = "Download",
                bps = snapshot.downBytesPerSec,
                color = Mint,
                sessionBytes = snapshot.sessionRxBytes,
                icon = Icons.Rounded.ArrowDownward,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(14.dp))
            SpeedColumn(
                label = "Upload",
                bps = snapshot.upBytesPerSec,
                color = Blue,
                sessionBytes = snapshot.sessionTxBytes,
                icon = Icons.Rounded.ArrowUpward,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(14.dp))
        DualSparkline(
            first = state.history.map { it.downBps.toFloat() },
            second = state.history.map { it.upBps.toFloat() },
            firstColor = Mint,
            secondColor = Blue,
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Download · last 60s", style = MaterialTheme.typography.labelSmall, color = Mint)
            Text("Upload", style = MaterialTheme.typography.labelSmall, color = Blue)
        }
    }
}

@Composable
private fun SpeedColumn(
    label: String,
    bps: Long,
    color: Color,
    sessionBytes: Long,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val (number, unit) = splitSpeed(bps)
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        }
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = number,
                style = MaterialTheme.typography.headlineMedium,
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                lineHeight = 32.sp
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = unit,
                style = MaterialTheme.typography.labelMedium,
                color = color.copy(alpha = 0.8f),
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Session ${formatBytes(sessionBytes)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun MemoryCard(state: MonitorUiState, snapshot: SystemSnapshot) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MetricRing(
                percent = snapshot.ramPercent,
                color = Purple,
                size = 100.dp,
                stroke = 10.dp
            ) {
                Text(
                    text = "${snapshot.ramPercent}%",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text("RAM", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Memory", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    if (snapshot.lowMemory) {
                        Tag("Low memory", Red)
                    } else {
                        Tag("${formatBytes(snapshot.ramAvailableBytes)} free", Mint)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${formatBytes(snapshot.ramUsedBytes)} used of ${formatBytes(snapshot.ramTotalBytes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                Sparkline(
                    values = state.history.map { it.ramPercent.toFloat() },
                    color = Purple,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    fixedMax = 100f,
                    showGrid = false
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Last 60 seconds · Android MemoryInfo",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun BatteryCard(snapshot: SystemSnapshot) {
    val batteryColor = when {
        snapshot.batteryPercent <= 15 -> Red
        snapshot.batteryPercent <= 30 -> Amber
        else -> Green
    }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MetricRing(
                percent = snapshot.batteryPercent,
                color = batteryColor,
                size = 100.dp,
                stroke = 10.dp
            ) {
                Text(
                    text = "${snapshot.batteryPercent}%",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text("battery", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Battery", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Tag(
                        text = if (snapshot.batteryCharging) "Charging" else "On battery",
                        color = if (snapshot.batteryCharging) Mint else Blue
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = snapshot.batteryStatus,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                if (snapshot.batteryPowerW != null) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatPower(snapshot.batteryPowerW),
                            style = MaterialTheme.typography.titleLarge,
                            color = Amber,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "estimated draw",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Power draw unavailable",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            BatteryStat(
                label = "Temperature",
                value = String.format(Locale.US, "%.1f °C", snapshot.batteryTempC),
                valueColor = if (snapshot.batteryTempC >= 40f) Red else TextPrimary,
                modifier = Modifier.weight(1f)
            )
            BatteryStat(
                label = "Voltage",
                value = String.format(Locale.US, "%.2f V", snapshot.batteryVoltageMv / 1000.0),
                valueColor = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            BatteryStat(
                label = "Current",
                value = snapshot.batteryCurrentMa?.let { "${abs(it)} mA" } ?: "—",
                valueColor = TextPrimary,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(StrokeDark)
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Health: ${snapshot.batteryHealth}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = "Charge counter: ${snapshot.batteryChargeCounterMah?.let { "$it mAh" } ?: "—"}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun BatteryStat(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(Modifier.height(3.dp))
        Text(value, style = MaterialTheme.typography.labelLarge, color = valueColor, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ComputeCard(snapshot: SystemSnapshot) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("CPU & thermal", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            ThermalTag(snapshot.thermalStatus, snapshot.cpuCores)
        }
        Spacer(Modifier.height(12.dp))
        if (snapshot.cpuSupported) {
            if (snapshot.cpuPercent != null) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${snapshot.cpuPercent}%",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Mint,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "total CPU load · live",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                ThinBar(percent = snapshot.cpuPercent, color = Mint)
            } else {
                Text("Measuring CPU load…", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardRaised)
                    .padding(12.dp)
            ) {
                Text(
                    text = "Live CPU load is hidden by Android",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Android 8+ blocks /proc/stat for normal apps, so per-second CPU % needs root or a privileged shell (ADB/Shizuku). Thermal data and clocks below are still real.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        val freqs = snapshot.cpuFreqsMhz
        if (freqs.isNotEmpty()) {
            val maxFreq = (snapshot.cpuFreqMaxMhz ?: freqs.maxOrNull() ?: 1).coerceAtLeast(1)
            val average = freqs.average().roundToInt()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Core clocks", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Text(
                    text = buildString {
                        append("${snapshot.cpuCores} cores · avg ${formatGhz(average)}")
                        snapshot.cpuFreqMaxMhz?.let { append(" · max ${formatGhz(it)}") }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                freqs.forEach { freq ->
                    val fraction = (freq.toFloat() / maxFreq).coerceIn(0.08f, 1f)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(fraction)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Blue, Blue.copy(alpha = 0.45f))
                                )
                            )
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("CPU cores", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Text("${snapshot.cpuCores}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Live core clocks aren't exposed on this device.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun ThermalTag(thermalStatus: String?, cores: Int) {
    val (text, color) = when (thermalStatus) {
        "Normal" -> "Thermal: Normal" to Green
        "Light" -> "Thermal: Light" to Mint
        "Moderate" -> "Thermal: Moderate" to Amber
        "Severe", "Critical", "Emergency", "Shutdown" -> "Thermal: $thermalStatus" to Red
        null -> "$cores cores" to Blue
        else -> "Thermal: $thermalStatus" to Blue
    }
    Tag(text = text, color = color)
}

@Composable
private fun StorageCard(snapshot: SystemSnapshot) {
    val barColor = when {
        snapshot.storagePercent >= 90 -> Red
        snapshot.storagePercent >= 75 -> Amber
        else -> Blue
    }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Storage", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(
                text = "${snapshot.storagePercent}% used",
                style = MaterialTheme.typography.labelLarge,
                color = barColor
            )
        }
        Spacer(Modifier.height(12.dp))
        ThinBar(percent = snapshot.storagePercent, color = barColor)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${formatBytes(snapshot.storageUsedBytes)} used",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Text(
                text = "${formatBytes(snapshot.storageFreeBytes)} free of ${formatBytes(snapshot.storageTotalBytes)}",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun ActiveTodayCard(state: MonitorUiState) {
    val ownPackage = androidx.compose.ui.platform.LocalContext.current.packageName
    val activeApps = state.apps
        .filter { it.foregroundMsToday > 0L && it.info.packageName != ownPackage }
        .take(5)
    val lastActive = state.lastActiveApp

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Most active today", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text("screen time", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
        if (lastActive != null) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(packageName = lastActive.packageName, label = lastActive.label, size = 28.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Last app before Monitor: ${lastActive.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = formatRelativeTime(lastActive.timestampMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        if (activeApps.isEmpty()) {
            Text(
                text = "No other app screen time recorded today yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        } else {
            val maxMs = activeApps.maxOf { it.foregroundMsToday }.coerceAtLeast(1L)
            activeApps.forEachIndexed { index, app ->
                if (index > 0) Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(packageName = app.info.packageName, label = app.info.label, size = 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = app.info.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = formatDuration(app.foregroundMsToday),
                                style = MaterialTheme.typography.labelLarge,
                                color = Mint,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        ThinBar(
                            percent = ((app.foregroundMsToday.toDouble() / maxMs) * 100.0).roundToInt(),
                            color = if (app.info.isSystem) Purple else Blue,
                            height = 5.dp
                        )
                    }
                }
            }
        }
    }
}
