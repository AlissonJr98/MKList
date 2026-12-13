package io.github.alissonjr98.mklist.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.alissonjr98.mklist.ui.theme.MKListTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EmptyStateAccessibilityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun emptyState_displaysAccessibleActionButton() {
        var clicked = false
        composeRule.setContent {
            MKListTheme(dynamicColor = false) {
                EmptyState(
                    icon = Icons.Rounded.ShoppingBasket,
                    title = "Sem listas",
                    subtitle = "Crie sua primeira lista",
                    actionLabel = "Nova lista",
                    onActionClick = { clicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Sem listas").assertIsDisplayed()
        composeRule.onNodeWithText("Nova lista")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(40.dp)
            .performClick()

        assertTrue(clicked)
    }
}
