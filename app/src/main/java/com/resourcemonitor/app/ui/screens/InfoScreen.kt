package com.resourcemonitor.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.resourcemonitor.app.ui.components.BulletRow
import com.resourcemonitor.app.ui.components.GlassCard
import com.resourcemonitor.app.ui.components.Tag
import com.resourcemonitor.app.ui.theme.Amber
import com.resourcemonitor.app.ui.theme.Blue
import com.resourcemonitor.app.ui.theme.Mint
import com.resourcemonitor.app.ui.theme.TextPrimary
import com.resourcemonitor.app.ui.theme.TextSecondary

@Composable
fun InfoScreen() {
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
                    text = "Limits & privacy",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "An honest look at what Android lets a normal app measure.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            Spacer(Modifier.width(8.dp))
            Tag("v1.0", Blue)
        }

        Spacer(Modifier.height(16.dp))
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionTitle(
                icon = Icons.Rounded.CheckCircle,
                tint = Mint,
                title = "Measured live on this device"
            )
            Spacer(Modifier.height(8.dp))
            BulletRow("RAM used, available and total (Android MemoryInfo)", Mint)
            BulletRow("Download and upload speed for the whole device (TrafficStats total counters)", Mint)
            BulletRow("Battery level, status, temperature, voltage, current and estimated power draw", Mint)
            BulletRow("Internal storage used and free (StatFs)", Mint)
            BulletRow("Thermal status (Android 10+) and CPU core clocks when the device exposes them", Mint)
            BulletRow("Foreground time per app and the last active app, with Usage Access", Mint)
            BulletRow("Per-app storage and today's data usage (Wi-Fi + mobile) per UID, with Usage Access", Mint)
        }

        Spacer(Modifier.height(12.dp))
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionTitle(
                icon = Icons.Rounded.Block,
                tint = Amber,
                title = "What Android keeps private"
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "These would need root, ADB or a privileged helper such as Shizuku. Resource Monitor never invents values for them:",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(10.dp))
            RestrictionItem(
                title = "Per-app CPU usage",
                body = "Android 8+ denies /proc/stat and per-process CPU counters to normal apps."
            )
            RestrictionItem(
                title = "Per-app memory",
                body = "Process memory APIs only return the calling app's own processes."
            )
            RestrictionItem(
                title = "Per-app live network speed",
                body = "Since Android 7, per-UID TrafficStats only reports the calling app's UID. NetworkStatsManager exposes bucketed totals for other apps, not live throughput."
            )
            RestrictionItem(
                title = "Per-app battery drain",
                body = "Per-UID battery statistics require a system signature permission."
            )
        }

        Spacer(Modifier.height(12.dp))
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionTitle(
                icon = Icons.Rounded.TouchApp,
                tint = Blue,
                title = "Enable per-app metrics"
            )
            Spacer(Modifier.height(8.dp))
            StepRow("1", "Tap \"Allow Usage Access\" on the Monitor or Apps tab.")
            StepRow("2", "Find Resource Monitor in the list and turn access on.")
            StepRow("3", "Return to the app. It re-checks access every second and loads each app's foreground time, storage and data usage.")
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Device-wide stats work without any special access.",
                style = MaterialTheme.typography.labelSmall,
                color = Mint
            )
        }

        Spacer(Modifier.height(12.dp))
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionTitle(
                icon = Icons.Rounded.Shield,
                tint = Mint,
                title = "Privacy"
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "No internet permission: this app cannot upload anything. No ads, accounts, analytics or tracking. Readings stay in memory on your device and are not stored or shared.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Resource Monitor · version 1.0.0",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SectionTitle(icon: ImageVector, tint: Color, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun RestrictionItem(title: String, body: String) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        Spacer(Modifier.height(2.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
}

@Composable
private fun StepRow(number: String, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Blue.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelSmall,
                color = Blue,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.weight(1f)
        )
    }
}
