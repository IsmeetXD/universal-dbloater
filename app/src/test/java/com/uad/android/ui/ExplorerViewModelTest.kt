package com.uad.android.ui

import com.uad.android.data.model.DebloatVendor
import com.uad.android.data.model.PackageInfoModel
import com.uad.android.data.model.PackageOrigin
import com.uad.android.data.model.PackageStatus
import com.uad.android.data.model.SafetyTier
import com.uad.android.data.model.UadListEntry
import com.uad.android.data.repository.SnapshotRepository
import com.uad.android.data.repository.UadListRepository
import com.uad.android.data.shell.BackendType
import com.uad.android.data.shell.DemoMockExecutor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExplorerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val samplePackages = listOf(
        PackageInfoModel(
            packageName = "com.samsung.android.bixby.agent",
            appLabel = "Bixby Voice",
            status = PackageStatus.ENABLED,
            uadEntry = UadListEntry(list = "Oem", removal = "Recommended")
        ),
        PackageInfoModel(
            packageName = "com.android.systemui",
            appLabel = "System UI",
            status = PackageStatus.ENABLED,
            uadEntry = UadListEntry(list = "Aosp", removal = "Unsafe")
        ),
        PackageInfoModel(
            packageName = "com.google.android.youtube",
            appLabel = "YouTube",
            status = PackageStatus.UNINSTALLED,
            uadEntry = UadListEntry(list = "Google", removal = "Recommended")
        )
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `filter and stats compute accurately`() {
        val stats = MainViewModel.computeStats(samplePackages)
        assertEquals(1, stats.safeInstalledCount)
        assertEquals(1, stats.protectedUnsafeCount)
        assertEquals(1, stats.debloatedCount)
        assertEquals(3, stats.totalPackagesCount)

        val filtered = MainViewModel.applyFilter(
            samplePackages,
            ExplorerFilter(query = "bixby", tier = SafetyTier.RECOMMENDED, origin = PackageOrigin.OEM)
        )
        assertEquals(1, filtered.size)
        assertEquals("com.samsung.android.bixby.agent", filtered.first().packageName)
    }

    @Test
    fun `unsafe packages cannot be selected when danger zone is locked`() = runTest {
        val mockExecutor = DemoMockExecutor()
        val vm = MainViewModel(
            loadPackagesUseCase = { samplePackages },
            uadListRepository = UadListRepository(),
            snapshotRepository = SnapshotRepository(),
            preferencesRepository = null,
            shizukuExecutor = mockExecutor,
            rootExecutor = mockExecutor,
            checkShizukuStatus = { true to true },
            deviceModel = "TestDevice",
            androidVersion = "16"
        )
        advanceUntilIdle()

        assertEquals(BackendType.SHIZUKU, vm.uiState.value.activeBackend)

        // Attempt to select Unsafe package
        vm.togglePackageSelection(samplePackages[1])
        assertFalse(samplePackages[1].packageName in vm.uiState.value.selectedPackageNames)

        // Select Recommended package and uninstall
        vm.togglePackageSelection(samplePackages[0])
        assertTrue(samplePackages[0].packageName in vm.uiState.value.selectedPackageNames)

        vm.executeBatchOnSelection(PackageBatchAction.UNINSTALL)
        advanceUntilIdle()

        assertTrue("uninstall:com.samsung.android.bixby.agent" in mockExecutor.executedCommands)
        assertTrue(vm.uiState.value.selectedPackageNames.isEmpty())
    }

    @Test
    fun `safeDebloatSelectedVendor uninstalls only enabled recommended vendor packages`() = runTest {
        val mockExecutor = DemoMockExecutor()
        val vendorPackages = listOf(
            PackageInfoModel(
                packageName = "com.heytap.browser",
                appLabel = "HeyTap Browser",
                status = PackageStatus.ENABLED,
                uadEntry = UadListEntry(list = "Oem", removal = "Recommended")
            ),
            PackageInfoModel(
                packageName = "com.oppo.launcher",
                appLabel = "OPPO Launcher",
                status = PackageStatus.ENABLED,
                uadEntry = UadListEntry(list = "Oem", removal = "Recommended")
            ),
            PackageInfoModel(
                packageName = "com.vivo.browser",
                appLabel = "Vivo Browser",
                status = PackageStatus.ENABLED,
                uadEntry = UadListEntry(list = "Oem", removal = "Recommended")
            )
        )
        val vm = MainViewModel(
            loadPackagesUseCase = { vendorPackages },
            uadListRepository = UadListRepository(),
            snapshotRepository = SnapshotRepository(),
            preferencesRepository = null,
            shizukuExecutor = mockExecutor,
            rootExecutor = mockExecutor,
            checkShizukuStatus = { true to true },
            deviceModel = "OPPO CPH2449",
            androidVersion = "16"
        )
        advanceUntilIdle()

        assertEquals(DebloatVendor.OPPO, vm.uiState.value.selectedVendor)
        vm.safeDebloatSelectedVendor()
        advanceUntilIdle()

        assertTrue("uninstall:com.heytap.browser" in mockExecutor.executedCommands)
        assertFalse("uninstall:com.oppo.launcher" in mockExecutor.executedCommands)
        assertFalse("uninstall:com.vivo.browser" in mockExecutor.executedCommands)
    }
}
