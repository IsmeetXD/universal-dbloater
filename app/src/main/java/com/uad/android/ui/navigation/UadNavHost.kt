package com.uad.android.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.uad.android.ui.MainViewModel
import com.uad.android.ui.UadUiState
import com.uad.android.ui.screens.DashboardScreen
import com.uad.android.ui.screens.ExplorerScreen
import com.uad.android.ui.screens.SettingsScreen
import com.uad.android.ui.screens.SnapshotsScreen

sealed class UadDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Dashboard : UadDestination("dashboard", "Home", Icons.Rounded.Dashboard)
    data object Explorer : UadDestination("explorer", "Explorer", Icons.Rounded.Apps)
    data object Snapshots : UadDestination("snapshots", "Snapshots", Icons.Rounded.History)
    data object Settings : UadDestination("settings", "Settings", Icons.Rounded.Settings)
}

private val TopDestinations = listOf(
    UadDestination.Dashboard,
    UadDestination.Explorer,
    UadDestination.Snapshots,
    UadDestination.Settings
)

@Composable
fun UadNavHost(
    viewModel: MainViewModel,
    state: UadUiState,
    onRequestShizukuPermission: () -> Unit,
    onOpenShizukuApp: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Box {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 0.dp
                ) {
                    TopDestinations.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = UadDestination.Dashboard.route,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            composable(UadDestination.Dashboard.route) {
                DashboardScreen(
                    state = state,
                    onReviewSafeBloatware = {
                        viewModel.applyQuickSafeFilter()
                        navController.navigate(UadDestination.Explorer.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onSelectVendor = viewModel::selectVendor,
                    onSafeDebloatVendor = viewModel::safeDebloatSelectedVendor,
                    onInspectPackage = viewModel::inspectPackage,
                    onExecuteSingle = viewModel::executeSingleAction,
                    onRequestShizukuPermission = onRequestShizukuPermission,
                    onOpenShizukuApp = onOpenShizukuApp,
                    onRefresh = viewModel::refreshAll
                )
            }
            composable(UadDestination.Explorer.route) {
                ExplorerScreen(
                    state = state,
                    onQueryChange = viewModel::updateQuery,
                    onSelectTier = viewModel::selectTierFilter,
                    onSelectStatus = viewModel::selectStatusFilter,
                    onSelectOrigin = viewModel::selectOriginFilter,
                    onInspectPackage = viewModel::inspectPackage,
                    onToggleSelection = viewModel::togglePackageSelection,
                    onClearSelection = viewModel::clearSelection,
                    onExecuteSingle = viewModel::executeSingleAction,
                    onExecuteBatch = viewModel::executeBatchOnSelection
                )
            }
            composable(UadDestination.Snapshots.route) {
                SnapshotsScreen(
                    state = state,
                    onCreateSnapshot = viewModel::createManualSnapshot,
                    onApplySnapshot = viewModel::restoreFromSnapshot,
                    onDeleteSnapshot = viewModel::deleteSnapshot,
                    onImportJson = viewModel::importSnapshotJson,
                    encodeSnapshotJson = viewModel::encodeSnapshotJson
                )
            }
            composable(UadDestination.Settings.route) {
                SettingsScreen(
                    state = state,
                    onToggleDynamicColor = viewModel::setDynamicColor,
                    onToggleShowUserApps = viewModel::setShowUserApps,
                    onToggleDangerZone = viewModel::setDangerZoneUnlocked,
                    onSyncLists = viewModel::syncUadLists
                )
            }
        }
    }
}
