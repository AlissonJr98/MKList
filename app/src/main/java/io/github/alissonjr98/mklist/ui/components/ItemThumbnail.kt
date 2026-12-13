package io.github.alissonjr98.mklist.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.alissonjr98.mklist.data.local.media.ItemPhotoManager
import io.github.alissonjr98.mklist.domain.catalog.ProductCatalog
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val catalogAssetCache = object : LruCache<String, ImageBitmap>(110) {}
private val missingAssetKeys = java.util.Collections.synchronizedSet(HashSet<String>())

private fun loadCatalogAssetBitmap(context: Context, productId: String): ImageBitmap? {
    catalogAssetCache.get(productId)?.let { return it }
    if (missingAssetKeys.contains(productId)) return null
    val loaded = runCatching {
        context.assets.open("catalog/$productId.webp").use { stream ->
            BitmapFactory.decodeStream(stream)?.asImageBitmap()
        }
    }.getOrNull()
    if (loaded != null) {
        catalogAssetCache.put(productId, loaded)
    } else {
        missingAssetKeys.add(productId)
    }
    return loaded
}

/**
 * Miniatura visual do item:
 * 1) Foto personalizada do usuario ou da embalagem via codigo de barras (`photoPath`),
 * 2) Foto realista de estudio embutida no catalogo (`assets/catalog/<id>.webp`),
 * 3) Emoji do catalogo ou icone da categoria como fallback.
 */
@Composable
fun ItemThumbnail(
    itemName: String,
    category: ItemCategory,
    photoPath: String?,
    darkTheme: Boolean = LocalIsDarkTheme.current,
    catalogProductId: String? = null,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val catalogMatch = remember(itemName, catalogProductId) {
        if (!catalogProductId.isNullOrBlank()) {
            ProductCatalog.all.firstOrNull { it.id == catalogProductId }
        } else {
            ProductCatalog.findBestMatch(itemName)
        }
    }
    val resolvedCatalogId = catalogProductId ?: catalogMatch?.id

    var userBitmap by remember(photoPath) { mutableStateOf<ImageBitmap?>(null) }
    var catalogBitmap by remember(resolvedCatalogId) {
        mutableStateOf(resolvedCatalogId?.let { catalogAssetCache.get(it) })
    }

    LaunchedEffect(photoPath) {
        userBitmap = if (photoPath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                ItemPhotoManager.loadCachedBitmap(photoPath)
            }
        }
    }

    LaunchedEffect(resolvedCatalogId, userBitmap) {
        if (userBitmap == null && !resolvedCatalogId.isNullOrBlank() && catalogBitmap == null) {
            catalogBitmap = withContext(Dispatchers.IO) {
                loadCatalogAssetBitmap(context, resolvedCatalogId)
            }
        }
    }

    val accent = category.accentColor(darkTheme)
    val shape = RoundedCornerShape(12.dp)
    val hasStudioPhoto = userBitmap == null && catalogBitmap != null

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                if (hasStudioPhoto) {
                    Color.White
                } else {
                    accent.copy(alpha = if (darkTheme) 0.22f else 0.14f)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            userBitmap != null -> {
                Image(
                    bitmap = userBitmap!!,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            catalogBitmap != null -> {
                Image(
                    bitmap = catalogBitmap!!,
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
