package com.uad.android.data.shell

import androidx.annotation.Keep
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Runs inside Shizuku's privileged process to execute allowlisted `pm` and `cmd package` commands.
 */
@Keep
class ShizukuUserService : IShellService.Stub() {
    override fun exec(command: String): String {
        val argv = PackageCommandPolicy.parseAllowedCommand(command)
            ?: return "-1|Blocked disallowed or protected command"

        return try {
            val process = ProcessBuilder(argv)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(15, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return "-1|Command timed out"
            }
            val output = process.inputStream.bufferedReader().readText()
            val code = process.exitValue()
            "$code|$output".trim()
        } catch (t: Throwable) {
            "-1|${t.message ?: "Execution failed"}"
        }
    }

    override fun destroy() {
        exitProcess(0)
    }
}
