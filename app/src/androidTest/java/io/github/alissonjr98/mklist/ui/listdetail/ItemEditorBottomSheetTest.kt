package io.github.alissonjr98.mklist.ui.listdetail

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.ui.theme.MKListTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ItemEditorBottomSheetTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun itemEditor_validatesEmptyNameAndSavesValidItem() {
        var savedName: String? = null
        var savedCategory: ItemCategory? = null
        val activity = composeRule.activity

        val suggestions = listOf(
            ItemHistoryEntry(
                id = 1L,
                normalizedName = "banana prata",
                displayName = "Banana Prata",
                lastCategory = ItemCategory.PRODUCE,
                lastUnit = ItemUnit.KG,
                lastPriceCents = 690L,
                usageCount = 3,
                lastUsedEpochMs = 1000L
            )
        )

        composeRule.setContent {
            MKListTheme(dynamicColor = false) {
                ItemEditorBottomSheet(
                    editingItem = null,
                    suggestions = suggestions,
                    onNameQueryChange = {},
                    onDismiss = {},
                    onSave = { _, name, _, _, category, _, _, _, _, _ ->
                        savedName = name
                        savedCategory = category
                    }
                )
            }
        }

        // Tentar salvar vazio deve mostrar erro inline
        composeRule.onNodeWithText(activity.getString(R.string.action_save)).performClick()
        composeRule.onNodeWithText(activity.getString(R.string.error_item_name_empty))
            .assertIsDisplayed()

        // Tocar na sugestao preenche nome e categoria automaticamente
        composeRule.onNodeWithText("Banana Prata").performClick()
        composeRule.onNodeWithText(activity.getString(R.string.action_save)).performClick()

        assertEquals("Banana Prata", savedName)
        assertEquals(ItemCategory.PRODUCE, savedCategory)
    }

    @Test
    fun itemEditor_allowsTypingManualItem() {
        var savedName: String? = null
        val activity = composeRule.activity

        composeRule.setContent {
            MKListTheme(dynamicColor = false) {
                ItemEditorBottomSheet(
                    editingItem = null,
                    suggestions = emptyList(),
                    onNameQueryChange = {},
                    onDismiss = {},
                    onSave = { _, name, _, _, _, _, _, _, _, _ ->
                        savedName = name
                    }
                )
            }
        }

        composeRule.onNodeWithText(activity.getString(R.string.item_editor_name_label))
            .performTextInput("Café")
        composeRule.onNodeWithText(activity.getString(R.string.action_save)).performClick()

        assertEquals("Café", savedName)
    }
}
