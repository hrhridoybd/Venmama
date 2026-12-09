package com.example.ui.components

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object DecodedDrawableCache {
    private val cache = object : LruCache<String, ImageBitmap>(12) {}

    fun get(key: String): ImageBitmap? = synchronized(cache) { cache.get(key) }

    fun put(key: String, bitmap: ImageBitmap) {
        synchronized(cache) { cache.put(key, bitmap) }
    }
}

/**
 * Decodes raster drawable assets off the main thread with bounded pixel dimensions
 * and zero density upscaling so the first frame commits immediately without stalling
 * WindowManager's SurfaceSyncGroup.
 */
@Composable
fun OptimizedDrawableImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxWidthPx: Int = 960,
    maxHeightPx: Int = 540,
    placeholderColor: Color = MaterialTheme.colorScheme.surfaceContainerLow
) {
    val resources = LocalContext.current.resources
    val cacheKey = "${resId}_${maxWidthPx}x${maxHeightPx}"
    val cached = DecodedDrawableCache.get(cacheKey)

    val bitmapState = produceState<ImageBitmap?>(initialValue = cached, key1 = cacheKey) {
        if (value == null) {
            val decoded = withContext(Dispatchers.IO) {
                decodeSampledImageBitmap(resources, resId, maxWidthPx, maxHeightPx)
            }
            if (decoded != null) {
                DecodedDrawableCache.put(cacheKey, decoded)
                value = decoded
            }
        }
    }

    val image = bitmapState.value
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(placeholderColor))
    }
}

private fun decodeSampledImageBitmap(
    resources: Resources,
    @DrawableRes resId: Int,
    reqWidth: Int,
    reqHeight: Int
): ImageBitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inScaled = false
        }
        BitmapFactory.decodeResource(resources, resId, bounds)
        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)

        val opts = BitmapFactory.Options().apply {
            inJustDecodeBounds = false
            inScaled = false
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeResource(resources, resId, opts)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

private fun calculateInSampleSize(rawWidth: Int, rawHeight: Int, reqWidth: Int, reqHeight: Int): Int {
    if (rawWidth <= 0 || rawHeight <= 0) return 1
    var inSampleSize = 1
    if (rawHeight > reqHeight || rawWidth > reqWidth) {
        val halfHeight = rawHeight / 2
        val halfWidth = rawWidth / 2
        while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}
