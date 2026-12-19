package com.uad.android.data.repository

import android.content.Context
import com.uad.android.data.model.SnapshotModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Manages local auto-snapshots and manual JSON import/export.
 */
class SnapshotRepository(
    private val context: Context? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private val snapshotsDir: File?
        get() = context?.let { File(it.filesDir, "snapshots").apply { mkdirs() } }

    suspend fun listSnapshots(): List<SnapshotModel> = withContext(ioDispatcher) {
        val dir = snapshotsDir ?: return@withContext emptyList()
        dir.listFiles { file -> file.extension == "json" }
            ?.mapNotNull { file ->
                runCatching { decodeSnapshot(file.readText()) }.getOrNull()
            }
            ?.sortedByDescending { it.createdAtEpochMs }
            ?: emptyList()
    }

    suspend fun saveSnapshot(snapshot: SnapshotModel): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val dir = snapshotsDir ?: error("Context unavailable")
            val safeId = sanitizeSnapshotId(snapshot.id)
            val safeSnapshot = if (safeId == snapshot.id) snapshot else snapshot.copy(id = safeId)
            val file = resolveSafeSnapshotFile(dir, safeId)
            file.writeText(encodeSnapshot(safeSnapshot))
        }
    }

    suspend fun deleteSnapshot(id: String): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val dir = snapshotsDir ?: error("Context unavailable")
            val safeId = sanitizeSnapshotId(id)
            resolveSafeSnapshotFile(dir, safeId).delete()
            Unit
        }
    }

    fun sanitizeSnapshotId(id: String): String {
        val cleaned = id.trim()
        require(cleaned.matches(SNAPSHOT_ID_REGEX)) { "Invalid snapshot id: $id" }
        return cleaned
    }

    private fun resolveSafeSnapshotFile(dir: File, safeId: String): File {
        val target = File(dir, "$safeId.json")
        require(target.canonicalPath.startsWith(dir.canonicalPath + File.separator)) {
            "Unsafe snapshot path"
        }
        return target
    }

    fun encodeSnapshot(snapshot: SnapshotModel): String = json.encodeToString(snapshot)

    fun decodeSnapshot(rawJson: String): SnapshotModel {
        val decoded = json.decodeFromString<SnapshotModel>(rawJson)
        val safeId = decoded.id.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
            .take(64)
            .ifBlank { java.util.UUID.randomUUID().toString().take(8) }
        return if (safeId == decoded.id) decoded else decoded.copy(id = safeId)
    }

    companion object {
        private val SNAPSHOT_ID_REGEX = Regex("^[A-Za-z0-9_-]{1,64}$")
    }
}
