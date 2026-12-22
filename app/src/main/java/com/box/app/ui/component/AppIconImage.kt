package com.box.app.ui.component

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.box.app.ui.theme.LocalUiMode
import com.box.app.ui.theme.UiMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AppIconImage(
    packageName: String,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val density = LocalDensity.current
    val context = LocalContext.current
    val sizePx = with(density) { size.roundToPx() }

    val cachedBitmap = remember(packageName) { AppIconCache.get(packageName) }
    var appBitmap by remember(packageName) { mutableStateOf(cachedBitmap) }

    if (cachedBitmap == null) {
        LaunchedEffect(packageName, sizePx) {
            appBitmap = withContext(Dispatchers.IO) {
                val drawable = runCatching {
                    context.packageManager.getApplicationIcon(packageName)
                }.getOrNull() ?: return@withContext null
                runCatching { drawable.toBitmap(sizePx, sizePx) }.getOrNull()
                    ?.also { AppIconCache.put(packageName, it) }
            }
        }
    }

    Box(modifier = modifier.size(size)) {
        if (cachedBitmap != null) {
            Image(
                bitmap = cachedBitmap.asImageBitmap(),
                contentDescription = label,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Crossfade(
                targetState = appBitmap,
                animationSpec = tween(durationMillis = 150),
                label = "AppIconFade"
            ) { icon ->
                if (icon == null) {
                    AppIconPlaceholder(Modifier.fillMaxSize())
                } else {
                    Image(
                        bitmap = icon.asImageBitmap(),
                        contentDescription = label,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun AppIconPlaceholder(modifier: Modifier = Modifier) {
    val containerColor = when (LocalUiMode.current) {
        UiMode.Material -> MaterialTheme.colorScheme.secondaryContainer
        UiMode.Miuix -> MiuixTheme.colorScheme.secondaryContainer
        UiMode.DEFAULT -> MaterialTheme.colorScheme.secondaryContainer
    }
    Box(
        modifier = modifier
            .padding(4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
    )
}

private object AppIconCache {
    private val cache = LruCache<String, Bitmap>(72)

    fun get(packageName: String): Bitmap? = cache.get(packageName)

    fun put(packageName: String, bitmap: Bitmap) {
        cache.put(packageName, bitmap)
    }
}
