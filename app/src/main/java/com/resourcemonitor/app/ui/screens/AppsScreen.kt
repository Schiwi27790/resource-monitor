package com.resourcemonitor.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.resourcemonitor.app.data.AppRow
import com.resourcemonitor.app.data.MonitorUiState
import com.resourcemonitor.app.data.PermissionUtils
import com.resourcemonitor.app.data.formatBytes
import com.resourcemonitor.app.data.formatDuration
import com.resourcemonitor.app.data.formatRelativeTime
import com.resourcemonitor.app.ui.components.AppIcon
import com.resourcemonitor.app.ui.components.DataRow
import com.resourcemonitor.app.ui.components.GhostButton
import com.resourcemonitor.app.ui.components.GlassCard
import com.resourcemonitor.app.ui.components.PillButton
import com.resourcemonitor.app.ui.components.Tag
import com.resourcemonitor.app.ui.components.UsageAccessCard
import com.resourcemonitor.app.ui.theme.Blue
import com.resourcemonitor.app.ui.theme.CardDark
import com.resourcemonitor.app.ui.theme.Mint
import com.resourcemonitor.app.ui.theme.Purple
import com.resourcemonitor.app.ui.theme.StrokeDark
import com.resourcemonitor.app.ui.theme.TextPrimary
import com.resourcemonitor.app.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(
    state: MonitorUiState,
    onGrantUsageAccess: () -> Unit
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("all") }
    var selectedPackage by rememberSaveable { mutableStateOf<String?>(null) }

    val systemCount = state.apps.count { it.info.isSystem }
    val userCount = state.apps.size - systemCount
    val usedCount = state.apps.count { it.foregroundMsToday > 0L }

    val filtered = remember(state.apps, query, filter) {
        val q = query.trim()
        state.apps.filter { row ->
            val matchesFilter = when (filter) {
                "system" -> row.info.isSystem
                "user" -> !row.info.isSystem
                "used" -> row.foregroundMsToday > 0L
                else -> true
            }
            matchesFilter && (q.isBlank() ||
                row.info.label.contains(q, ignoreCase = true) ||
                row.info.packageName.contains(q, ignoreCase = true))
        }
    }

    val selected = selectedPackage?.let { pkg ->
        state.apps.firstOrNull { it.info.packageName == pkg }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "All apps",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Every installed app, including system apps.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            if (state.appCount > 0) {
                Spacer(Modifier.width(10.dp))
                Tag("${state.appCount} apps", Blue)
            }
        }

        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search apps or package", color = TextSecondary) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CardDark,
                unfocusedContainerColor = CardDark,
                focusedBorderColor = Mint.copy(alpha = 0.7f),
                unfocusedBorderColor = StrokeDark,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = Mint,
                focusedPlaceholderColor = TextSecondary,
                unfocusedPlaceholderColor = TextSecondary
            )
        )

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterPill("All · ${state.appCount}", filter == "all") { filter = "all" }
            FilterPill("System · $systemCount", filter == "system") { filter = "system" }
            FilterPill("User · $userCount", filter == "user") { filter = "user" }
            FilterPill("Used today · $usedCount", filter == "used") { filter = "used" }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = when {
                state.appsLoading -> "Loading installed apps…"
                !state.hasUsageAccess -> "${filtered.size} shown · grant Usage Access for app metrics"
                state.dataLoading && state.dataAvailable == null -> "Loading today's data usage…"
                state.dataAvailable == false -> "Data usage unavailable on this device"
                else -> "Live foreground time · ${filtered.size} shown"
            },
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(8.dp))

        if (state.appsLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Mint)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!state.hasUsageAccess) {
                    item(key = "usage_access") {
                        UsageAccessCard(onGrant = onGrantUsageAccess, compact = true)
                    }
                }
                items(filtered, key = { it.info.packageName }) { row ->
                    AppCard(
                        row = row,
                        hasUsageAccess = state.hasUsageAccess,
                        onClick = { selectedPackage = row.info.packageName }
                    )
                }
                if (filtered.isEmpty()) {
                    item(key = "empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No apps match this view.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
                if (state.hasUsageAccess) {
                    item(key = "footnote") {
                        Text(
                            text = "Foreground time comes from Android Usage Access. Data usage is today's Wi-Fi + mobile total from Android's buckets. Per-app CPU, RAM and live speed are restricted by Android and are not shown.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }

    if (selected != null) {
        AppDetailSheet(
            row = selected,
            hasUsageAccess = state.hasUsageAccess,
            onDismiss = { selectedPackage = null },
            onOpenApp = { PermissionUtils.launchApp(context, selected.info.packageName) },
            onAppInfo = { PermissionUtils.openAppInfo(context, selected.info.packageName) }
        )
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) Mint.copy(alpha = 0.16f) else CardDark)
            .border(1.dp, if (selected) Mint.copy(alpha = 0.5f) else StrokeDark, shape)
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Mint else TextSecondary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun AppCard(
    row: AppRow,
    hasUsageAccess: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardDark)
            .border(1.dp, StrokeDark.copy(alpha = 0.85f), shape)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(packageName = row.info.packageName, label = row.info.label, size = 42.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = row.info.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (row.info.isSystem) {
                    Spacer(Modifier.width(6.dp))
                    Tag("SYSTEM", Purple)
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = row.info.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(5.dp))
            if (hasUsageAccess) {
                val details = buildString {
                    if (row.foregroundMsToday <= 0L) append("Not used today")
                    row.dataUsage?.let { data ->
                        if (isNotEmpty()) append(" · ")
                        append("Data ${formatBytes(data.totalBytes)}")
                    }
                    row.storage?.let { storage ->
                        if (isNotEmpty()) append(" · ")
                        append("Storage ${formatBytes(storage.totalBytes)}")
                    }
                }
                Text(
                    text = details.ifEmpty { "No activity recorded" },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = "Grant Usage Access for app metrics",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (row.foregroundMsToday > 0L) {
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatDuration(row.foregroundMsToday),
                    style = MaterialTheme.typography.labelLarge,
                    color = Mint,
                    fontWeight = FontWeight.SemiBold
                )
                Text("today", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppDetailSheet(
    row: AppRow,
    hasUsageAccess: Boolean,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit,
    onAppInfo: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = StrokeDark) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(packageName = row.info.packageName, label = row.info.label, size = 54.dp)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.info.label,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = row.info.packageName,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Tag(
                            text = if (row.info.isSystem) "System" else "User",
                            color = if (row.info.isSystem) Purple else Blue
                        )
                        Tag("UID ${row.info.uid}", TextSecondary)
                        if (row.info.versionName.isNotBlank()) {
                            Tag("v${row.info.versionName}", Mint)
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            GlassCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                DataRow(
                    label = "Foreground today",
                    value = formatDuration(row.foregroundMsToday),
                    valueColor = if (row.foregroundMsToday > 0L) Mint else TextSecondary
                )
                Spacer(Modifier.height(6.dp))
                DataRow(
                    label = "Last used",
                    value = formatRelativeTime(row.lastUsedMs)
                )
            }

            Spacer(Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                Text("Today's data usage", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(Modifier.height(8.dp))
                if (row.dataUsage != null) {
                    DataRow("Downloaded", formatBytes(row.dataUsage.rxBytes), Mint)
                    Spacer(Modifier.height(4.dp))
                    DataRow("Uploaded", formatBytes(row.dataUsage.txBytes), Blue)
                    Spacer(Modifier.height(4.dp))
                    DataRow("Total", formatBytes(row.dataUsage.totalBytes))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Shared by apps using UID ${row.info.uid}. Android reports bucketed daily totals, not live speeds.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                } else {
                    Text(
                        text = if (hasUsageAccess) {
                            "Data usage isn't available for this app or device."
                        } else {
                            "Grant Usage Access to read app data usage."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                Text("Storage", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(Modifier.height(8.dp))
                if (row.storage != null) {
                    DataRow("Total", formatBytes(row.storage.totalBytes))
                    Spacer(Modifier.height(4.dp))
                    DataRow("App (APK)", formatBytes(row.storage.appBytes))
                    Spacer(Modifier.height(4.dp))
                    DataRow("Data", formatBytes(row.storage.dataBytes))
                    Spacer(Modifier.height(4.dp))
                    DataRow("Cache", formatBytes(row.storage.cacheBytes))
                } else {
                    Text(
                        text = if (hasUsageAccess) {
                            "Storage breakdown isn't available for this app."
                        } else {
                            "Grant Usage Access to read per-app storage."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            if (!hasUsageAccess) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Per-app CPU, RAM and realtime network speed are not exposed by Android to third-party apps, even with Usage Access.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (row.info.hasLaunchIntent) {
                    PillButton(
                        text = "Open app",
                        onClick = onOpenApp,
                        modifier = Modifier.weight(1f),
                        color = Mint
                    )
                }
                GhostButton(
                    text = "App info",
                    onClick = onAppInfo,
                    modifier = Modifier.weight(1f),
                    accent = Blue
                )
            }
        }
    }
}
