package com.uad.android.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.uad.android.data.model.DebloatVendor
import com.uad.android.data.model.PackageInfoModel
import com.uad.android.data.model.PackageStatus
import com.uad.android.data.model.SafetyTier
import com.uad.android.data.model.VendorSafeAppItem
import com.uad.android.data.shell.BackendType
import com.uad.android.ui.PackageBatchAction
import com.uad.android.ui.UadUiState
import com.uad.android.ui.components.ExpressiveGearIcon
import com.uad.android.ui.components.PackageDetailSheet
import com.uad.android.ui.components.SafetyBadge
import com.uad.android.ui.components.rememberSafetyVisualStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: UadUiState,
    onReviewSafeBloatware: () -> Unit,
    onSelectVendor: (DebloatVendor) -> Unit,
    onSafeDebloatVendor: () -> Unit,
    onInspectPackage: (PackageInfoModel?) -> Unit,
    onExecuteSingle: (PackageInfoModel, PackageBatchAction) -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExpressiveGearIcon(size = 30.dp)
                        Text(
                            text = "UAD Android",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HeroSummaryCard(
                    state = state,
                    onReviewSafeBloatware = onReviewSafeBloatware
                )
            }

            if (state.activeBackend == BackendType.NONE) {
                item {
                    BackendSetupCard(
                        shizukuInstalled = state.shizukuInstalled,
                        shizukuRunning = state.shizukuRunning,
                        onRequestShizukuPermission = onRequestShizukuPermission,
                        onOpenShizukuApp = onOpenShizukuApp,
                        onRecheck = onRefresh
                    )
                }
            }

            item {
                SafetyStatsGrid(state = state)
            }

            item {
                VendorSelectorCard(
                    selectedVendor = state.selectedVendor,
                    vendorApps = state.vendorSafeApps,
                    isExecuting = state.isExecutingBatch,
                    onSelectVendor = onSelectVendor,
                    onSafeDebloatVendor = onSafeDebloatVendor
                )
            }

            if (state.vendorSafeApps.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "No safe-to-remove apps listed for ${state.selectedVendor.displayName}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        )
                    }
                }
            } else {
                items(
                    items = state.vendorSafeApps,
                    key = { "${state.selectedVendor.name}:${it.packageName}" }
                ) { app ->
                    VendorSafeAppRow(
                        item = app,
                        onClick = {
                            app.installedPackage?.let { onInspectPackage(it) }
                        }
                    )
                }
            }
        }
    }

    val inspected = state.inspectedPackage
    if (inspected != null) {
        PackageDetailSheet(
            pkg = inspected,
            dangerZoneUnlocked = state.settings.dangerZoneUnlocked,
            backendAvailable = state.activeBackend != BackendType.NONE,
            onDismiss = { onInspectPackage(null) },
            onUninstall = { onExecuteSingle(it, PackageBatchAction.UNINSTALL) },
            onDisable = { onExecuteSingle(it, PackageBatchAction.DISABLE) },
            onRestoreOrEnable = { onExecuteSingle(it, PackageBatchAction.RESTORE) }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroSummaryCard(
    state: UadUiState,
    onReviewSafeBloatware: () -> Unit
) {
    val isConnected = state.activeBackend != BackendType.NONE
    val deviceName = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = deviceName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Android ${Build.VERSION.RELEASE} • API ${Build.VERSION.SDK_INT}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isConnected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isConnected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline
                                )
                        )
                        Text(
                            text = if (isConnected) state.activeBackend.displayName else "Read-Only",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (state.isLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LoadingIndicator(modifier = Modifier.size(24.dp))
                    Text(
                        text = "Scanning system packages…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "${state.stats.safeInstalledCount} Safe-to-Remove packages found on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onReviewSafeBloatware,
                enabled = !state.isLoading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Review Safe Bloatware")
                Spacer(Modifier.size(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun BackendSetupCard(
    shizukuInstalled: Boolean,
    shizukuRunning: Boolean,
    onRequestShizukuPermission: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onRecheck: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Connect Shizuku (Rootless)",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Text(
                text = when {
                    !shizukuInstalled -> "Shizuku v13.6.0 is preloaded in this app. Tap Install Shizuku to set it up offline without a PC or root."
                    !shizukuRunning -> "Start Shizuku via Wireless Debugging, then tap Recheck."
                    else -> "Shizuku is running. Grant permission to manage packages."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (shizukuRunning) {
                    Button(
                        onClick = onRequestShizukuPermission,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Authorize")
                    }
                } else {
                    Button(
                        onClick = onOpenShizukuApp,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (shizukuInstalled) "Open Shizuku" else "Install Shizuku")
                    }
                }
                FilledTonalButton(
                    onClick = onRecheck,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Recheck")
                }
            }
        }
    }
}

@Composable
private fun SafetyStatsGrid(state: UadUiState) {
    val safeStyle = rememberSafetyVisualStyle(SafetyTier.RECOMMENDED)
    val unsafeStyle = rememberSafetyVisualStyle(SafetyTier.UNSAFE)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                title = "Safe to Remove",
                value = state.stats.safeInstalledCount.toString(),
                subtitle = "Recommended",
                badgeContainer = safeStyle.container,
                badgeTint = safeStyle.accent,
                icon = safeStyle.icon,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Protected",
                value = state.stats.protectedUnsafeCount.toString(),
                subtitle = "Do Not Remove",
                badgeContainer = unsafeStyle.container,
                badgeTint = unsafeStyle.accent,
                icon = unsafeStyle.icon,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                title = "Debloated",
                value = state.stats.debloatedCount.toString(),
                subtitle = "Disabled / Removed",
                badgeContainer = MaterialTheme.colorScheme.primaryContainer,
                badgeTint = MaterialTheme.colorScheme.primary,
                icon = Icons.Rounded.CheckCircle,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Total Scanned",
                value = state.stats.totalPackagesCount.toString(),
                subtitle = "System & Listed",
                badgeContainer = MaterialTheme.colorScheme.secondaryContainer,
                badgeTint = MaterialTheme.colorScheme.secondary,
                icon = Icons.Rounded.Shield,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    badgeContainer: Color,
    badgeTint: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(badgeContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun VendorSelectorCard(
    selectedVendor: DebloatVendor,
    vendorApps: List<VendorSafeAppItem>,
    isExecuting: Boolean,
    onSelectVendor: (DebloatVendor) -> Unit,
    onSafeDebloatVendor: () -> Unit
) {
    val installedCount = vendorApps.count { it.isOnDevice }
    val enabledInstalledCount = vendorApps.count { it.installedPackage?.status == PackageStatus.ENABLED }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhoneAndroid,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Safe Debloat by Vendor",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Select a vendor to view safe-to-remove apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(DebloatVendor.entries, key = { it.name }) { vendor ->
                    FilterChip(
                        selected = vendor == selectedVendor,
                        onClick = { onSelectVendor(vendor) },
                        label = {
                            Text(
                                text = vendor.displayName,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
            }

            Text(
                text = if (installedCount > 0) {
                    "$installedCount installed on device • ${vendorApps.size} safe-to-remove for ${selectedVendor.displayName}"
                } else {
                    "${vendorApps.size} safe-to-remove apps for ${selectedVendor.displayName}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Button(
                onClick = onSafeDebloatVendor,
                enabled = enabledInstalledCount > 0 && !isExecuting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(
                    text = if (enabledInstalledCount > 0) {
                        "Safe Debloat ${selectedVendor.displayName} ($enabledInstalledCount)"
                    } else {
                        "No ${selectedVendor.displayName} Bloat on Device"
                    }
                )
            }
        }
    }
}

@Composable
private fun VendorSafeAppRow(
    item: VendorSafeAppItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (item.isOnDevice) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.appLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.size(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val statusLabel = when (item.status) {
                        PackageStatus.ENABLED -> "Installed"
                        PackageStatus.DISABLED -> "Disabled"
                        PackageStatus.UNINSTALLED -> "Uninstalled"
                        null -> null
                    }
                    if (statusLabel != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    SafetyBadge(tier = SafetyTier.RECOMMENDED, compact = true)
                }
            }

            Text(
                text = item.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
