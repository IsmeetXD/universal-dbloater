package com.uad.android.data.model

/**
 * Supported device vendors for quick safe-debloat filtering on the Home dashboard.
 */
enum class DebloatVendor(
    val displayName: String,
    val manufacturerKeywords: List<String>,
    val packagePrefixes: List<String>,
    val exactPackages: Set<String> = emptySet()
) {
    OPPO(
        displayName = "OPPO",
        manufacturerKeywords = listOf("oppo"),
        packagePrefixes = listOf("com.oppo.", "com.coloros.", "com.heytap."),
        exactPackages = setOf("com.nearme.gamecenter", "com.opos.cs")
    ),
    VIVO(
        displayName = "Vivo",
        manufacturerKeywords = listOf("vivo"),
        packagePrefixes = listOf("com.vivo.", "com.bbk.")
    ),
    IQOO(
        displayName = "iQOO",
        manufacturerKeywords = listOf("iqoo"),
        packagePrefixes = listOf("com.iqoo.", "com.vivo.", "com.bbk.")
    ),
    HONOR(
        displayName = "Honor",
        manufacturerKeywords = listOf("honor", "hihonor"),
        packagePrefixes = listOf("com.hihonor.", "com.honor.")
    ),
    REALME(
        displayName = "Realme",
        manufacturerKeywords = listOf("realme"),
        packagePrefixes = listOf("com.realme.", "com.heytap.", "com.coloros."),
        exactPackages = setOf("com.nearme.gamecenter", "com.opos.cs")
    ),
    ONEPLUS(
        displayName = "OnePlus",
        manufacturerKeywords = listOf("oneplus"),
        packagePrefixes = listOf("com.oneplus.", "net.oneplus.", "com.heytap.")
    ),
    SAMSUNG(
        displayName = "Samsung",
        manufacturerKeywords = listOf("samsung"),
        packagePrefixes = listOf("com.samsung.", "com.sec.")
    ),
    XIAOMI(
        displayName = "Xiaomi",
        manufacturerKeywords = listOf("xiaomi", "redmi", "poco"),
        packagePrefixes = listOf("com.miui.", "com.xiaomi.")
    );

    fun matchesPackage(packageName: String): Boolean {
        val lower = packageName.lowercase()
        return lower in exactPackages || packagePrefixes.any { lower.startsWith(it) }
    }

    companion object {
        private val DETECTION_ORDER = listOf(
            IQOO,
            REALME,
            ONEPLUS,
            HONOR,
            OPPO,
            VIVO,
            SAMSUNG,
            XIAOMI
        )

        fun detectFromDevice(manufacturer: String, brand: String): DebloatVendor? {
            val brandLower = brand.lowercase()
            if (brandLower.isNotBlank()) {
                DETECTION_ORDER.firstOrNull { vendor ->
                    vendor.manufacturerKeywords.any { keyword -> brandLower.contains(keyword) }
                }?.let { return it }
            }
            val manufacturerLower = manufacturer.lowercase()
            return DETECTION_ORDER.firstOrNull { vendor ->
                vendor.manufacturerKeywords.any { keyword -> manufacturerLower.contains(keyword) }
            }
        }
    }
}

/**
 * Represents a safe-to-remove app entry displayed in the Home vendor debloat section.
 */
data class VendorSafeAppItem(
    val packageName: String,
    val appLabel: String,
    val description: String,
    val installedPackage: PackageInfoModel? = null
) {
    val isOnDevice: Boolean
        get() = installedPackage != null

    val status: PackageStatus?
        get() = installedPackage?.status
}
