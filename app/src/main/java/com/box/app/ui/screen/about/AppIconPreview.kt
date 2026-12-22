package com.box.app.ui.screen.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.AppIconManager
import com.box.app.data.AppIconVariant
import com.box.app.ui.modifier.noRippleClickable
import top.yukonga.miuix.kmp.squircle.squircleClip

private val AboutAppIconPreviewCornerRadius = 18.dp

@Composable
internal fun AboutAppIconPreview(
    variant: AppIconVariant,
    modifier: Modifier = Modifier,
    frameless: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val spec = AppIconManager.spec(variant)
    val clickableModifier = if (onClick != null) {
        if (frameless) {
            Modifier.noRippleClickable(onClick = onClick)
        } else {
            Modifier.clickable(onClick = onClick)
        }
    } else {
        Modifier
    }
    Box(
        modifier = if (frameless) {
            modifier.then(clickableModifier)
        } else {
            modifier
                .squircleClip(cornerRadius = AboutAppIconPreviewCornerRadius)
                .background(colorResource(spec.previewBackgroundRes))
                .then(clickableModifier)
        },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(spec.previewForegroundRes),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .then(if (frameless) Modifier else Modifier.padding(2.dp))
                .graphicsLayer {
                    val iconScale = if (frameless) 1.18f else 1.42f
                    scaleX = iconScale
                    scaleY = iconScale
                },
            contentScale = ContentScale.Fit
        )
    }
}

internal fun appIconVariantLabelRes(variant: AppIconVariant): Int = when (variant) {
    AppIconVariant.Default -> R.string.about_app_icon_default
    AppIconVariant.Alternate -> R.string.about_app_icon_alternate
}
