package com.box.app.ui.util

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.shader.isRenderEffectSupported
import top.yukonga.miuix.kmp.shader.isRuntimeShaderSupported

typealias MiuixBlurBackdrop = LayerBackdrop

val LocalMaterialBlurBackdrop = staticCompositionLocalOf<MiuixBlurBackdrop?> { null }

private val TopBarBlurGradient = ProgressiveBlur.Top.copy(endFraction = 2f)

fun isMiuixRenderEffectAvailable(): Boolean {
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && isRenderEffectSupported()
}

fun isMiuixRuntimeShaderAvailable(): Boolean {
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && isRuntimeShaderSupported()
}

@Composable
fun rememberMiuixBlurBackdrop(
    enabled: Boolean,
    backgroundColor: Color
): MiuixBlurBackdrop? {
    if (!enabled || !isMiuixRenderEffectAvailable()) return null
    return rememberLayerBackdrop {
        drawRect(backgroundColor)
        drawContent()
    }
}

@Composable
fun rememberMiuixBlurColors(
    surfaceColor: Color,
    alpha: Float = 0.68f
): BlurColors {
    return remember(surfaceColor, alpha) {
        BlurColors(
            blendColors = listOf(
                BlendColorEntry(color = surfaceColor.copy(alpha = alpha))
            )
        )
    }
}

fun Modifier.miuixBlurSource(
    backdrop: MiuixBlurBackdrop?
): Modifier = if (backdrop != null) {
    this.layerBackdrop(backdrop)
} else {
    this
}

fun Modifier.miuixTopBarProgressiveBlur(
    backdrop: MiuixBlurBackdrop?,
    shape: Shape = RectangleShape,
    blurRadius: Float = 16f
): Modifier = if (backdrop != null) {
    if (isMiuixRuntimeShaderAvailable()) {
        this.progressiveTextureBlur(
            backdrop = backdrop,
            shape = shape,
            blurRadius = blurRadius,
            gradient = TopBarBlurGradient,
            colors = BlurColors()
        )
    } else {
        this.textureBlur(
            backdrop = backdrop,
            shape = shape,
            blurRadius = blurRadius,
            colors = BlurColors()
        )
    }
} else {
    this
}

fun Modifier.miuixBottomBarBlur(
    backdrop: MiuixBlurBackdrop?,
    colors: BlurColors,
    shape: Shape = RectangleShape,
    blurRadius: Float = 12f
): Modifier = if (backdrop != null) {
    this.textureBlur(
        backdrop = backdrop,
        shape = shape,
        blurRadius = blurRadius,
        colors = colors
    )
} else {
    this
}

@Composable
fun Modifier.materialBarBlur(
    shape: Shape = RectangleShape,
    blurRadius: Float = 16f
): Modifier {
    val backdrop = LocalMaterialBlurBackdrop.current
    return miuixTopBarProgressiveBlur(
        backdrop = backdrop,
        shape = shape,
        blurRadius = blurRadius
    )
}
