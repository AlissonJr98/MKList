package io.github.alissonjr98.mklist.ui.listdetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.analytics.RestockSuggestion
import io.github.alissonjr98.mklist.domain.catalog.CatalogProduct
import io.github.alissonjr98.mklist.domain.catalog.ProductCatalog
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.TextNormalizer
import io.github.alissonjr98.mklist.ui.components.ItemThumbnail
import io.github.alissonjr98.mklist.ui.components.accentColor
import io.github.alissonjr98.mklist.ui.components.icon
import io.github.alissonjr98.mklist.ui.components.labelRes
import io.github.alissonjr98.mklist.ui.components.shortLabelRes
import io.github.alissonjr98.mklist.ui.theme.LocalIsDarkTheme
import io.github.alissonjr98.mklist.ui.theme.WarningAmberDark
import io.github.alissonjr98.mklist.ui.theme.WarningAmberLight

/**
 * Catalogo visual de produtos prontos (100 fotos realistas WebP) com:
 * - Favoritos com estrela (salvos em DataStore e fixados no topo)
 * - Sugestoes inteligentes "Pode estar acabando"
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogQuickAddBottomSheet(
    existingItemNormalizedNames: Set<String>,
    favoriteIds: Set<String> = emptySet(),
    restockSuggestions: List<RestockSuggestion> = emptyList(),
    onToggleFavorite: (String) -> Unit = {},
    onSelectRestockItem: (ItemHistoryEntry) -> Unit = {},
    onSelectProduct: (CatalogProduct, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val darkTheme = LocalIsDarkTheme.current
    val locale = LocalLocale.current.platformLocale
    val haptic = LocalHapticFeedback.current
    val starColor = if (darkTheme) WarningAmberDark else WarningAmberLight

    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<ItemCategory?>(null) }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }

    val products = remember(query, selectedCategory, favoritesOnly, favoriteIds) {
        val base = ProductCatalog.search(query = query, category = selectedCategory, limit = 120)
        val filtered = if (favoritesOnly) base.filter { favoriteIds.contains(it.id) } else base
        // Favoritos sobem automaticamente para o topo quando nao ha busca ativa
        if (query.isBlank() && !favoritesOnly) {
            filtered.sortedByDescending { favoriteIds.contains(it.id) }
        } else {
            filtered
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.catalog_title),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = stringResource(R.string.catalog_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Sugestoes "Pode estar acabando" baseadas na frequencia de compra
            if (restockSuggestions.isNotEmpty() && query.isBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.restock_suggestions_header),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        restockSuggestions.forEach { suggestion ->
                            AssistChip(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectRestockItem(suggestion.entry)
                                },
                                label = {
                                    Text(
                                        stringResource(
                                            R.string.restock_chip_label,
                                            suggestion.entry.displayName,
                                            suggestion.daysSinceLastPurchase
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.catalog_search_hint)) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_clear)
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null && !favoritesOnly,
                    onClick = {
                        selectedCategory = null
                        favoritesOnly = false
                    },
                    label = { Text(stringResource(R.string.catalog_all_categories)) }
                )
                FilterChip(
                    selected = favoritesOnly,
                    onClick = {
                        favoritesOnly = !favoritesOnly
                        if (favoritesOnly) selectedCategory = null
                    },
                    label = { Text(stringResource(R.string.catalog_favorites_filter)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = starColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                ItemCategory.entries.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category && !favoritesOnly,
                        onClick = {
                            favoritesOnly = false
                            selectedCategory = category
                        },
                        label = { Text(stringResource(category.labelRes)) },
                        leadingIcon = {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = null,
                                tint = category.accentColor(darkTheme),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            if (products.isEmpty() && favoritesOnly) {
                Text(
                    text = stringResource(R.string.catalog_favorites_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 32.dp)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 106.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 430.dp)
                ) {
                    items(
                        items = products,
                        key = { it.id }
                    ) { product ->
                        val name = product.localizedName(locale)
                        val alreadyInList = existingItemNormalizedNames.contains(
                            TextNormalizer.normalizeItemName(name)
                        )
                        val isFavorite = favoriteIds.contains(product.id)
                        val accent = product.category.accentColor(darkTheme)

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectProduct(product, name)
                                },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (alreadyInList) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    ItemThumbnail(
                                        itemName = name,
                                        category = product.category,
                                        photoPath = null,
                                        darkTheme = darkTheme,
                                        catalogProductId = product.id,
                                        size = 64.dp
                                    )
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleFavorite(product.id)
                                        },
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = stringResource(R.string.catalog_favorite_toggle_cd),
                                            tint = if (isFavorite) starColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    if (alreadyInList) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelMedium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(product.defaultUnit.shortLabelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
