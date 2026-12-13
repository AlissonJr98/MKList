package io.github.alissonjr98.mklist.ui.listdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.usecase.InputValidators
import io.github.alissonjr98.mklist.ui.components.Formatters
import io.github.alissonjr98.mklist.ui.components.shortLabelRes
import io.github.alissonjr98.mklist.ui.theme.LocalIsDarkTheme
import io.github.alissonjr98.mklist.ui.theme.SuccessGreenDark
import io.github.alissonjr98.mklist.ui.theme.SuccessGreenLight
import kotlin.math.roundToLong

enum class CompareUnitMode { WEIGHT_KG_G, VOLUME_L_ML, COUNT_UNIT }

data class UnitPriceComparisonResult(
    val unitPriceCentsA: Long,
    val unitPriceCentsB: Long,
    val winner: Int, // 0 = empate, 1 = A, 2 = B
    val savingsPercent: Double
)

object UnitPriceCalculator {
    /**
     * Calcula o preco normalizado por unidade base (por 1 kg, por 1 L ou por 1 un).
     */
    fun compare(
        priceCentsA: Long,
        amountA: Double,
        isSubUnitA: Boolean, // true para g ou ml (divide por 1000)
        priceCentsB: Long,
        amountB: Double,
        isSubUnitB: Boolean
    ): UnitPriceComparisonResult? {
        if (priceCentsA <= 0L || priceCentsB <= 0L || amountA <= 0.0 || amountB <= 0.0) return null
        val baseQtyA = if (isSubUnitA) amountA / 1000.0 else amountA
        val baseQtyB = if (isSubUnitB) amountB / 1000.0 else amountB
        if (baseQtyA <= 0.0 || baseQtyB <= 0.0) return null

        val perBaseA = priceCentsA.toDouble() / baseQtyA
        val perBaseB = priceCentsB.toDouble() / baseQtyB
        val roundedA = perBaseA.roundToLong()
        val roundedB = perBaseB.roundToLong()

        val (winner, savings) = when {
            roundedA < roundedB -> 1 to ((perBaseB - perBaseA) / perBaseB * 100.0)
            roundedB < roundedA -> 2 to ((perBaseA - perBaseB) / perBaseA * 100.0)
            else -> 0 to 0.0
        }
        return UnitPriceComparisonResult(
            unitPriceCentsA = roundedA,
            unitPriceCentsB = roundedB,
            winner = winner,
            savingsPercent = savings.coerceAtLeast(0.0)
        )
    }
}

/**
 * Calculadora "Qual compensa mais?" para comparar duas embalagens na prateleira
 * (ex.: 1,6 kg por R$ 21,90 vs 2,4 kg por R$ 31,50).
 */
@Composable
fun UnitPriceCalculatorDialog(
    onDismiss: () -> Unit
) {
    val darkTheme = LocalIsDarkTheme.current
    val locale = LocalLocale.current.platformLocale
    val winColor = if (darkTheme) SuccessGreenDark else SuccessGreenLight

    var mode by rememberSaveable { mutableStateOf(CompareUnitMode.WEIGHT_KG_G) }

    var priceA by rememberSaveable { mutableStateOf("") }
    var amountA by rememberSaveable { mutableStateOf("") }
    var subUnitA by rememberSaveable { mutableStateOf(true) } // g / ml

    var priceB by rememberSaveable { mutableStateOf("") }
    var amountB by rememberSaveable { mutableStateOf("") }
    var subUnitB by rememberSaveable { mutableStateOf(false) } // kg / L

    val baseUnitLabel = when (mode) {
        CompareUnitMode.WEIGHT_KG_G -> "kg"
        CompareUnitMode.VOLUME_L_ML -> "L"
        CompareUnitMode.COUNT_UNIT -> stringResource(ItemUnit.UNIT.shortLabelRes)
    }
    val subUnitLabel = when (mode) {
        CompareUnitMode.WEIGHT_KG_G -> "g"
        CompareUnitMode.VOLUME_L_ML -> "ml"
        CompareUnitMode.COUNT_UNIT -> ""
    }

    val comparison = remember(mode, priceA, amountA, subUnitA, priceB, amountB, subUnitB) {
        val centsA = (InputValidators.parsePriceToCents(priceA) as? AppResult.Success)?.data ?: return@remember null
        val centsB = (InputValidators.parsePriceToCents(priceB) as? AppResult.Success)?.data ?: return@remember null
        val qtyA = InputValidators.parseQuantity(amountA) ?: return@remember null
        val qtyB = InputValidators.parseQuantity(amountB) ?: return@remember null
        val useSub = mode != CompareUnitMode.COUNT_UNIT
        UnitPriceCalculator.compare(
            priceCentsA = centsA,
            amountA = qtyA,
            isSubUnitA = useSub && subUnitA,
            priceCentsB = centsB,
            amountB = qtyB,
            isSubUnitB = useSub && subUnitB
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Balance,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(stringResource(R.string.unit_calc_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.unit_calc_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = mode == CompareUnitMode.WEIGHT_KG_G,
                        onClick = { mode = CompareUnitMode.WEIGHT_KG_G },
                        label = { Text("g / kg") }
                    )
                    FilterChip(
                        selected = mode == CompareUnitMode.VOLUME_L_ML,
                        onClick = { mode = CompareUnitMode.VOLUME_L_ML },
                        label = { Text("ml / L") }
                    )
                    FilterChip(
                        selected = mode == CompareUnitMode.COUNT_UNIT,
                        onClick = { mode = CompareUnitMode.COUNT_UNIT },
                        label = { Text(stringResource(ItemUnit.UNIT.shortLabelRes)) }
                    )
                }

                // Opcao A
                Text(
                    text = stringResource(R.string.unit_calc_option_a),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = priceA,
                        onValueChange = { priceA = it.take(10) },
                        label = { Text(Formatters.currencySymbol(locale)) },
                        placeholder = { Text("21,90") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = amountA,
                        onValueChange = { amountA = it.take(8) },
                        label = { Text(stringResource(R.string.item_editor_quantity_label)) },
                        placeholder = { Text(if (subUnitA && mode != CompareUnitMode.COUNT_UNIT) "800" else "1,6") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    if (mode != CompareUnitMode.COUNT_UNIT) {
                        FilterChip(
                            selected = true,
                            onClick = { subUnitA = !subUnitA },
                            label = { Text(if (subUnitA) subUnitLabel else baseUnitLabel) }
                        )
                    }
                }

                // Opcao B
                Text(
                    text = stringResource(R.string.unit_calc_option_b),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = priceB,
                        onValueChange = { priceB = it.take(10) },
                        label = { Text(Formatters.currencySymbol(locale)) },
                        placeholder = { Text("31,50") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = amountB,
                        onValueChange = { amountB = it.take(8) },
                        label = { Text(stringResource(R.string.item_editor_quantity_label)) },
                        placeholder = { Text(if (subUnitB && mode != CompareUnitMode.COUNT_UNIT) "500" else "2,4") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    if (mode != CompareUnitMode.COUNT_UNIT) {
                        FilterChip(
                            selected = true,
                            onClick = { subUnitB = !subUnitB },
                            label = { Text(if (subUnitB) subUnitLabel else baseUnitLabel) }
                        )
                    }
                }

                if (comparison != null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = winColor.copy(alpha = 0.14f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val headline = when (comparison.winner) {
                                1 -> stringResource(
                                    R.string.unit_calc_winner_a,
                                    String.format(locale, "%.1f", comparison.savingsPercent)
                                )
                                2 -> stringResource(
                                    R.string.unit_calc_winner_b,
                                    String.format(locale, "%.1f", comparison.savingsPercent)
                                )
                                else -> stringResource(R.string.unit_calc_tie)
                            }
                            Text(
                                text = headline,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = winColor
                            )
                            Text(
                                text = stringResource(
                                    R.string.unit_calc_breakdown,
                                    Formatters.formatCurrencyCents(comparison.unitPriceCentsA, locale),
                                    baseUnitLabel,
                                    Formatters.formatCurrencyCents(comparison.unitPriceCentsB, locale),
                                    baseUnitLabel
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}
