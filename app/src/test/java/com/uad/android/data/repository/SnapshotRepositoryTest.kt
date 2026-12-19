package com.uad.android.data.repository

import com.uad.android.data.model.SnapshotModel
import com.uad.android.data.model.SnapshotPackageItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class SnapshotRepositoryTest {

    private val repository = SnapshotRepository()

    @Test
    fun `encode and decode snapshot round trip preserves all fields`() {
        val original = SnapshotModel(
            id = "abc12345",
            name = "Pre-OTA Backup",
            createdAtEpochMs = 1765960000000L,
            deviceModel = "Pixel 9",
            androidVersion = "16",
            packages = listOf(
                SnapshotPackageItem("com.samsung.android.bixby.agent", "Bixby Voice", "UNINSTALLED"),
                SnapshotPackageItem("com.android.stk", "SIM Toolkit", "DISABLED")
            )
        )

        val encoded = repository.encodeSnapshot(original)
        val decoded = repository.decodeSnapshot(encoded)

        assertEquals(original, decoded)
    }

    @Test
    fun `malicious snapshot id is sanitized against path traversal`() {
        val raw = """
            {
              "id": "../../etc/passwd",
              "name": "Malicious",
              "createdAtEpochMs": 1765960000000,
              "deviceModel": "Test",
              "androidVersion": "16",
              "packages": []
            }
        """.trimIndent()

        val decoded = repository.decodeSnapshot(raw)
        assertFalse(decoded.id.contains(".."))
        assertFalse(decoded.id.contains("/"))

        assertThrows(IllegalArgumentException::class.java) {
            repository.sanitizeSnapshotId("../../evil")
        }
    }
}
