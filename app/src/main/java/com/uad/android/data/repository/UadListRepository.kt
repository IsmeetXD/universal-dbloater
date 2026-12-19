package com.uad.android.data.repository

import android.content.Context
import com.uad.android.data.model.UadListEntry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Loads and caches the UAD-ng `uad_lists.json` package classification database.
 */
class UadListRepository(
    private val context: Context? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Volatile
    private var cachedMap: Map<String, UadListEntry>? = null

    suspend fun getUadLists(forceReload: Boolean = false): Map<String, UadListEntry> {
        if (!forceReload) {
            cachedMap?.let { return it }
        }
        if (context == null) return emptyMap()
        return withContext(ioDispatcher) {
            val loaded = loadFromDiskOrAssets()
            cachedMap = loaded
            loaded
        }
    }

    fun parseJson(inputStream: InputStream): Map<String, UadListEntry> {
        val text = inputStream.bufferedReader().use { it.readText() }
        return parseJsonString(text)
    }

    fun parseJsonString(rawJson: String): Map<String, UadListEntry> {
        if (rawJson.isBlank()) return emptyMap()
        return json.decodeFromString<Map<String, UadListEntry>>(rawJson)
    }

    private fun loadFromDiskOrAssets(): Map<String, UadListEntry> {
        val ctx = context ?: return emptyMap()
        val cachedFile = File(ctx.filesDir, CACHED_FILE_NAME)
        if (cachedFile.exists() && cachedFile.length() > 0L) {
            runCatching {
                cachedFile.inputStream().use { return parseJson(it) }
            }
        }
        return ctx.assets.open(ASSET_FILE_NAME).use { parseJson(it) }
    }

    /**
     * Fetches the latest `uad_lists.json` from UAD-ng GitHub and caches it locally.
     */
    suspend fun syncFromRemote(): Result<Int> = withContext(ioDispatcher) {
        val ctx = context ?: return@withContext Result.failure(IllegalStateException("Context unavailable"))
        runCatching {
            val url = URL(REMOTE_UAD_LIST_URL)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                requestMethod = "GET"
                instanceFollowRedirects = false
            }
            try {
                val status = connection.responseCode
                require(status in 200..299) { "HTTP $status while fetching UAD list" }
                val raw = connection.inputStream.use { stream ->
                    val bytes = ByteArray(16 * 1024)
                    val out = java.io.ByteArrayOutputStream()
                    var total = 0L
                    while (true) {
                        val read = stream.read(bytes)
                        if (read == -1) break
                        total += read
                        require(total <= MAX_REMOTE_BYTES) { "Remote UAD list exceeded size limit" }
                        out.write(bytes, 0, read)
                    }
                    out.toString(Charsets.UTF_8.name())
                }
                val parsed = parseJsonString(raw)
                require(parsed.isNotEmpty()) { "Downloaded UAD list was empty" }
                val targetFile = File(ctx.filesDir, CACHED_FILE_NAME)
                val tempFile = File(ctx.filesDir, "$CACHED_FILE_NAME.tmp")
                tempFile.writeText(raw)
                if (!tempFile.renameTo(targetFile)) {
                    targetFile.writeText(raw)
                    tempFile.delete()
                }
                cachedMap = parsed
                parsed.size
            } finally {
                connection.disconnect()
            }
        }
    }

    companion object {
        const val ASSET_FILE_NAME = "uad_lists.json"
        const val CACHED_FILE_NAME = "uad_lists_cached.json"
        const val MAX_REMOTE_BYTES = 16L * 1024L * 1024L
        const val REMOTE_UAD_LIST_URL =
            "https://raw.githubusercontent.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation/main/resources/assets/uad_lists.json"
    }
}
