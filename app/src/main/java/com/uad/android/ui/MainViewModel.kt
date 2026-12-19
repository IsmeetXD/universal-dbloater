package com.uad.android.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.uad.android.data.model.CoreSystemGuard
import com.uad.android.data.model.DebloatVendor
import com.uad.android.data.model.PackageInfoModel
import com.uad.android.data.model.PackageOrigin
import com.uad.android.data.model.PackageStatus
import com.uad.android.data.model.SafetyTier
import com.uad.android.data.model.SnapshotModel
import com.uad.android.data.model.SnapshotPackageItem
import com.uad.android.data.model.UadListEntry
import com.uad.android.data.model.VendorSafeAppItem
import com.uad.android.data.repository.PreferencesRepository
import com.uad.android.data.repository.SnapshotRepository
import com.uad.android.data.repository.UadListRepository
import com.uad.android.data.repository.UserSettings
import com.uad.android.data.shell.BackendType
import com.uad.android.data.shell.ShellExecutor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ExplorerFilter(
    val query: String = "",
    val tier: SafetyTier? = null,
    val status: PackageStatus? = null,
    val origin: PackageOrigin? = null
)

data class DashboardStats(
    val safeInstalledCount: Int = 0,
    val protectedUnsafeCount: Int = 0,
    val debloatedCount: Int = 0,
    val totalPackagesCount: Int = 0
)

data class UadUiState(
    val isLoading: Boolean = true,
    val isExecutingBatch: Boolean = false,
    val isSyncingLists: Boolean = false,
    val activeBackend: BackendType = BackendType.NONE,
    val shizukuInstalled: Boolean = false,
    val shizukuRunning: Boolean = false,
    val allPackages: List<PackageInfoModel> = emptyList(),
    val filteredPackages: List<PackageInfoModel> = emptyList(),
    val uadLists: Map<String, UadListEntry> = emptyMap(),
    val selectedVendor: DebloatVendor = DebloatVendor.OPPO,
    val vendorSafeApps: List<VendorSafeAppItem> = emptyList(),
    val filter: ExplorerFilter = ExplorerFilter(),
    val selectedPackageNames: Set<String> = emptySet(),
    val inspectedPackage: PackageInfoModel? = null,
    val snapshots: List<SnapshotModel> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val stats: DashboardStats = DashboardStats(),
    val statusMessage: String? = null
)

class MainViewModel(
    private val loadPackagesUseCase: suspend (includeUserApps: Boolean) -> List<PackageInfoModel>,
    private val uadListRepository: UadListRepository,
    private val snapshotRepository: SnapshotRepository,
    private val preferencesRepository: PreferencesRepository?,
    private val shizukuExecutor: ShellExecutor,
    private val rootExecutor: ShellExecutor,
    private val checkShizukuStatus: () -> Pair<Boolean, Boolean>,
    private val deviceModel: String,
    private val androidVersion: String,
    private val deviceBrand: String = ""
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        UadUiState(
            selectedVendor = DebloatVendor.detectFromDevice(deviceModel, deviceBrand) ?: DebloatVendor.OPPO
        )
    )
    val uiState: StateFlow<UadUiState> = _uiState.asStateFlow()

    init {
        observeSettings()
        refreshAll()
    }

    private fun observeSettings() {
        val repo = preferencesRepository ?: return
        viewModelScope.launch {
            repo.settings.collect { settings ->
                val showUserChanged = settings.showUserApps != _uiState.value.settings.showUserApps
                _uiState.update { it.copy(settings = settings) }
                if (showUserChanged) {
                    refreshPackages()
                }
            }
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            detectBackend()
            refreshPackages()
            refreshSnapshots()
        }
    }

    suspend fun detectBackend() {
        val (installed, running) = checkShizukuStatus()
        val backend = when {
            shizukuExecutor.isAvailable() -> BackendType.SHIZUKU
            rootExecutor.isAvailable() -> BackendType.ROOT
            else -> BackendType.NONE
        }
        _uiState.update {
            it.copy(
                activeBackend = backend,
                shizukuInstalled = installed,
                shizukuRunning = running
            )
        }
    }

    fun refreshPackages() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val uadLists = runCatching { uadListRepository.getUadLists() }.getOrDefault(emptyMap())
            val packages = runCatching {
                loadPackagesUseCase(_uiState.value.settings.showUserApps)
            }.getOrDefault(emptyList())

            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    allPackages = packages,
                    uadLists = uadLists,
                    filteredPackages = applyFilter(packages, state.filter),
                    vendorSafeApps = computeVendorSafeApps(state.selectedVendor, packages, uadLists),
                    stats = computeStats(packages)
                )
            }
        }
    }

    fun selectVendor(vendor: DebloatVendor) {
        _uiState.update { state ->
            state.copy(
                selectedVendor = vendor,
                vendorSafeApps = computeVendorSafeApps(vendor, state.allPackages, state.uadLists)
            )
        }
    }

    fun refreshSnapshots() {
        viewModelScope.launch {
            val list = snapshotRepository.listSnapshots()
            _uiState.update { it.copy(snapshots = list) }
        }
    }

    fun updateQuery(query: String) {
        updateFilter { it.copy(query = query) }
    }

    fun selectTierFilter(tier: SafetyTier?) {
        updateFilter { it.copy(tier = if (it.tier == tier) null else tier) }
    }

    fun selectStatusFilter(status: PackageStatus?) {
        updateFilter { it.copy(status = if (it.status == status) null else status) }
    }

    fun selectOriginFilter(origin: PackageOrigin?) {
        updateFilter { it.copy(origin = if (it.origin == origin) null else origin) }
    }

    fun applyQuickSafeFilter() {
        val newFilter = ExplorerFilter(
            tier = SafetyTier.RECOMMENDED,
            status = PackageStatus.ENABLED
        )
        _uiState.update { state ->
            state.copy(
                filter = newFilter,
                filteredPackages = applyFilter(state.allPackages, newFilter)
            )
        }
    }

    private fun updateFilter(transform: (ExplorerFilter) -> ExplorerFilter) {
        _uiState.update { state ->
            val next = transform(state.filter)
            state.copy(
                filter = next,
                filteredPackages = applyFilter(state.allPackages, next)
            )
        }
    }

    fun inspectPackage(pkg: PackageInfoModel?) {
        _uiState.update { it.copy(inspectedPackage = pkg) }
    }

    fun togglePackageSelection(pkg: PackageInfoModel) {
        if (CoreSystemGuard.isHardProtected(pkg.packageName)) {
            _uiState.update {
                it.copy(statusMessage = "${pkg.appLabel} is a critical system component and is protected to keep your phone safe.")
            }
            return
        }
        val dangerUnlocked = _uiState.value.settings.dangerZoneUnlocked
        if (pkg.safetyTier == SafetyTier.UNSAFE && !dangerUnlocked) {
            _uiState.update {
                it.copy(statusMessage = "${pkg.appLabel} is marked Do Not Remove. Unlock Danger Zone in Settings to select.")
            }
            return
        }
        _uiState.update { state ->
            val next = state.selectedPackageNames.toMutableSet()
            if (!next.add(pkg.packageName)) {
                next.remove(pkg.packageName)
            }
            state.copy(selectedPackageNames = next)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedPackageNames = emptySet()) }
    }

    fun executeSingleAction(pkg: PackageInfoModel, action: PackageBatchAction) {
        executeBatchAction(listOf(pkg), action)
    }

    fun executeBatchOnSelection(action: PackageBatchAction) {
        val selected = _uiState.value.allPackages.filter {
            it.packageName in _uiState.value.selectedPackageNames
        }
        if (selected.isEmpty()) return
        executeBatchAction(selected, action)
    }

    fun safeDebloatSelectedVendor() {
        val state = _uiState.value
        val vendor = state.selectedVendor
        val targets = state.allPackages.filter { pkg ->
            pkg.status == PackageStatus.ENABLED &&
                pkg.safetyTier == SafetyTier.RECOMMENDED &&
                vendor.matchesPackage(pkg.packageName) &&
                !CoreSystemGuard.isHardProtected(pkg.packageName)
        }
        if (targets.isEmpty()) {
            _uiState.update {
                it.copy(statusMessage = "No enabled ${vendor.displayName} safe-to-remove apps found on this device.")
            }
            return
        }
        executeBatchAction(targets, PackageBatchAction.UNINSTALL)
    }

    private fun executeBatchAction(targets: List<PackageInfoModel>, action: PackageBatchAction) {
        viewModelScope.launch {
            val executor = currentExecutor()
            if (executor == null) {
                _uiState.update {
                    it.copy(statusMessage = "No active backend. Connect Shizuku or Root first.")
                }
                return@launch
            }

            _uiState.update { it.copy(isExecutingBatch = true) }

            val allPackages = _uiState.value.allPackages
            val dangerUnlocked = _uiState.value.settings.dangerZoneUnlocked

            // Auto-snapshot before destructive batch actions
            if (targets.size > 1 && (action == PackageBatchAction.UNINSTALL || action == PackageBatchAction.DISABLE)) {
                saveCurrentSnapshot(name = "Auto-Backup (${targets.size} pkgs)")
            }

            var successCount = 0
            var failCount = 0
            var blockedCount = 0
            var lastBlockReason: String? = null
            for (pkg in targets) {
                if (action == PackageBatchAction.UNINSTALL || action == PackageBatchAction.DISABLE) {
                    val safety = CoreSystemGuard.checkRemovalSafety(pkg, allPackages, dangerUnlocked)
                    if (!safety.allowed) {
                        blockedCount++
                        lastBlockReason = safety.reason
                        continue
                    }
                }
                val result = when (action) {
                    PackageBatchAction.UNINSTALL -> executor.uninstall(pkg.packageName)
                    PackageBatchAction.DISABLE -> executor.disable(pkg.packageName)
                    PackageBatchAction.RESTORE -> {
                        if (pkg.status == PackageStatus.DISABLED) executor.enable(pkg.packageName)
                        else executor.restore(pkg.packageName)
                    }
                }
                if (result.success) successCount++ else failCount++
            }

            val summary = buildString {
                if (successCount > 0 || (failCount == 0 && blockedCount == 0)) {
                    append("Completed: $successCount succeeded")
                    if (failCount > 0) append(", $failCount failed")
                    if (blockedCount > 0) append(", $blockedCount protected")
                } else if (blockedCount > 0) {
                    append(lastBlockReason ?: "Blocked $blockedCount protected package(s) for safety")
                } else {
                    append("Completed: 0 succeeded, $failCount failed")
                }
            }

            _uiState.update {
                it.copy(
                    isExecutingBatch = false,
                    selectedPackageNames = emptySet(),
                    inspectedPackage = null,
                    statusMessage = summary
                )
            }
            refreshPackages()
            refreshSnapshots()
        }
    }

    suspend fun saveCurrentSnapshot(name: String): SnapshotModel {
        val debloated = _uiState.value.allPackages
            .filter { it.status != PackageStatus.ENABLED }
            .map {
                SnapshotPackageItem(
                    packageName = it.packageName,
                    appLabel = it.appLabel,
                    status = it.status.name
                )
            }
        val snapshot = SnapshotModel(
            id = UUID.randomUUID().toString().take(8),
            name = name,
            createdAtEpochMs = System.currentTimeMillis(),
            deviceModel = deviceModel,
            androidVersion = androidVersion,
            packages = debloated
        )
        snapshotRepository.saveSnapshot(snapshot)
        return snapshot
    }

    fun createManualSnapshot(name: String) {
        viewModelScope.launch {
            saveCurrentSnapshot(name.ifBlank { "Manual Snapshot" })
            refreshSnapshots()
            _uiState.update { it.copy(statusMessage = "Snapshot saved") }
        }
    }

    fun restoreFromSnapshot(snapshot: SnapshotModel) {
        viewModelScope.launch {
            val executor = currentExecutor()
            if (executor == null) {
                _uiState.update { it.copy(statusMessage = "Connect Shizuku or Root to restore snapshots.") }
                return@launch
            }
            _uiState.update { it.copy(isExecutingBatch = true) }
            val allPackages = _uiState.value.allPackages
            val packagesByName = allPackages.associateBy { it.packageName }
            val dangerUnlocked = _uiState.value.settings.dangerZoneUnlocked

            var applied = 0
            var blocked = 0
            for (item in snapshot.packages) {
                val pkgModel = packagesByName[item.packageName] ?: PackageInfoModel(
                    packageName = item.packageName,
                    appLabel = item.appLabel,
                    uadEntry = _uiState.value.uadLists[item.packageName]
                )
                val safety = CoreSystemGuard.checkRemovalSafety(pkgModel, allPackages, dangerUnlocked)
                if (!safety.allowed) {
                    blocked++
                    continue
                }
                val res = when (item.status) {
                    PackageStatus.DISABLED.name -> executor.disable(item.packageName)
                    PackageStatus.UNINSTALLED.name -> executor.uninstall(item.packageName)
                    else -> continue
                }
                if (res.success) applied++
            }
            _uiState.update {
                it.copy(
                    isExecutingBatch = false,
                    statusMessage = "Applied snapshot '${snapshot.name}' ($applied/${snapshot.packages.size} packages" +
                        if (blocked > 0) ", $blocked protected skipped)" else ")"
                )
            }
            refreshPackages()
        }
    }

    fun deleteSnapshot(id: String) {
        viewModelScope.launch {
            snapshotRepository.deleteSnapshot(id)
            refreshSnapshots()
        }
    }

    fun importSnapshotJson(rawJson: String) {
        viewModelScope.launch {
            runCatching {
                val parsed = snapshotRepository.decodeSnapshot(rawJson)
                snapshotRepository.saveSnapshot(parsed)
                refreshSnapshots()
                _uiState.update { it.copy(statusMessage = "Imported snapshot '${parsed.name}'") }
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = "Import failed: ${err.message}") }
            }
        }
    }

    fun encodeSnapshotJson(snapshot: SnapshotModel): String =
        snapshotRepository.encodeSnapshot(snapshot)

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository?.setDynamicColor(enabled) }
    }

    fun setDangerZoneUnlocked(unlocked: Boolean) {
        viewModelScope.launch { preferencesRepository?.setDangerZoneUnlocked(unlocked) }
    }

    fun setShowUserApps(show: Boolean) {
        viewModelScope.launch { preferencesRepository?.setShowUserApps(show) }
    }

    fun syncUadLists() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingLists = true) }
            val result = uadListRepository.syncFromRemote()
            result.onSuccess { count ->
                preferencesRepository?.setLastSyncEpochMs(System.currentTimeMillis())
                _uiState.update {
                    it.copy(isSyncingLists = false, statusMessage = "Synced $count UAD entries")
                }
                refreshPackages()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isSyncingLists = false, statusMessage = "Sync failed: ${err.message}")
                }
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private suspend fun currentExecutor(): ShellExecutor? = when {
        shizukuExecutor.isAvailable() -> shizukuExecutor
        rootExecutor.isAvailable() -> rootExecutor
        else -> null
    }

    companion object {
        fun applyFilter(
            packages: List<PackageInfoModel>,
            filter: ExplorerFilter
        ): List<PackageInfoModel> {
            val q = filter.query.trim().lowercase()
            return packages.filter { pkg ->
                val matchesQuery = q.isEmpty() ||
                    pkg.appLabel.lowercase().contains(q) ||
                    pkg.packageName.lowercase().contains(q)
                val matchesTier = filter.tier == null || pkg.safetyTier == filter.tier
                val matchesStatus = filter.status == null || pkg.status == filter.status
                val matchesOrigin = filter.origin == null || pkg.origin == filter.origin
                matchesQuery && matchesTier && matchesStatus && matchesOrigin
            }
        }

        fun computeStats(packages: List<PackageInfoModel>): DashboardStats {
            return DashboardStats(
                safeInstalledCount = packages.count {
                    it.safetyTier == SafetyTier.RECOMMENDED && it.status == PackageStatus.ENABLED
                },
                protectedUnsafeCount = packages.count { it.safetyTier == SafetyTier.UNSAFE },
                debloatedCount = packages.count { it.status != PackageStatus.ENABLED },
                totalPackagesCount = packages.size
            )
        }

        fun computeVendorSafeApps(
            vendor: DebloatVendor,
            allPackages: List<PackageInfoModel>,
            uadLists: Map<String, UadListEntry>
        ): List<VendorSafeAppItem> {
            val installedByName = allPackages.associateBy { it.packageName }
            val seen = HashSet<String>()
            val items = mutableListOf<VendorSafeAppItem>()

            // 1. Installed packages matching the vendor and marked Safe-to-Remove (Recommended)
            allPackages
                .filter { it.safetyTier == SafetyTier.RECOMMENDED && vendor.matchesPackage(it.packageName) }
                .forEach { pkg ->
                    seen.add(pkg.packageName)
                    items.add(
                        VendorSafeAppItem(
                            packageName = pkg.packageName,
                            appLabel = pkg.appLabel,
                            description = pkg.description,
                            installedPackage = pkg
                        )
                    )
                }

            // 2. Curated UAD safe-to-remove packages for this vendor (even if not installed on current device)
            uadLists.entries
                .filter { (pkgName, entry) ->
                    pkgName !in seen &&
                        entry.safetyTier == SafetyTier.RECOMMENDED &&
                        vendor.matchesPackage(pkgName)
                }
                .forEach { (pkgName, entry) ->
                    val installed = installedByName[pkgName]
                    items.add(
                        VendorSafeAppItem(
                            packageName = pkgName,
                            appLabel = installed?.appLabel ?: formatPackageDisplayName(pkgName),
                            description = entry.description.ifBlank { "Safe to remove OEM package." },
                            installedPackage = installed
                        )
                    )
                }

            return items.sortedWith(
                compareByDescending<VendorSafeAppItem> { it.isOnDevice }
                    .thenBy { it.status?.ordinal ?: Int.MAX_VALUE }
                    .thenBy { it.appLabel.lowercase() }
            )
        }

        private fun formatPackageDisplayName(packageName: String): String {
            val segments = packageName.split('.').filter { it.isNotBlank() }
            val meaningful = segments.dropWhile { it in setOf("com", "net", "org", "android", "sec") }
            val raw = meaningful.joinToString(" ") { part ->
                part.replaceFirstChar { ch -> ch.uppercase() }
            }
            return raw.ifBlank { packageName }
        }
    }
}

enum class PackageBatchAction(val label: String) {
    UNINSTALL("Uninstall"),
    DISABLE("Disable"),
    RESTORE("Restore")
}

class MainViewModelFactory(
    private val loadPackagesUseCase: suspend (Boolean) -> List<PackageInfoModel>,
    private val uadListRepository: UadListRepository,
    private val snapshotRepository: SnapshotRepository,
    private val preferencesRepository: PreferencesRepository,
    private val shizukuExecutor: ShellExecutor,
    private val rootExecutor: ShellExecutor,
    private val checkShizukuStatus: () -> Pair<Boolean, Boolean>,
    private val deviceModel: String,
    private val androidVersion: String,
    private val deviceBrand: String = ""
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MainViewModel(
            loadPackagesUseCase = loadPackagesUseCase,
            uadListRepository = uadListRepository,
            snapshotRepository = snapshotRepository,
            preferencesRepository = preferencesRepository,
            shizukuExecutor = shizukuExecutor,
            rootExecutor = rootExecutor,
            checkShizukuStatus = checkShizukuStatus,
            deviceModel = deviceModel,
            androidVersion = androidVersion,
            deviceBrand = deviceBrand
        ) as T
    }
}
