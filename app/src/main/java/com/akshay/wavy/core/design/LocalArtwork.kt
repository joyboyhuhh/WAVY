package com.akshay.wavy.core.design

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object ArtworkCache : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 12L).toInt()) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
}

@Composable
fun LocalArtwork(uri: String?, modifier: Modifier = Modifier, description: String = "Album artwork") {
    val context = LocalContext.current
    val bitmap = produceState<Bitmap?>(null, uri) {
        value = uri?.let { key ->
            withContext(Dispatchers.IO) {
                ArtworkCache.get(key) ?: runCatching {
                    val parsed = Uri.parse(key)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                    val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 512, 512)
                    val options = BitmapFactory.Options().apply { inSampleSize = sample }
                    context.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, options) }
                }.getOrNull()?.also { ArtworkCache.put(key, it) }
            }
        }
    }.value
    if (bitmap != null) {
        Image(bitmap.asImageBitmap(), description, modifier, contentScale = ContentScale.Crop)
    } else {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Text("∿", color = MaterialTheme.colorScheme.primary, fontSize = 28.sp)
        }
    }
}

private fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
    if (width <= reqWidth && height <= reqHeight) return 1
    var size = 1
    while (width / (size * 2) >= reqWidth && height / (size * 2) >= reqHeight) size *= 2
    return size.coerceAtLeast(1)
}
