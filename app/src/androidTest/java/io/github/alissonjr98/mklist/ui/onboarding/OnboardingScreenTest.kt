package io.github.alissonjr98.mklist.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.ui.theme.MKListTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OnboardingScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun onboarding_advancesThroughThreePagesAndFinishes() {
        var finished = false
        val activity = composeRule.activity

        composeRule.setContent {
            MKListTheme(dynamicColor = false) {
                OnboardingScreen(onFinish = { finished = true })
            }
        }

        val nextText = activity.getString(R.string.onboarding_next)
        val startText = activity.getString(R.string.onboarding_start)

        composeRule.onNodeWithText(activity.getString(R.string.onboarding_page1_title))
            .assertIsDisplayed()
        composeRule.onNodeWithText(nextText)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        composeRule.onNodeWithText(activity.getString(R.string.onboarding_page2_title))
            .assertIsDisplayed()
        composeRule.onNodeWithText(nextText).performClick()

        composeRule.onNodeWithText(activity.getString(R.string.onboarding_page3_title))
            .assertIsDisplayed()
        composeRule.onNodeWithText(startText)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(finished)
    }

    @Test
    fun onboarding_skipButtonCompletesImmediately() {
        var finished = false
        val activity = composeRule.activity

        composeRule.setContent {
            MKListTheme(dynamicColor = false) {
                OnboardingScreen(onFinish = { finished = true })
            }
        }

        composeRule.onNodeWithText(activity.getString(R.string.onboarding_skip))
            .performClick()

        assertTrue(finished)
    }
}
