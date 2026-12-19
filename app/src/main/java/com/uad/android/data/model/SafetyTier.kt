package com.uad.android.data.model

/**
 * Safety classification tiers aligned with UAD-ng's removal levels.
 */
enum class SafetyTier(
    val badgeLabel: String,
    val shortLabel: String,
    val verdictMessage: String,
    val isBatchSelectableByDefault: Boolean
) {
    RECOMMENDED(
        badgeLabel = "Safe to Remove",
        shortLabel = "Safe",
        verdictMessage = "Safe to remove — removing this will not affect system stability.",
        isBatchSelectableByDefault = true
    ),
    ADVANCED(
        badgeLabel = "Caution",
        shortLabel = "Caution",
        verdictMessage = "Caution — removes an optional OEM or OS feature. Review the description before removing.",
        isBatchSelectableByDefault = true
    ),
    EXPERT(
        badgeLabel = "Risky",
        shortLabel = "Risky",
        verdictMessage = "Risky — core-adjacent service or framework dependency. Removal may break dependent features.",
        isBatchSelectableByDefault = true
    ),
    UNSAFE(
        badgeLabel = "Do Not Remove",
        shortLabel = "Do Not Remove",
        verdictMessage = "Do not remove — critical system component; removal may cause a bootloop or loss of core phone functions.",
        isBatchSelectableByDefault = false
    ),
    UNLISTED(
        badgeLabel = "Unknown",
        shortLabel = "Unknown",
        verdictMessage = "Not listed in the UAD database. Proceed with caution if this is a system package.",
        isBatchSelectableByDefault = false
    );

    companion object {
        fun fromUadRemoval(removal: String?): SafetyTier = when (removal?.trim()?.lowercase()) {
            "recommended" -> RECOMMENDED
            "advanced" -> ADVANCED
            "expert" -> EXPERT
            "unsafe" -> UNSAFE
            else -> UNLISTED
        }
    }
}
