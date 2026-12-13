package io.github.alissonjr98.mklist.ui.listdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.model.PriceComparison
import io.github.alissonjr98.mklist.domain.model.PriceTrend
import io.github.alissonjr98.mklist.domain.usecase.InputValidators
import io.github.alissonjr98.mklist.ui.components.Formatters
import io.github.alissonjr98.mklist.ui.components.ItemThumbnail
import io.github.alissonjr98.mklist.ui.components.toLocalizedMessage
import io.github.alissonjr98.mklist.ui.theme.LocalIsDarkTheme
import io.github.alissonjr98.mklist.ui.theme.SuccessGreenDark
import io.github.alissonjr98.mklist.ui.theme.SuccessGreenLight
import kotlin.math.abs

/**
 * Card comparativo inline (usado dentro do Editor de Item e dentro do Pop-up de Comparacao).
 */
@Composable
fun PriceComparisonInlineCard(
    comparison: PriceComparison,
    currentTypedPriceCents: Long?,
    onUseLastPrice: (() -> Unit)? = null,
    onViewTimeline: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val darkTheme = LocalIsDarkTheme.current
    val locale = LocalLocale.current.platformLocale
    val delta = currentTypedPriceCents?.takeIf { it > 0L }?.let { comparison.compareWith(it) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.price_compare_previous_header),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = if (!comparison.lastSupermarketName.isNullOrBlank()) {
                    stringResource(
                        R.string.price_compare_last_detail_with_market,
                        Formatters.formatDateTime(comparison.lastRecordedAtEpochMs),
                        comparison.lastSupermarketName,
                        Formatters.formatCurrencyCents(comparison.lastPriceCents)
                    )
                } else {
                    stringResource(
                        R.string.price_compare_last_detail,
                        Formatters.formatDateTime(comparison.lastRecordedAtEpochMs),
                        Formatters.formatCurrencyCents(comparison.lastPriceCents)
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )

            if (comparison.recordsCount > 1 && comparison.lowestPriceCents < comparison.lastPriceCents) {
                Text(
                    text = if (!comparison.lowestSupermarketName.isNullOrBlank()) {
                        stringResource(
                            R.string.price_compare_lowest_detail_with_market,
                            Formatters.formatCurrencyCents(comparison.lowestPriceCents),
                            comparison.lowestSupermarketName
                        )
                    } else {
                        stringResource(
                            R.string.price_compare_lowest_detail,
                            Formatters.formatCurrencyCents(comparison.lowestPriceCents)
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                )
            }

            if (delta != null) {
                val (badgeColor, icon, text) = when (delta.trend) {
                    PriceTrend.UP -> Triple(
                        MaterialTheme.colorScheme.error,
                        Icons.AutoMirrored.Rounded.TrendingUp,
                        stringResource(
                            R.string.price_compare_went_up,
                            Formatters.formatCurrencyCents(abs(delta.diffCents)),
                            String.format(locale, "%.1f", delta.percentChange)
                        )
                    )
                    PriceTrend.DOWN -> Triple(
                        if (darkTheme) SuccessGreenDark else SuccessGreenLight,
                        Icons.AutoMirrored.Rounded.TrendingDown,
                        stringResource(
                            R.string.price_compare_went_down,
                            Formatters.formatCurrencyCents(abs(delta.diffCents)),
                            String.format(locale, "%.1f", delta.percentChange)
                        )
                    )
                    PriceTrend.SAME -> Triple(
                        MaterialTheme.colorScheme.primary,
                        Icons.AutoMirrored.Rounded.TrendingFlat,
                        stringResource(R.string.price_compare_same)
                    )
                }

                Surface(
                    color = badgeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelLarge,
                            color = badgeColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if ((onUseLastPrice != null && currentTypedPriceCents != comparison.lastPriceCents) ||
                (onViewTimeline != null && comparison.recordsCount > 0)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (onViewTimeline != null && comparison.recordsCount > 0) {
                        TextButton(onClick = onViewTimeline) {
                            Text(stringResource(R.string.price_timeline_view_button))
                        }
                    }
                    if (onUseLastPrice != null && currentTypedPriceCents != comparison.lastPriceCents) {
                        TextButton(onClick = onUseLastPrice) {
                            Text(
                                stringResource(
                                    R.string.price_compare_use_last,
                                    Formatters.formatCurrencyCents(comparison.lastPriceCents)
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pop-up exibido quando o usuario pega um item que ja foi comprado antes,
 * mostrando o valor da compra anterior e comparando se subiu ou diminuiu.
 */
@Composable
fun PriceComparisonPopupDialog(
    popup: PendingPriceComparisonPopup,
    onConfirm: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val resources = LocalResources.current
    val darkTheme = LocalIsDarkTheme.current
    var priceText by rememberSaveable(popup.itemName) {
        mutableStateOf(Formatters.formatPriceForInput(popup.comparison.lastPriceCents))
    }
    var priceError by remember { mutableStateOf<String?>(null) }

    val parsedCents = remember(priceText) {
        when (val res = InputValidators.parsePriceToCents(priceText)) {
            is AppResult.Success -> res.data
            is AppResult.Error -> null
        }
    }

    fun submit() {
        when (val res = InputValidators.parsePriceToCents(priceText)) {
            is AppResult.Success -> onConfirm(res.data)
            is AppResult.Error -> priceError = res.error.toLocalizedMessage(resources)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ItemThumbnail(
                    itemName = popup.itemName,
                    category = popup.category,
                    photoPath = popup.photoPath,
                    darkTheme = darkTheme,
                    size = 40.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.price_popup_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = popup.itemName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PriceComparisonInlineCard(
                    comparison = popup.comparison,
                    currentTypedPriceCents = parsedCents
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = it
                        priceError = null
                    },
                    label = { Text(stringResource(R.string.price_popup_today_label)) },
                    prefix = { Text("${Formatters.currencySymbol()} ") },
                    singleLine = true,
                    isError = priceError != null,
                    supportingText = priceError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { submit() }) {
                Text(stringResource(R.string.price_popup_confirm_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
