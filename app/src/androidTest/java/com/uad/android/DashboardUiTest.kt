package com.uad.android

import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DashboardUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeDashboardDisplaysDeviceInfoAndVendorDebloatSelector() {
        val expectedDevice = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
        composeRule.onNodeWithText(expectedDevice).assertIsDisplayed()

        composeRule.onAllNodes(hasScrollToIndexAction()).onFirst()
            .performScrollToNode(hasText("Safe Debloat by Vendor"))
        composeRule.onNodeWithText("Safe Debloat by Vendor").assertIsDisplayed()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("for OPPO", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Vivo").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("for Vivo", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("for Vivo", substring = true)
            .assertIsDisplayed()

        composeRule.onAllNodes(hasScrollToIndexAction())[1]
            .performScrollToNode(hasText("OnePlus"))
        composeRule.onNodeWithText("OnePlus").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("for OnePlus", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("for OnePlus", substring = true)
            .assertIsDisplayed()
    }
}
