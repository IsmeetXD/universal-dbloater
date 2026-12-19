package com.uad.android.data.repository

import com.uad.android.data.model.SafetyTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UadListRepositoryTest {

    private val repository = UadListRepository()

    @Test
    fun `parses all safety tiers and metadata accurately`() {
        val sampleJson = """
            {
              "com.samsung.android.bixby.agent": {
                "list": "Oem",
                "description": "Bixby Voice assistant.",
                "dependencies": ["com.samsung.android.bixby.service"],
                "neededBy": [],
                "labels": ["Assistant"],
                "removal": "Recommended"
              },
              "com.android.systemui": {
                "list": "Aosp",
                "description": "System UI",
                "removal": "Unsafe"
              },
              "com.android.stk": {
                "list": "Aosp",
                "description": "SIM Toolkit",
                "removal": "Advanced"
              },
              "com.google.android.gms": {
                "list": "Google",
                "description": "Play Services",
                "removal": "Expert"
              },
              "com.example.mystery": {
                "list": "Misc",
                "description": "Unknown tier",
                "removal": "SomethingElse"
              }
            }
        """.trimIndent()

        val parsed = repository.parseJsonString(sampleJson)
        assertEquals(5, parsed.size)

        val bixby = parsed.getValue("com.samsung.android.bixby.agent")
        assertEquals(SafetyTier.RECOMMENDED, bixby.safetyTier)
        assertEquals("Safe to Remove", bixby.safetyTier.badgeLabel)
        assertEquals(listOf("com.samsung.android.bixby.service"), bixby.dependencies)

        val sysUi = parsed.getValue("com.android.systemui")
        assertEquals(SafetyTier.UNSAFE, sysUi.safetyTier)
        assertEquals("Do Not Remove", sysUi.safetyTier.badgeLabel)

        assertEquals(SafetyTier.ADVANCED, parsed.getValue("com.android.stk").safetyTier)
        assertEquals(SafetyTier.EXPERT, parsed.getValue("com.google.android.gms").safetyTier)
        assertEquals(SafetyTier.UNLISTED, parsed.getValue("com.example.mystery").safetyTier)
    }

    @Test
    fun `blank json returns empty map`() {
        assertTrue(repository.parseJsonString("   ").isEmpty())
    }

    @Test
    fun `bundled uad_lists asset parses full upstream database`() {
        val assetFile = java.io.File("src/main/assets/uad_lists.json").takeIf { it.exists() }
            ?: java.io.File("app/src/main/assets/uad_lists.json")
        assertTrue("Expected bundled uad_lists.json to exist", assetFile.exists())
        val parsed = repository.parseJsonString(assetFile.readText())
        assertTrue("Expected > 5000 UAD entries, got ${parsed.size}", parsed.size > 5000)
    }
}
