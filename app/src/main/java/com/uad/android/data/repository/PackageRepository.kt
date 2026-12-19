package com.uad.android.data.repository

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.uad.android.data.model.PackageInfoModel
import com.uad.android.data.model.PackageStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Queries installed and user-0-uninstalled packages and enriches them with UAD safety metadata.
 */
class PackageRepository(
    private val context: Context,
    private val uadListRepository: UadListRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    suspend fun loadPackages(includeUserApps: Boolean = false): List<PackageInfoModel> =
        withContext(ioDispatcher) {
            val uadMap = uadListRepository.getUadLists()
            val pm = context.packageManager

            val installedFlags = PackageManager.GET_META_DATA
            val allFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                PackageManager.MATCH_UNINSTALLED_PACKAGES or PackageManager.GET_META_DATA
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_UNINSTALLED_PACKAGES or PackageManager.GET_META_DATA
            }

            val installedSet = getInstalledPackagesCompat(pm, installedFlags)
                .map { it.packageName }
                .toHashSet()

            val allPackages = getInstalledPackagesCompat(pm, allFlags)

            allPackages.mapNotNull { pkgInfo ->
                val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

                val uadEntry = uadMap[pkgInfo.packageName]
                if (!includeUserApps && !isSystem && uadEntry == null) {
                    return@mapNotNull null
                }

                val isInstalledForUser = installedSet.contains(pkgInfo.packageName) &&
                    (appInfo.flags and ApplicationInfo.FLAG_INSTALLED) != 0

                val status = when {
                    !isInstalledForUser -> PackageStatus.UNINSTALLED
                    !appInfo.enabled -> PackageStatus.DISABLED
                    else -> PackageStatus.ENABLED
                }

                val label = runCatching { appInfo.loadLabel(pm).toString() }
                    .getOrDefault(pkgInfo.packageName)
                    .ifBlank { pkgInfo.packageName }

                val icon = runCatching { appInfo.loadIcon(pm) }.getOrNull()

                PackageInfoModel(
                    packageName = pkgInfo.packageName,
                    appLabel = label,
                    versionName = pkgInfo.versionName.orEmpty(),
                    isSystemApp = isSystem,
                    status = status,
                    uadEntry = uadEntry,
                    icon = icon
                )
            }.sortedWith(
                compareBy<PackageInfoModel> { it.safetyTier.ordinal }
                    .thenBy { it.appLabel.lowercase() }
            )
        }

    private fun getInstalledPackagesCompat(pm: PackageManager, flags: Int) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(flags)
        }
}
