package io.github.alissonjr98.mklist.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.alissonjr98.mklist.data.local.media.ItemPhotoManager
import io.github.alissonjr98.mklist.domain.catalog.ProductCatalog
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Miniatura visual do item:
 * 1) Foto personalizada do usuario (quando houver),
 * 2) Avatar ilustrado do catalogo pronto (ex.: Arroz, Banana, Cafe),
 * 3) Icone da categoria como fallback.
 */
@Composable
fun ItemThumbnail(
    itemName: String,
    category: ItemCategory,
    photoPath: String?,
    darkTheme: Boolean,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    var loadedBitmap by remember(photoPath) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(photoPath) {
        loadedBitmap = if (photoPath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                ItemPhotoManager.loadCachedBitmap(photoPath)
            }
        }
    }

    val accent = category.accentColor(darkTheme)
    val catalogMatch = remember(itemName) { ProductCatalog.findBestMatch(itemName) }
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(accent.copy(alpha = if (darkTheme) 0.22f else 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        when {
            loadedBitmap != null -> {
                Image(
                    bitmap = loadedBitmap!!,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            catalogMatch != null -> {
                Text(
                    text = catalogMatch.badgeEmoji,
                    fontSize = (size.value * 0.50f).sp
                )
            }
            else -> {
                Icon(
                    imageVector = category.icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(size * 0.52f)
                )
            }
        }
    }
}
