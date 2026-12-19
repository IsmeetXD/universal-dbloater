package com.uad.android.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreSystemGuardTest {

    @Test
    fun `hard protected packages remain blocked even when danger zone is unlocked`() {
        val critical = listOf(
            "android",
            "com.android.systemui",
            "com.uad.android",
            "moe.shizuku.privileged.api",
            "com.oppo.launcher"
        )
        for (pkgName in critical) {
            val pkg = PackageInfoModel(
                packageName = pkgName,
                appLabel = pkgName,
                uadEntry = UadListEntry(removal = "Recommended")
            )
            val result = CoreSystemGuard.checkRemovalSafety(
                pkg = pkg,
                allPackages = listOf(pkg),
                dangerZoneUnlocked = true
            )
            assertFalse("Expected $pkgName to be blocked", result.allowed)
        }
    }

    @Test
    fun `unsafe package is blocked when danger zone is locked`() {
        val unsafePkg = PackageInfoModel(
            packageName = "com.example.critical",
            appLabel = "Critical Service",
            uadEntry = UadListEntry(removal = "Unsafe")
        )
        val result = CoreSystemGuard.checkRemovalSafety(
            pkg = unsafePkg,
            allPackages = listOf(unsafePkg),
            dangerZoneUnlocked = false
        )
        assertFalse(result.allowed)
    }

    @Test
    fun `package with active neededBy dependent is blocked when danger zone is locked`() {
        val dependent = PackageInfoModel(
            packageName = "com.example.camera",
            appLabel = "Camera",
            status = PackageStatus.ENABLED
        )
        val libPkg = PackageInfoModel(
            packageName = "com.example.cameralib",
            appLabel = "Camera Lib",
            uadEntry = UadListEntry(
                removal = "Advanced",
                neededBy = listOf("com.example.camera")
            )
        )
        val result = CoreSystemGuard.checkRemovalSafety(
            pkg = libPkg,
            allPackages = listOf(dependent, libPkg),
            dangerZoneUnlocked = false
        )
        assertFalse(result.allowed)
    }

    @Test
    fun `recommended vendor bloatware is allowed`() {
        val bloat = PackageInfoModel(
            packageName = "com.heytap.browser",
            appLabel = "HeyTap Browser",
            uadEntry = UadListEntry(list = "Oem", removal = "Recommended")
        )
        val result = CoreSystemGuard.checkRemovalSafety(
            pkg = bloat,
            allPackages = listOf(bloat),
            dangerZoneUnlocked = false
        )
        assertTrue(result.allowed)
    }

    @Test
    fun `sub-brands are detected ahead of parent manufacturers`() {
        assertEquals(DebloatVendor.IQOO, DebloatVendor.detectFromDevice("vivo", "iQOO"))
        assertEquals(DebloatVendor.REALME, DebloatVendor.detectFromDevice("OPPO", "realme"))
        assertEquals(DebloatVendor.ONEPLUS, DebloatVendor.detectFromDevice("OnePlus", "OnePlus"))
        assertEquals(DebloatVendor.OPPO, DebloatVendor.detectFromDevice("OPPO", "OPPO"))
    }
}
