package io.github.alissonjr98.mklist.ui.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EggAlt
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.Soap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit

@get:StringRes
val ItemCategory.labelRes: Int
    get() = when (this) {
        ItemCategory.PRODUCE -> R.string.category_produce
        ItemCategory.BAKERY -> R.string.category_bakery
        ItemCategory.BUTCHER -> R.string.category_butcher
        ItemCategory.DAIRY -> R.string.category_dairy
        ItemCategory.BEVERAGES -> R.string.category_beverages
        ItemCategory.GROCERY -> R.string.category_grocery
        ItemCategory.FROZEN -> R.string.category_frozen
        ItemCategory.CLEANING -> R.string.category_cleaning
        ItemCategory.HYGIENE -> R.string.category_hygiene
        ItemCategory.PET -> R.string.category_pet
        ItemCategory.OTHER -> R.string.category_other
    }

val ItemCategory.icon: ImageVector
    get() = when (this) {
        ItemCategory.PRODUCE -> Icons.Rounded.Eco
        ItemCategory.BAKERY -> Icons.Rounded.BakeryDining
        ItemCategory.BUTCHER -> Icons.Rounded.SetMeal
        ItemCategory.DAIRY -> Icons.Rounded.EggAlt
        ItemCategory.BEVERAGES -> Icons.Rounded.LocalBar
        ItemCategory.GROCERY -> Icons.Rounded.Inventory2
        ItemCategory.FROZEN -> Icons.Rounded.AcUnit
        ItemCategory.CLEANING -> Icons.Rounded.CleaningServices
        ItemCategory.HYGIENE -> Icons.Rounded.Soap
        ItemCategory.PET -> Icons.Rounded.Pets
        ItemCategory.OTHER -> Icons.Rounded.Category
    }

fun ItemCategory.accentColor(darkTheme: Boolean): Color = if (darkTheme) {
    when (this) {
        ItemCategory.PRODUCE -> Color(0xFF7CE09B)
        ItemCategory.BAKERY -> Color(0xFFF6C077)
        ItemCategory.BUTCHER -> Color(0xFFF28B82)
        ItemCategory.DAIRY -> Color(0xFF8AB4F8)
        ItemCategory.BEVERAGES -> Color(0xFFC58AF9)
        ItemCategory.GROCERY -> Color(0xFFFDD663)
        ItemCategory.FROZEN -> Color(0xFF78D9EC)
        ItemCategory.CLEANING -> Color(0xFF74C69D)
        ItemCategory.HYGIENE -> Color(0xFFF48FB1)
        ItemCategory.PET -> Color(0xFFBCAAA4)
        ItemCategory.OTHER -> Color(0xFFB0BEC5)
    }
} else {
    when (this) {
        ItemCategory.PRODUCE -> Color(0xFF1E7E45)
        ItemCategory.BAKERY -> Color(0xFFB45309)
        ItemCategory.BUTCHER -> Color(0xFFB91C1C)
        ItemCategory.DAIRY -> Color(0xFF1D4ED8)
        ItemCategory.BEVERAGES -> Color(0xFF7E22CE)
        ItemCategory.GROCERY -> Color(0xFFA16207)
        ItemCategory.FROZEN -> Color(0xFF0E7490)
        ItemCategory.CLEANING -> Color(0xFF0F766E)
        ItemCategory.HYGIENE -> Color(0xFFBE185D)
        ItemCategory.PET -> Color(0xFF6D4C41)
        ItemCategory.OTHER -> Color(0xFF475569)
    }
}

@get:StringRes
val ItemUnit.shortLabelRes: Int
    get() = when (this) {
        ItemUnit.UNIT -> R.string.unit_unit
        ItemUnit.KG -> R.string.unit_kg
        ItemUnit.GRAM -> R.string.unit_gram
        ItemUnit.LITER -> R.string.unit_liter
        ItemUnit.ML -> R.string.unit_ml
        ItemUnit.PACK -> R.string.unit_pack
        ItemUnit.BOX -> R.string.unit_box
    }
