package com.uad.android.data.shell

import com.uad.android.data.model.PackageStatus

/**
 * In-memory mock executor for unit tests and UI previews.
 */
class DemoMockExecutor : ShellExecutor {
    override val backendType: BackendType = BackendType.DEMO

    val packageStates = mutableMapOf<String, PackageStatus>()
    val executedCommands = mutableListOf<String>()

    override suspend fun isAvailable(): Boolean = true

    override suspend fun uninstall(packageName: String): ShellResult {
        executedCommands += "uninstall:$packageName"
        packageStates[packageName] = PackageStatus.UNINSTALLED
        return ShellResult(true, "Success")
    }

    override suspend fun disable(packageName: String): ShellResult {
        executedCommands += "disable:$packageName"
        packageStates[packageName] = PackageStatus.DISABLED
        return ShellResult(true, "Package $packageName new state: disabled-user")
    }

    override suspend fun enable(packageName: String): ShellResult {
        executedCommands += "enable:$packageName"
        packageStates[packageName] = PackageStatus.ENABLED
        return ShellResult(true, "Package $packageName new state: enabled")
    }

    override suspend fun restore(packageName: String): ShellResult {
        executedCommands += "restore:$packageName"
        packageStates[packageName] = PackageStatus.ENABLED
        return ShellResult(true, "Package $packageName installed for user: 0")
    }
}
