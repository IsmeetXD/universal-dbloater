package com.uad.android.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.uad.android.data.model.PackageInfoModel
import com.uad.android.data.model.PackageOrigin
import com.uad.android.data.model.PackageStatus
import com.uad.android.data.model.SafetyTier
import com.uad.android.data.shell.BackendType
import com.uad.android.ui.PackageBatchAction
import com.uad.android.ui.UadUiState
import com.uad.android.ui.components.PackageDetailSheet
import com.uad.android.ui.components.PackageRow

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExplorerScreen(
    state: UadUiState,
    onQueryChange: (String) -> Unit,
    onSelectTier: (SafetyTier?) -> Unit,
    onSelectStatus: (PackageStatus?) -> Unit,
    onSelectOrigin: (PackageOrigin?) -> Unit,
    onInspectPackage: (PackageInfoModel?) -> Unit,
    onToggleSelection: (PackageInfoModel) -> Unit,
    onClearSelection: () -> Unit,
    onExecuteSingle: (PackageInfoModel, PackageBatchAction) -> Unit,
    onExecuteBatch: (PackageBatchAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val isSelectionMode = state.selectedPackageNames.isNotEmpty()
    var pendingConfirm by remember { mutableStateOf<PendingConfirmation?>(null) }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isSelectionMode) "${state.selectedPackageNames.size} selected"
                        else "Package Explorer",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    if (isSelectionMode) {
                        IconButton(onClick = onClearSelection) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear selection")
                        }
                    } else {
                        Text(
                            text = "${state.filteredPackages.size} pkgs",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 16.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TextField(
                    value = state.filter.query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search name or package.id") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.filter.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )

                FilterChipRows(
                    selectedTier = state.filter.tier,
                    selectedStatus = state.filter.status,
                    selectedOrigin = state.filter.origin,
                    onSelectTier = onSelectTier,
                    onSelectStatus = onSelectStatus,
                    onSelectOrigin = onSelectOrigin
                )

                if (state.isLoading || state.isExecutingBatch) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LoadingIndicator(modifier = Modifier.size(44.dp))
                            Text(
                                text = if (state.isExecutingBatch) "Applying changes…" else "Loading packages…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (state.filteredPackages.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No matching packages found.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = if (isSelectionMode) 96.dp else 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = state.filteredPackages,
                            key = { it.packageName }
                        ) { pkg ->
                            PackageRow(
                                pkg = pkg,
                                isSelected = pkg.packageName in state.selectedPackageNames,
                                isSelectionMode = isSelectionMode,
                                dangerZoneUnlocked = state.settings.dangerZoneUnlocked,
                                onClick = {
                                    if (isSelectionMode) {
                                        onToggleSelection(pkg)
                                    } else {
                                        onInspectPackage(pkg)
                                    }
                                },
                                onLongClick = { onToggleSelection(pkg) }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isSelectionMode,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
            ) {
                HorizontalFloatingToolbar(
                    expanded = true,
                    colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
                    content = {
                        IconButton(
                            onClick = {
                                val selected = state.allPackages.filter {
                                    it.packageName in state.selectedPackageNames
                                }
                                pendingConfirm = PendingConfirmation(selected, PackageBatchAction.DISABLE)
                            }
                        ) {
                            Icon(Icons.Rounded.DoNotDisturbOn, contentDescription = "Disable selected")
                        }
                        IconButton(
                            onClick = {
                                val selected = state.allPackages.filter {
                                    it.packageName in state.selectedPackageNames
                                }
                                pendingConfirm = PendingConfirmation(selected, PackageBatchAction.UNINSTALL)
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Uninstall selected")
                        }
                        IconButton(
                            onClick = { onExecuteBatch(PackageBatchAction.RESTORE) }
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = "Restore selected")
                        }
                    }
                )
            }
        }
    }

    state.inspectedPackage?.let { pkg ->
        PackageDetailSheet(
            pkg = pkg,
            dangerZoneUnlocked = state.settings.dangerZoneUnlocked,
            backendAvailable = state.activeBackend != BackendType.NONE,
            onDismiss = { onInspectPackage(null) },
            onUninstall = {
                if (it.safetyTier == SafetyTier.EXPERT || it.safetyTier == SafetyTier.UNSAFE) {
                    pendingConfirm = PendingConfirmation(listOf(it), PackageBatchAction.UNINSTALL)
                } else {
                    onExecuteSingle(it, PackageBatchAction.UNINSTALL)
                }
            },
            onDisable = {
                if (it.safetyTier == SafetyTier.EXPERT || it.safetyTier == SafetyTier.UNSAFE) {
                    pendingConfirm = PendingConfirmation(listOf(it), PackageBatchAction.DISABLE)
                } else {
                    onExecuteSingle(it, PackageBatchAction.DISABLE)
                }
            },
            onRestoreOrEnable = { onExecuteSingle(it, PackageBatchAction.RESTORE) }
        )
    }

    pendingConfirm?.let { confirm ->
        val hasUnsafe = confirm.targets.any { it.safetyTier == SafetyTier.UNSAFE }
        val hasExpert = confirm.targets.any { it.safetyTier == SafetyTier.EXPERT }
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            title = {
                Text(
                    when {
                        hasUnsafe -> "Warning: Do Not Remove"
                        hasExpert -> "Confirm Risky Action"
                        else -> "${confirm.action.label} ${confirm.targets.size} package(s)?"
                    }
                )
            },
            text = {
                Text(
                    when {
                        hasUnsafe -> "Selection includes critical system packages marked Do Not Remove. Removing them can cause a bootloop."
                        hasExpert -> "Selection includes Risky (Expert) packages. Core-adjacent features may stop working."
                        else -> "This uses user-0 semantics (--user 0) and can be restored later from Snapshots or Explorer."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = if (hasUnsafe || hasExpert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    ),
                    onClick = {
                        val targets = confirm.targets
                        val action = confirm.action
                        pendingConfirm = null
                        if (targets.size == 1 && state.inspectedPackage != null) {
                            onExecuteSingle(targets.first(), action)
                        } else {
                            onExecuteBatch(action)
                        }
                    }
                ) {
                    Text(confirm.action.label)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private data class PendingConfirmation(
    val targets: List<PackageInfoModel>,
    val action: PackageBatchAction
)

@Composable
private fun FilterChipRows(
    selectedTier: SafetyTier?,
    selectedStatus: PackageStatus?,
    selectedOrigin: PackageOrigin?,
    onSelectTier: (SafetyTier?) -> Unit,
    onSelectStatus: (PackageStatus?) -> Unit,
    onSelectOrigin: (PackageOrigin?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTier == null,
                onClick = { onSelectTier(null) },
                label = { Text("All") }
            )
            SafetyTier.entries.forEach { tier ->
                FilterChip(
                    selected = selectedTier == tier,
                    onClick = { onSelectTier(tier) },
                    label = { Text(tier.badgeLabel) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PackageStatus.entries.forEach { status ->
                FilterChip(
                    selected = selectedStatus == status,
                    onClick = { onSelectStatus(status) },
                    label = { Text(status.label) }
                )
            }
            PackageOrigin.entries.forEach { origin ->
                FilterChip(
                    selected = selectedOrigin == origin,
                    onClick = { onSelectOrigin(origin) },
                    label = { Text(origin.label) }
                )
            }
        }
    }
}
