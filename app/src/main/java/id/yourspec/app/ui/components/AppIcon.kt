package id.yourspec.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private object AppIconCache {
    private val cache = LruCache<String, ImageBitmap>(160)

    fun get(packageName: String): ImageBitmap? = cache.get(packageName)

    fun put(packageName: String, bitmap: ImageBitmap) {
        cache.put(packageName, bitmap)
    }
}

/**
 * Loads and caches real installed Android app icons asynchronously on Dispatchers.IO.
 * Falls back cleanly to a tonal monogram if the icon cannot be resolved.
 */
@Composable
fun AppIcon(
    packageName: String,
    appLabel: String,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    shape: Shape = RoundedCornerShape(10.dp)
) {
    val context = LocalContext.current
    val initial = appLabel.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"

    val bitmap by produceState<ImageBitmap?>(
        initialValue = AppIconCache.get(packageName),
        key1 = packageName
    ) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            loadIconBitmap(context, packageName)?.also {
                AppIconCache.put(packageName, it)
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = appLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial.uppercase(Locale.US),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

private fun loadIconBitmap(context: Context, packageName: String): ImageBitmap? = runCatching {
    val drawable: Drawable = context.packageManager.getApplicationIcon(packageName)
    val maxPx = 96
    val bmp = if (drawable is BitmapDrawable && drawable.bitmap != null) {
        val src = drawable.bitmap
        if (src.width > maxPx || src.height > maxPx) {
            Bitmap.createScaledBitmap(src, maxPx, maxPx, true)
        } else {
            src
        }
    } else {
        val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
        val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { target ->
            val canvas = Canvas(target)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
        }
    }
    bmp.asImageBitmap()
}.getOrNull()
