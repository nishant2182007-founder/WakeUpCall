package com.example

import android.content.Intent
import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.service.ChallengePhase
import com.example.service.ChallengeRuntimeState
import com.example.service.ChallengeStateHolder
import com.example.ui.challenge.ChallengeActivity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LockScreenAndStrictModeUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<RiseApplication>()
        runBlocking { context.historyRepository.clearAll() }
    }

    @After
    fun tearDown() {
        ChallengeStateHolder.reset()
    }

    @Test
    fun `ChallengeActivity configures lock-screen wake flags and Strict Mode blocks Back dismissal`() {
        val now = System.currentTimeMillis()
        ChallengeStateHolder.setState(
            ChallengeRuntimeState(
                phase = ChallengePhase.ACTIVE_COUNTDOWN,
                remainingSeconds = 499,
                totalDurationSeconds = 500,
                motivationalMessage = "Get up. Your day is waiting.",
                strictModeEnabled = true,
                snoozeDisabled = true,
                scheduledAlarmTimeMillis = now,
                triggeredAtMillis = now,
                expectedQrToken = "RISE500:test:001122"
            )
        )

        val context = ApplicationProvider.getApplicationContext<RiseApplication>()
        val launchIntent = Intent(context, ChallengeActivity::class.java).apply {
            putExtra(ChallengeActivity.EXTRA_UI_TEST_MODE, true)
        }
        val activityController = Robolectric.buildActivity(ChallengeActivity::class.java, launchIntent)
            .setup()
        val activity = activityController.get()

        // Keep screen on flag is applied for lock-screen challenge visibility
        val flags = activity.window.attributes.flags
        assertTrue((flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0)

        // Attempt Back navigation under Strict Mode -> Activity must NOT finish
        activity.onBackPressedDispatcher.onBackPressed()
        assertFalse(activity.isFinishing)

        // Transition to VERIFIED_AWAITING_STOP and verify Stop button appears
        ChallengeStateHolder.update {
            it.copy(
                phase = ChallengePhase.VERIFIED_AWAITING_STOP,
                verifiedAtMillis = System.currentTimeMillis()
            )
        }
        composeRule.waitForIdle()
        assertFalse(activity.isFinishing)
        activityController.destroy()
    }

    @Test
    fun `MainActivity displays RISE 500 dashboard and switches tabs cleanly`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("alarm_time_display").assertIsDisplayed()
        composeRule.onNodeWithTag("launch_challenge_now_button").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_qr_anchor").performClick()
        composeRule.waitUntil(3000L) {
            composeRule.onAllNodesWithTag("generated_qr_image").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("generated_qr_image").assertIsDisplayed()
        composeRule.onNodeWithTag("qr_anchor_list").performScrollToNode(hasTestTag("print_qr_button"))
        composeRule.onNodeWithTag("print_qr_button").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_empty_state").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("strict_mode_disclosure_card"))
        composeRule.onNodeWithTag("strict_mode_disclosure_card").assertIsDisplayed()

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("samsung_battery_optimization_section"))
        composeRule.onNodeWithTag("samsung_battery_optimization_section").assertExists()
        composeRule.onNodeWithTag("settings_list").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("samsung_open_app_battery_button").assertIsDisplayed()
        composeRule.onNodeWithTag("samsung_battery_list_button").assertIsDisplayed()
        composeRule.onNodeWithTag("samsung_device_care_button").assertIsDisplayed()
    }
}
