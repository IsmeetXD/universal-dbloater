package com.uad.android.data.shell

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.uad.android.BuildConfig
import com.uad.android.data.model.CoreSystemGuard
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

/**
 * Executes package management commands via Shizuku's UserService.
 */
class ShizukuShellExecutor(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ShellExecutor {

    override val backendType: BackendType = BackendType.SHIZUKU

    @Volatile
    private var shellService: IShellService? = null
    private val bindMutex = Mutex()

    private val serviceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShizukuUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("uad_shell")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }

    override suspend fun isAvailable(): Boolean = withContext(ioDispatcher) {
        try {
            Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
    }

    override suspend fun uninstall(packageName: String): ShellResult {
        val pkg = PackageCommandPolicy.sanitizePackage(packageName)
        if (CoreSystemGuard.isHardProtected(pkg)) {
            return ShellResult(false, "Blocked: $pkg is a critical system component.")
        }
        return runCommand("pm uninstall --user 0 $pkg")
    }

    override suspend fun disable(packageName: String): ShellResult {
        val pkg = PackageCommandPolicy.sanitizePackage(packageName)
        if (CoreSystemGuard.isHardProtected(pkg)) {
            return ShellResult(false, "Blocked: $pkg is a critical system component.")
        }
        return runCommand("pm disable-user --user 0 $pkg")
    }

    override suspend fun enable(packageName: String): ShellResult =
        runCommand("pm enable ${PackageCommandPolicy.sanitizePackage(packageName)}")

    override suspend fun restore(packageName: String): ShellResult =
        runCommand("cmd package install-existing ${PackageCommandPolicy.sanitizePackage(packageName)}")

    private suspend fun runCommand(command: String): ShellResult = withContext(ioDispatcher) {
        if (!isAvailable()) {
            return@withContext ShellResult(false, "Shizuku is not running or permission is denied.")
        }
        val service = getOrBindService()
            ?: return@withContext ShellResult(false, "Timed out binding Shizuku UserService.")

        val raw = runCatching { service.exec(command) }.getOrElse {
            shellService = null
            return@withContext ShellResult(false, it.message ?: "Shizuku IPC failed")
        }

        val sep = raw.indexOf('|')
        if (sep == -1) {
            return@withContext ShellResult(false, raw)
        }
        val exitCode = raw.substring(0, sep).toIntOrNull() ?: -1
        val output = raw.substring(sep + 1).trim()
        ShellResult(
            success = exitCode == 0 && !output.contains("Failure", ignoreCase = true),
            output = output,
            exitCode = exitCode
        )
    }

    private suspend fun getOrBindService(): IShellService? = bindMutex.withLock {
        shellService?.let { existing ->
            if (existing.asBinder().pingBinder()) return@withLock existing
        }

        val deferred = CompletableDeferred<IShellService?>()
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                val stub = IShellService.Stub.asInterface(binder)
                shellService = stub
                deferred.complete(stub)
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                shellService = null
            }
        }

        return@withLock try {
            Shizuku.bindUserService(serviceArgs, connection)
            withTimeoutOrNull(4_000L) { deferred.await() }
        } catch (_: Throwable) {
            null
        }
    }
}
