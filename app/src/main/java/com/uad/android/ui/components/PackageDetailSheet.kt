package com.uad.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.uad.android.data.model.CoreSystemGuard
import com.uad.android.data.model.PackageInfoModel
import com.uad.android.data.model.PackageStatus
import com.uad.android.data.model.SafetyTier

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PackageDetailSheet(
    pkg: PackageInfoModel,
    dangerZoneUnlocked: Boolean,
    backendAvailable: Boolean,
    onDismiss: () -> Unit,
    onUninstall: (PackageInfoModel) -> Unit,
    onDisable: (PackageInfoModel) -> Unit,
    onRestoreOrEnable: (PackageInfoModel) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val visualStyle = rememberSafetyVisualStyle(pkg.safetyTier)
    val isHardProtected = CoreSystemGuard.isHardProtected(pkg.packageName)
    val isUnsafeLocked = isHardProtected || (pkg.safetyTier == SafetyTier.UNSAFE && !dangerZoneUnlocked)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pkg.appLabel,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = pkg.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SafetyBadge(tier = pkg.safetyTier)
            }

            // Safety Verdict Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = visualStyle.container
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = visualStyle.icon,
                        contentDescription = null,
                        tint = visualStyle.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = pkg.safetyTier.verdictMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = visualStyle.onContainer
                    )
                }
            }

            // Description
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Description",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = pkg.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Dependencies / Needed By
            val dependencies = pkg.uadEntry?.dependencies.orEmpty()
            val neededBy = pkg.uadEntry?.neededBy.orEmpty()
            if (dependencies.isNotEmpty() || neededBy.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (dependencies.isNotEmpty()) {
                        Text(
                            text = "Dependencies",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            dependencies.forEach { dep ->
                                AssistChip(onClick = {}, label = { Text(dep, style = MaterialTheme.typography.labelSmall) })
                            }
                        }
                    }
                    if (neededBy.isNotEmpty()) {
                        Text(
                            text = "Needed By",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            neededBy.forEach { req ->
                                AssistChip(onClick = {}, label = { Text(req, style = MaterialTheme.typography.labelSmall) })
                            }
                        }
                    }
                }
            }

            if (isUnsafeLocked) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = if (isHardProtected) {
                                "Critical system component — permanently protected to prevent bootloops or errors."
                            } else {
                                "Locked for safety. Enable Danger Zone in Settings to modify Do Not Remove packages."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (pkg.status == PackageStatus.ENABLED) {
                    FilledTonalButton(
                        onClick = { onDisable(pkg) },
                        enabled = backendAvailable && !isUnsafeLocked,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.DoNotDisturbOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Disable")
                    }
                    Button(
                        onClick = { onUninstall(pkg) },
                        enabled = backendAvailable && !isUnsafeLocked,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (pkg.safetyTier == SafetyTier.UNSAFE || pkg.safetyTier == SafetyTier.EXPERT) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Uninstall")
                    }
                } else {
                    OutlinedButton(
                        onClick = { onRestoreOrEnable(pkg) },
                        enabled = backendAvailable,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (pkg.status == PackageStatus.DISABLED) "Enable Package" else "Restore (User 0)")
                    }
                }
            }

            if (pkg.safetyTier == SafetyTier.RECOMMENDED && pkg.status == PackageStatus.ENABLED && !isHardProtected) {
                Text(
                    text = "Safe & reversible: runs in user-0 mode without modifying the system partition. You can restore anytime from Snapshots.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!backendAvailable) {
                Text(
                    text = "Connect Shizuku or Root on the Dashboard to execute package actions.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
