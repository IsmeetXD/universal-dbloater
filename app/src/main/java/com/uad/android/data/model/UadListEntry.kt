package com.uad.android.data.model

import kotlinx.serialization.Serializable

/**
 * Represents a single package entry in UAD-ng's `uad_lists.json`.
 */
@Serializable
data class UadListEntry(
    val list: String = "Misc",
    val description: String = "",
    val dependencies: List<String> = emptyList(),
    val neededBy: List<String> = emptyList(),
    val labels: List<String> = emptyList(),
    val removal: String = "Unlisted"
) {
    val safetyTier: SafetyTier
        get() = SafetyTier.fromUadRemoval(removal)
}
