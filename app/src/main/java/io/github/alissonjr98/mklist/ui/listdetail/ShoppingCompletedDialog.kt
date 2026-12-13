package io.github.alissonjr98.mklist.ui.listdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.usecase.InputValidators
import io.github.alissonjr98.mklist.ui.components.Formatters
import io.github.alissonjr98.mklist.ui.theme.LocalIsDarkTheme
import io.github.alissonjr98.mklist.ui.theme.SuccessGreenDark
import io.github.alissonjr98.mklist.ui.theme.SuccessGreenLight
import kotlin.math.roundToLong

/**
 * Dialogo de Desconto / Clube de Vantagens (valor fixo em R$ ou porcentagem % sobre o total).
 */
@Composable
fun DiscountEditorDialog(
    currentDiscountCents: Long,
    referenceTotalCents: Long,
    onSaveDiscount: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    var isPercent by rememberSaveable { mutableStateOf(false) }
    var inputText by rememberSaveable {
        mutableStateOf(if (currentDiscountCents > 0L) Formatters.formatPriceForInput(currentDiscountCents) else "")
    }

    val calculatedDiscountCents = remember(inputText, isPercent, referenceTotalCents) {
        if (inputText.isBlank()) return@remember 0L
        if (isPercent) {
            val pct = InputValidators.parseQuantity(inputText)?.coerceIn(0.0, 100.0) ?: return@remember 0L
            ((referenceTotalCents * pct) / 100.0).roundToLong().coerceAtLeast(0L)
        } else {
            ((InputValidators.parsePriceToCents(inputText) as? AppResult.Success)?.data ?: 0L).coerceAtLeast(0L)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.LocalOffer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
        },
        title = { Text(stringResource(R.string.discount_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.discount_dialog_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !isPercent,
                        onClick = {
                            isPercent = false
                            inputText = ""
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text(stringResource(R.string.discount_mode_fixed, Formatters.currencySymbol(locale)))
                    }
                    SegmentedButton(
                        selected = isPercent,
                        onClick = {
                            isPercent = true
                            inputText = ""
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text(stringResource(R.string.discount_mode_percent))
                    }
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it.take(10) },
                    label = {
                        Text(
                            if (isPercent) {
                                stringResource(R.string.discount_percent_label)
                            } else {
                                stringResource(R.string.discount_fixed_label, Formatters.currencySymbol(locale))
                            }
                        )
                    },
                    placeholder = { Text(if (isPercent) "5" else "15,00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                if (calculatedDiscountCents > 0L) {
                    Text(
                        text = stringResource(
                            R.string.discount_preview_label,
                            Formatters.formatCurrencyCents(calculatedDiscountCents, locale),
                            Formatters.formatCurrencyCents(
                                (referenceTotalCents - calculatedDiscountCents).coerceAtLeast(0L),
                                locale
                            )
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSaveDiscount(calculatedDiscountCents) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (currentDiscountCents > 0L) {
                    TextButton(onClick = { onSaveDiscount(0L) }) {
                        Text(
                            text = stringResource(R.string.action_clear),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    )
}

/**
 * Resumo comemorativo exibido quando o usuario marca 100% dos itens da lista.
 */
@Composable
fun ShoppingCompletedDialog(
    listName: String,
    itemsCount: Int,
    finalSpentCents: Long,
    discountCents: Long,
    budgetCents: Long?,
    onFinishAndSaveHistory: () -> Unit,
    onKeepInList: () -> Unit
) {
    val darkTheme = LocalIsDarkTheme.current
    val successColor = if (darkTheme) SuccessGreenDark else SuccessGreenLight

    AlertDialog(
        onDismissRequest = onKeepInList,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Celebration,
                contentDescription = null,
                tint = successColor,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.completed_summary_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.completed_summary_subtitle, listName, itemsCount),
                    style = MaterialTheme.typography.bodyMedium
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = successColor.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (finalSpentCents > 0L) {
                            Text(
                                text = stringResource(
                                    R.string.completed_summary_total,
                                    Formatters.formatCurrencyCents(finalSpentCents)
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = successColor
                            )
                        }
                        if (discountCents > 0L) {
                            Text(
                                text = stringResource(
                                    R.string.completed_summary_discount,
                                    Formatters.formatCurrencyCents(discountCents)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (budgetCents != null && budgetCents > 0L) {
                            val diff = budgetCents - finalSpentCents
                            val budgetText = if (diff >= 0L) {
                                stringResource(
                                    R.string.completed_summary_under_budget,
                                    Formatters.formatCurrencyCents(diff)
                                )
                            } else {
                                stringResource(
                                    R.string.completed_summary_over_budget,
                                    Formatters.formatCurrencyCents(-diff)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = budgetText,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (diff >= 0L) successColor else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onFinishAndSaveHistory) {
                Text(stringResource(R.string.completed_summary_save_history))
            }
        },
        dismissButton = {
            TextButton(onClick = onKeepInList) {
                Text(stringResource(R.string.completed_summary_keep_list))
            }
        }
    )
}
