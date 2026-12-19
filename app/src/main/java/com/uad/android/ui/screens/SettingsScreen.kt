package com.uad.android.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.uad.android.BuildConfig
import com.uad.android.ui.UadUiState
import com.uad.android.ui.components.ExpressiveGearIcon
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    state: UadUiState,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleShowUserApps: (Boolean) -> Unit,
    onToggleDangerZone: (Boolean) -> Unit,
    onSyncLists: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dangerConfirmStep by remember { mutableIntStateOf(0) }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("Settings", style = MaterialTheme.typography.titleLarge) },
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Appearance & Explorer",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    SettingToggleCard(
                        title = "Dynamic Color (Material You)",
                        subtitle = "Use wallpaper colors instead of the default Sky-Teal Expressive theme.",
                        checked = state.settings.dynamicColor,
                        onCheckedChange = onToggleDynamicColor
                    )
                }
            }

            item {
                SettingToggleCard(
                    title = "Include User-Installed Apps",
                    subtitle = "Show non-system apps alongside OEM and carrier bloatware.",
                    checked = state.settings.showUserApps,
                    onCheckedChange = onToggleShowUserApps
                )
            }

            item {
                Text(
                    text = "UAD Database",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val syncText = if (state.settings.lastSyncEpochMs > 0L) {
                            "Last synced: ${
                                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                                    .format(Date(state.settings.lastSyncEpochMs))
                            }"
                        } else {
                            "Using bundled offline uad_lists.json"
                        }
                        Text(text = "UAD-ng Safety Lists", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = syncText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onSyncLists,
                            enabled = !state.isSyncingLists
                        ) {
                            if (state.isSyncingLists) {
                                LoadingIndicator(modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.size(8.dp))
                            Text(if (state.isSyncingLists) "Syncing…" else "Check for List Updates")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Safety & Guardrails",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            item {
                SettingToggleCard(
                    title = "Danger Zone (Unlock Unsafe)",
                    subtitle = "Allow modifying Do Not Remove packages. Can cause bootloops if misused.",
                    checked = state.settings.dangerZoneUnlocked,
                    onCheckedChange = { wantUnlock ->
                        if (wantUnlock) {
                            dangerConfirmStep = 1
                        } else {
                            onToggleDangerZone(false)
                        }
                    }
                )
            }

            item {
                Text(
                    text = "About",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            item {
                AboutCard(backendName = state.activeBackend.displayName)
            }
        }
    }

    if (dangerConfirmStep > 0) {
        AlertDialog(
            onDismissRequest = { dangerConfirmStep = 0 },
            icon = {
                Icon(
                    Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    if (dangerConfirmStep == 1) "Unlock Danger Zone?"
                    else "Final Confirmation"
                )
            },
            text = {
                Text(
                    if (dangerConfirmStep == 1) {
                        "Packages marked 'Do Not Remove' (Unsafe) are critical to Android. Removing them can prevent your phone from booting."
                    } else {
                        "Are you sure you want to unlock Unsafe packages for removal?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        if (dangerConfirmStep == 1) {
                            dangerConfirmStep = 2
                        } else {
                            dangerConfirmStep = 0
                            onToggleDangerZone(true)
                        }
                    }
                ) {
                    Text(if (dangerConfirmStep == 1) "Continue" else "Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { dangerConfirmStep = 0 }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AboutCard(backendName: String) {
    val uriHandler = LocalUriHandler.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExpressiveGearIcon(size = 40.dp)
                Column {
                    Text(text = "UAD Android", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • $backendName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "Rootless-first Android debloater using community-vetted UAD-ng safety lists and reversible user-0 commands.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        uriHandler.openUri("https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation")
                    }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "UAD-ng Database & Inspiration",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open GitHub",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
