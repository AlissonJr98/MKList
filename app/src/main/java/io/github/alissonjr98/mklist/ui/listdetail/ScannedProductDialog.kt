package io.github.alissonjr98.mklist.ui.listdetail

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.PriceComparison
import io.github.alissonjr98.mklist.domain.model.ScaleBarcodeInfo
import io.github.alissonjr98.mklist.domain.usecase.InputValidators
import io.github.alissonjr98.mklist.ui.components.Formatters
import io.github.alissonjr98.mklist.ui.components.ItemThumbnail
import io.github.alissonjr98.mklist.ui.components.accentColor
import io.github.alissonjr98.mklist.ui.components.icon
import io.github.alissonjr98.mklist.ui.components.labelRes
import io.github.alissonjr98.mklist.ui.components.shortLabelRes
import io.github.alissonjr98.mklist.ui.components.toLocalizedMessage
import io.github.alissonjr98.mklist.ui.theme.LocalIsDarkTheme

data class ScannedProductPrompt(
    val barcodeKey: String,
    val rawBarcode: String,
    val initialName: String,
    val brand: String,
    val category: ItemCategory,
    val unit: ItemUnit,
    val quantity: Double,
    val photoPath: String?,
    val initialPriceCents: Long?,
    val isUnknownProduct: Boolean,
    val scaleInfo: ScaleBarcodeInfo?,
    val priceComparison: PriceComparison?
)

@Composable
fun BarcodeLookupLoadingDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.barcode_lookup_loading_title)) },
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                Text(
                    text = stringResource(R.string.barcode_lookup_loading_message),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun ScannedProductDialog(
    prompt: ScannedProductPrompt,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        quantity: Double,
        unit: ItemUnit,
        category: ItemCategory,
        priceCents: Long?,
        photoPath: String?,
        markAsChecked: Boolean,
        scanNext: Boolean
    ) -> Unit
) {
    val resources = LocalResources.current
    val darkTheme = LocalIsDarkTheme.current

    var name by rememberSaveable(prompt.rawBarcode) { mutableStateOf(prompt.initialName) }
    var category by rememberSaveable(prompt.rawBarcode) { mutableStateOf(prompt.category) }
    var unit by rememberSaveable(prompt.rawBarcode) { mutableStateOf(prompt.unit) }
    var quantityText by rememberSaveable(prompt.rawBarcode) {
        mutableStateOf(Formatters.formatQuantity(prompt.quantity))
    }
    var priceText by rememberSaveable(prompt.rawBarcode) {
        mutableStateOf(
            prompt.initialPriceCents?.let { Formatters.formatPriceForInput(it) } ?: ""
        )
    }
    var markAsChecked by rememberSaveable(prompt.rawBarcode) { mutableStateOf(true) }
    var nameError by rememberSaveable { mutableStateOf<String?>(null) }
    var priceError by rememberSaveable { mutableStateOf<String?>(null) }

    val parsedPriceCents = remember(priceText) {
        when (val result = InputValidators.parsePriceToCents(priceText)) {
            is AppResult.Success -> result.data
            is AppResult.Error -> null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ItemThumbnail(
                    itemName = name.ifBlank { prompt.initialName },
                    category = category,
                    photoPath = prompt.photoPath,
                    size = 44.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (prompt.isUnknownProduct) {
                                R.string.barcode_new_product_title
                            } else {
                                R.string.barcode_found_title
                            }
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = prompt.rawBarcode,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Badge de etiqueta de balanca brasileira
                prompt.scaleInfo?.let { scale ->
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Scale,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.barcode_scale_detected_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                scale.totalPriceCents?.let { cents ->
                                    FilterChip(
                                        selected = parsedPriceCents == cents,
                                        onClick = {
                                            priceText = Formatters.formatPriceForInput(cents)
                                            quantityText = "1"
                                            unit = ItemUnit.UNIT
                                        },
                                        label = {
                                            Text(
                                                stringResource(
                                                    R.string.barcode_scale_as_price,
                                                    Formatters.formatCurrencyCents(cents)
                                                )
                                            )
                                        }
                                    )
                                }
                                scale.weightKg?.let { kg ->
                                    FilterChip(
                                        selected = unit == ItemUnit.KG,
                                        onClick = {
                                            quantityText = Formatters.formatQuantity(kg)
                                            unit = ItemUnit.KG
                                            priceText = ""
                                        },
                                        label = {
                                            Text(
                                                stringResource(
                                                    R.string.barcode_scale_as_weight,
                                                    Formatters.formatQuantity(kg)
                                                )
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Comparador de preco automatico se o item ja foi comprado antes
                prompt.priceComparison?.let { comparison ->
                    PriceComparisonInlineCard(
                        comparison = comparison,
                        currentTypedPriceCents = parsedPriceCents,
                        onUseLastPrice = {
                            priceText = Formatters.formatPriceForInput(comparison.lastPriceCents)
                            priceError = null
                        }
                    )
                }

                if (prompt.isUnknownProduct) {
                    Text(
                        text = stringResource(R.string.barcode_not_found_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(InputValidators.MAX_ITEM_NAME_LENGTH)
                        nameError = null
                    },
                    label = { Text(stringResource(R.string.item_editor_name_label)) },
                    placeholder = { Text(stringResource(R.string.item_editor_name_placeholder)) },
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = {
                            priceText = it.take(12)
                            priceError = null
                        },
                        label = {
                            Text(
                                stringResource(
                                    R.string.price_compare_today_input_label,
                                    Formatters.currencySymbol()
                                )
                            )
                        },
                        placeholder = { Text("0,00") },
                        singleLine = true,
                        isError = priceError != null,
                        supportingText = priceError?.let { msg -> { Text(msg) } },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier.weight(1.2f)
                    )

                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it.take(8) },
                        label = { Text(stringResource(R.string.item_editor_quantity_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.8f)
                    )
                }

                // Seletor compacto de categoria (especialmente util para produtos novos)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ItemCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(stringResource(cat.labelRes)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = null,
                                    tint = cat.accentColor(darkTheme),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ItemUnit.entries.forEach { u ->
                        FilterChip(
                            selected = unit == u,
                            onClick = { unit = u },
                            label = { Text(stringResource(u.shortLabelRes)) }
                        )
                    }
                }

                // Modo Mercado: ja adiciona marcado no carrinho
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = markAsChecked,
                        onCheckedChange = { markAsChecked = it }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.barcode_mark_in_cart_checkbox),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            fun validateAndSubmit(scanNext: Boolean) {
                val validName = when (val v = InputValidators.validateItemName(name)) {
                    is AppResult.Error -> {
                        nameError = v.error.toLocalizedMessage(resources)
                        return
                    }
                    is AppResult.Success -> v.data
                }
                val validPrice = when (val p = InputValidators.parsePriceToCents(priceText)) {
                    is AppResult.Error -> {
                        priceError = p.error.toLocalizedMessage(resources)
                        return
                    }
                    is AppResult.Success -> p.data
                }
                val parsedQty = InputValidators.parseQuantity(quantityText) ?: 1.0
                val validQty = when (val q = InputValidators.validateQuantity(parsedQty)) {
                    is AppResult.Error -> 1.0
                    is AppResult.Success -> q.data
                }
                onConfirm(
                    validName,
                    validQty,
                    unit,
                    category,
                    validPrice,
                    prompt.photoPath,
                    markAsChecked,
                    scanNext
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { validateAndSubmit(scanNext = true) }) {
                    Text(stringResource(R.string.barcode_save_and_next))
                }
                Button(onClick = { validateAndSubmit(scanNext = false) }) {
                    Text(stringResource(R.string.action_add))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
