package com.uad.android.data.model

import kotlinx.serialization.Serializable

@Serializable
data class SnapshotPackageItem(
    val packageName: String,
    val appLabel: String = "",
    val status: String // "DISABLED" or "UNINSTALLED"
)

@Serializable
data class SnapshotModel(
    val id: String,
    val name: String,
    val createdAtEpochMs: Long,
    val deviceModel: String = "",
    val androidVersion: String = "",
    val packages: List<SnapshotPackageItem> = emptyList()
)
