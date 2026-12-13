package io.github.alissonjr98.mklist.ui.listdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.PriceHistoryEntry
import io.github.alissonjr98.mklist.ui.components.Formatters
import io.github.alissonjr98.mklist.ui.theme.LocalIsDarkTheme
import io.github.alissonjr98.mklist.ui.theme.SuccessGreenDark
import io.github.alissonjr98.mklist.ui.theme.SuccessGreenLight

/**
 * Linha do tempo completa de precos registrados para um produto especifico
 * (data, supermercado/lista, valor e destaque para o menor preco).
 */
@Composable
fun ProductPriceTimelineDialog(
    productName: String,
    records: List<PriceHistoryEntry>,
    onDismiss: () -> Unit
) {
    val darkTheme = LocalIsDarkTheme.current
    val bestColor = if (darkTheme) SuccessGreenDark else SuccessGreenLight
    val lowestCents = records.minOfOrNull { it.priceCents }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Timeline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.price_timeline_title, productName),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            if (records.isEmpty()) {
                Text(
                    text = stringResource(R.string.price_timeline_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items = records, key = { it.id }) { entry ->
                        val isLowest = records.size > 1 && entry.priceCents == lowestCents
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isLowest) {
                                bestColor.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = Formatters.formatDateTime(entry.recordedAtEpochMs),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val locationLabel = entry.supermarketName?.takeIf { it.isNotBlank() }
                                        ?: entry.listName.takeIf { it.isNotBlank() }
                                    if (!locationLabel.isNullOrBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Storefront,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = locationLabel,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                    if (isLowest) {
                                        Text(
                                            text = stringResource(R.string.price_timeline_best_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = bestColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    text = Formatters.formatCurrencyCents(entry.priceCents),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLowest) bestColor else MaterialTheme.colorScheme.onSurface
                                )
                            }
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
