package com.box.app.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade

fun proxyIconUriOrNull(icon: String?): String? {
    val value = icon?.trim().orEmpty()
    if (value.isBlank()) return null
    val normalized = when {
        value.startsWith("//") -> "https:$value"
        value.startsWith("www.", ignoreCase = true) -> "https://$value"
        else -> value
    }
    return normalized.takeIf {
        it.startsWith("https://", ignoreCase = true) ||
            it.startsWith("http://", ignoreCase = true)
            || it.startsWith("file://", ignoreCase = true)
    }
}

@Composable
fun ProxyInlineIcon(
    icon: String?,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    cornerRadius: Dp = 3.dp
) {
    val normalizedIcon = remember(icon) { proxyIconUriOrNull(icon) } ?: return
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(normalizedIcon)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .crossfade(true)
                .build(),
            contentDescription = null,
            modifier = Modifier.size(size),
            contentScale = ContentScale.Crop
        )
    }
}
