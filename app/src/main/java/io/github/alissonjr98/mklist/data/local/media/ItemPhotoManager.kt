package io.github.alissonjr98.mklist.data.local.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

/**
 * Gerenciador local de fotos dos itens:
 * - Usa o Photo Picker nativo do Android (ZERO permissao de galeria/armazenamento!).
 * - Redimensiona e comprime para no maximo 400x400 JPEG (~25-35 KB) no armazenamento privado.
 * - Mantem cache leve LruCache em memoria para rolagem fluida a 60fps.
 */
@Singleton
class ItemPhotoManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val photosDir: File by lazy {
        File(context.filesDir, "item_photos").apply { mkdirs() }
    }

    suspend fun savePhotoFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX)
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@runCatching null

            val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)
            if (scaled !== decoded) decoded.recycle()

            val outFile = File(photosDir, "item_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            scaled.recycle()

            outFile.absolutePath
        }.getOrNull()
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSample = 1
        while ((width / inSample) > maxDim * 2 || (height / inSample) > maxDim * 2) {
            inSample *= 2
        }
        return inSample
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    companion object {
        private const val MAX_DIMENSION_PX = 400
        private const val JPEG_QUALITY = 82

        // Cache compartilhado para Compose (evita recarregar JPEG do disco durante scroll)
        private val bitmapCache = object : LruCache<String, ImageBitmap>(40) {}

        fun loadCachedBitmap(path: String?): ImageBitmap? {
            if (path.isNullOrBlank()) return null
            bitmapCache.get(path)?.let { return it }
            val file = File(path)
            if (!file.exists()) return null
            val decoded = runCatching {
                BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            }.getOrNull() ?: return null
            bitmapCache.put(path, decoded)
            return decoded
        }
    }
}
