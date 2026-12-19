package com.uad.android.data.model

/**
 * Non-bypassable safety guardrails that prevent removing critical Android OS,
 * launcher, installer, or self-hosting packages that could cause bootloops or errors.
 */
object CoreSystemGuard {

    private val HARD_PROTECTED_PACKAGES = setOf(
        // Core Android framework & UI
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.shell",
        "com.android.keychain",
        "com.android.externalstorage",
        // Core providers & installers
        "com.android.providers.settings",
        "com.android.providers.telephony",
        "com.android.providers.contacts",
        "com.android.providers.media",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        // WebView & default input
        "com.android.webview",
        "com.google.android.webview",
        "com.android.inputmethod.latin",
        // Stock launchers (removing without an alternative soft-bricks the home screen)
        "com.android.launcher3",
        "com.sec.android.app.launcher",
        "com.oppo.launcher",
        "com.bbk.launcher2",
        "com.hihonor.android.launcher",
        "com.huawei.android.launcher",
        "com.miui.home",
        "net.oneplus.launcher",
        // Self & Shizuku backend protection
        "com.uad.android",
        "moe.shizuku.privileged.api"
    )

    data class SafetyCheckResult(
        val allowed: Boolean,
        val reason: String? = null
    )

    fun isHardProtected(packageName: String): Boolean =
        packageName.lowercase() in HARD_PROTECTED_PACKAGES

    fun checkRemovalSafety(
        pkg: PackageInfoModel,
        allPackages: List<PackageInfoModel>,
        dangerZoneUnlocked: Boolean
    ): SafetyCheckResult {
        if (isHardProtected(pkg.packageName)) {
            return SafetyCheckResult(
                allowed = false,
                reason = "${pkg.appLabel} is a critical system component and cannot be removed."
            )
        }

        if (pkg.safetyTier == SafetyTier.UNSAFE && !dangerZoneUnlocked) {
            return SafetyCheckResult(
                allowed = false,
                reason = "${pkg.appLabel} is marked Do Not Remove. Unlock Danger Zone in Settings to modify."
            )
        }

        val neededBy = pkg.uadEntry?.neededBy.orEmpty()
        if (neededBy.isNotEmpty() && !dangerZoneUnlocked) {
            val activeDependents = allPackages
                .filter { it.packageName in neededBy && it.status == PackageStatus.ENABLED }
                .map { it.appLabel }
            if (activeDependents.isNotEmpty()) {
                return SafetyCheckResult(
                    allowed = false,
                    reason = "Required by active app(s): ${activeDependents.joinToString(", ")}"
                )
            }
        }

        return SafetyCheckResult(allowed = true)
    }
}
