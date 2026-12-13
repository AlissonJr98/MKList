package io.github.alissonjr98.mklist.ui.listdetail

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.usecase.InputValidators
import io.github.alissonjr98.mklist.ui.components.Formatters
import io.github.alissonjr98.mklist.ui.components.toLocalizedMessage
import io.github.alissonjr98.mklist.ui.theme.LocalIsDarkTheme
import io.github.alissonjr98.mklist.ui.theme.SuccessGreenDark
import io.github.alissonjr98.mklist.ui.theme.SuccessGreenLight
import io.github.alissonjr98.mklist.ui.theme.WarningAmberDark
import io.github.alissonjr98.mklist.ui.theme.WarningAmberLight
import kotlin.math.abs

@Composable
fun BudgetSummaryCard(
    budgetCents: Long?,
    spentCents: Long,
    remainingCents: Long?,
    usageRatio: Float,
    usesCheckedOnly: Boolean,
    onToggleMode: () -> Unit,
    onEditBudget: () -> Unit,
    modifier: Modifier = Modifier
) {
    val darkTheme = LocalIsDarkTheme.current

    if (budgetCents == null) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.Start
        ) {
            AssistChip(
                onClick = onEditBudget,
                label = { Text(stringResource(R.string.budget_set_action)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }
        return
    }

    val isExceeded = usageRatio > 1.0f
    val isWarning = usageRatio >= 0.80f && !isExceeded
    val targetColor = when {
        isExceeded -> MaterialTheme.colorScheme.error
        isWarning -> if (darkTheme) WarningAmberDark else WarningAmberLight
        else -> if (darkTheme) SuccessGreenDark else SuccessGreenLight
    }
    val progressColor by animateColorAsState(targetValue = targetColor, label = "budgetColor")
    val animatedProgress by animateFloatAsState(
        targetValue = usageRatio.coerceIn(0f, 1f),
        label = "budgetProgress"
    )
    val percent = (usageRatio * 100f).toInt()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isExceeded) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isExceeded || isWarning) Icons.Rounded.Warning else Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = progressColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            R.string.budget_header_label,
                            Formatters.formatCurrencyCents(budgetCents)
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val remaining = remainingCents ?: 0L
                    Text(
                        text = if (remaining >= 0L) {
                            stringResource(R.string.budget_remaining_label, Formatters.formatCurrencyCents(remaining))
                        } else {
                            stringResource(R.string.budget_exceeded_label, Formatters.formatCurrencyCents(abs(remaining)))
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = progressColor
                    )
                }
                FilterChip(
                    selected = usesCheckedOnly,
                    onClick = onToggleMode,
                    label = {
                        Text(
                            text = stringResource(
                                if (usesCheckedOnly) R.string.budget_mode_cart
                                else R.string.budget_mode_list
                            ),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
                IconButton(onClick = onEditBudget) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.budget_edit_cd)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = progressColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(
                        R.string.budget_spent_label,
                        Formatters.formatCurrencyCents(spentCents)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = when {
                        isExceeded -> stringResource(R.string.budget_status_exceeded, percent)
                        isWarning -> stringResource(R.string.budget_status_near_limit, percent)
                        else -> "$percent%"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = progressColor
                )
            }
        }
    }
}

@Composable
fun BudgetEditorDialog(
    currentBudgetCents: Long?,
    onSave: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val resources = LocalResources.current
    var text by rememberSaveable(currentBudgetCents) {
        mutableStateOf(Formatters.formatPriceForInput(currentBudgetCents))
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (text.isBlank()) {
            onSave(null)
            return
        }
        when (val res = InputValidators.parsePriceToCents(text)) {
            is AppResult.Success -> {
                val cents = res.data
                if (cents != null && cents <= 0L) {
                    errorMessage = resources.getString(R.string.error_invalid_price)
                } else {
                    onSave(cents)
                }
            }
            is AppResult.Error -> {
                errorMessage = res.error.toLocalizedMessage(resources)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.budget_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.budget_dialog_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.budget_input_label)) },
                    placeholder = { Text(stringResource(R.string.item_editor_price_placeholder)) },
                    prefix = { Text("${Formatters.currencySymbol()} ") },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { msg -> { Text(msg) } },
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
            TextButton(onClick = { submit() }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            Row {
                if (currentBudgetCents != null) {
                    TextButton(onClick = { onSave(null) }) {
                        Text(
                            text = stringResource(R.string.budget_remove_action),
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
