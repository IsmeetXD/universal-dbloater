package com.uad.android.data.shell

import com.uad.android.data.model.CoreSystemGuard
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Fallback executor for rooted devices via `su`.
 */
class RootShellExecutor(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ShellExecutor {

    override val backendType: BackendType = BackendType.ROOT

    override suspend fun isAvailable(): Boolean = withContext(ioDispatcher) {
        runCatching {
            val process = ProcessBuilder("su", "-c", "id")
                .redirectErrorStream(true)
                .start()
            if (!process.waitFor(5, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                return@runCatching false
            }
            val out = process.inputStream.bufferedReader().readText()
            process.exitValue() == 0 && out.contains("uid=0")
        }.getOrDefault(false)
    }

    override suspend fun uninstall(packageName: String): ShellResult =
        execProtected("pm uninstall --user 0 ${PackageCommandPolicy.sanitizePackage(packageName)}", packageName)

    override suspend fun disable(packageName: String): ShellResult =
        execProtected("pm disable-user --user 0 ${PackageCommandPolicy.sanitizePackage(packageName)}", packageName)

    override suspend fun enable(packageName: String): ShellResult =
        execRoot("pm enable ${PackageCommandPolicy.sanitizePackage(packageName)}")

    override suspend fun restore(packageName: String): ShellResult =
        execRoot("cmd package install-existing ${PackageCommandPolicy.sanitizePackage(packageName)}")

    private suspend fun execProtected(cmd: String, packageName: String): ShellResult {
        if (CoreSystemGuard.isHardProtected(packageName)) {
            return ShellResult(false, "Blocked: $packageName is a critical system component.")
        }
        return execRoot(cmd)
    }

    private suspend fun execRoot(cmd: String): ShellResult = withContext(ioDispatcher) {
        if (PackageCommandPolicy.parseAllowedCommand(cmd) == null) {
            return@withContext ShellResult(false, "Blocked disallowed command")
        }
        runCatching {
            val process = ProcessBuilder("su", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            if (!process.waitFor(15, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                return@withContext ShellResult(false, "Root command timed out")
            }
            val combined = process.inputStream.bufferedReader().readText().trim()
            val exitCode = process.exitValue()
            ShellResult(
                success = exitCode == 0 && !combined.contains("Failure", ignoreCase = true),
                output = combined,
                exitCode = exitCode
            )
        }.getOrElse {
            ShellResult(false, it.message ?: "Root execution failed")
        }
    }
}
