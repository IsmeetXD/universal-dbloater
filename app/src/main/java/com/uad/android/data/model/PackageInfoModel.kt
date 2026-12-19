package com.uad.android.data.model

import android.graphics.drawable.Drawable

enum class PackageStatus(val label: String) {
    ENABLED("Enabled"),
    DISABLED("Disabled"),
    UNINSTALLED("Uninstalled")
}

enum class PackageOrigin(val label: String) {
    OEM("OEM"),
    CARRIER("Carrier"),
    GOOGLE("Google"),
    AOSP("AOSP"),
    MISC("Misc");

    companion object {
        fun fromUadList(listName: String?): PackageOrigin = when (listName?.trim()?.lowercase()) {
            "oem" -> OEM
            "carrier" -> CARRIER
            "google" -> GOOGLE
            "aosp" -> AOSP
            else -> MISC
        }
    }
}

data class PackageInfoModel(
    val packageName: String,
    val appLabel: String,
    val versionName: String = "",
    val isSystemApp: Boolean = true,
    val status: PackageStatus = PackageStatus.ENABLED,
    val uadEntry: UadListEntry? = null,
    val icon: Drawable? = null
) {
    val safetyTier: SafetyTier
        get() = uadEntry?.safetyTier ?: SafetyTier.UNLISTED

    val origin: PackageOrigin
        get() = PackageOrigin.fromUadList(uadEntry?.list)

    val description: String
        get() = uadEntry?.description?.takeIf { it.isNotBlank() }
            ?: "No description available in the UAD database for this package."
}
