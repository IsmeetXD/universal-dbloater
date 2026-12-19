package com.uad.android.data.shell

import com.uad.android.data.model.CoreSystemGuard

enum class BackendType(val displayName: String) {
    SHIZUKU("Shizuku"),
    ROOT("Root (su)"),
    DEMO("Demo Mode"),
    NONE("Not Connected")
}

data class ShellResult(
    val success: Boolean,
    val output: String = "",
    val exitCode: Int = if (success) 0 else -1
)

interface ShellExecutor {
    val backendType: BackendType
    suspend fun isAvailable(): Boolean
    suspend fun uninstall(packageName: String): ShellResult
    suspend fun disable(packageName: String): ShellResult
    suspend fun enable(packageName: String): ShellResult
    suspend fun restore(packageName: String): ShellResult
}

internal object PackageCommandPolicy {
    private val PACKAGE_REGEX = Regex("^[A-Za-z0-9][A-Za-z0-9._]*$")

    fun sanitizePackage(pkg: String): String {
        require(PACKAGE_REGEX.matches(pkg) && !pkg.contains("..")) {
            "Invalid package name: $pkg"
        }
        return pkg
    }

    /**
     * Parses and validates an IPC command against the strict package-manager allowlist.
     * Returns direct argv tokens (no shell invocation) or null if disallowed.
     */
    fun parseAllowedCommand(command: String): List<String>? {
        val tokens = command.trim().split(Regex("\\s+"))
        return when {
            tokens.size == 5 &&
                tokens[0] == "pm" &&
                tokens[1] in setOf("uninstall", "disable-user") &&
                tokens[2] == "--user" &&
                tokens[3] == "0" -> {
                val pkg = runCatching { sanitizePackage(tokens[4]) }.getOrNull() ?: return null
                if (CoreSystemGuard.isHardProtected(pkg)) return null
                listOf("pm", tokens[1], "--user", "0", pkg)
            }
            tokens.size == 3 &&
                tokens[0] == "pm" &&
                tokens[1] == "enable" -> {
                val pkg = runCatching { sanitizePackage(tokens[2]) }.getOrNull() ?: return null
                listOf("pm", "enable", pkg)
            }
            tokens.size == 4 &&
                tokens[0] == "cmd" &&
                tokens[1] == "package" &&
                tokens[2] == "install-existing" -> {
                val pkg = runCatching { sanitizePackage(tokens[3]) }.getOrNull() ?: return null
                listOf("cmd", "package", "install-existing", pkg)
            }
            else -> null
        }
    }
}
