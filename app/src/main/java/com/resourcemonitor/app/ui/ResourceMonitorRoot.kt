package com.resourcemonitor.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.resourcemonitor.app.data.PermissionUtils
import com.resourcemonitor.app.ui.screens.AppsScreen
import com.resourcemonitor.app.ui.screens.InfoScreen
import com.resourcemonitor.app.ui.screens.MonitorScreen
import com.resourcemonitor.app.ui.theme.CardRaised
import com.resourcemonitor.app.ui.theme.Mint
import com.resourcemonitor.app.ui.theme.SurfaceDark
import com.resourcemonitor.app.ui.theme.TextSecondary

private data class NavTab(
    val id: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun ResourceMonitorRoot() {
    val viewModel: MonitorViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableStateOf("monitor") }

    LifecycleResumeEffect(Unit) {
        viewModel.setMonitoring(true)
        onPauseOrDispose { viewModel.setMonitoring(false) }
    }

    val tabs = listOf(
        NavTab("monitor", "Monitor", Icons.Rounded.Speed),
        NavTab("apps", "All apps", Icons.Rounded.Apps),
        NavTab("info", "Limits", Icons.Rounded.Info)
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceDark,
                tonalElevation = 0.dp
            ) {
                tabs.forEach { tab ->
                    val selected = selectedTab == tab.id
                    NavigationBarItem(
                        selected = selected,
                        onClick = { selectedTab = tab.id },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Mint,
                            selectedTextColor = Mint,
                            indicatorColor = CardRaised,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                "apps" -> AppsScreen(
                    state = state,
                    onGrantUsageAccess = { PermissionUtils.openUsageAccessSettings(context) }
                )
                "info" -> InfoScreen()
                else -> MonitorScreen(
                    state = state,
                    onGrantUsageAccess = { PermissionUtils.openUsageAccessSettings(context) }
                )
            }
        }
    }
}
