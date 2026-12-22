package com.box.app.ui.component.material

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.LocalMaterialBlurBackdrop
import com.box.app.ui.util.materialBarBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop

@Composable
fun MaterialMonetBlurProvider(
    content: @Composable () -> Unit
) {
    val surfaceColor = materialMonetPageContainerColor()
    val backdrop = rememberMiuixBlurBackdrop(
        enabled = LocalEnableBlur.current,
        backgroundColor = surfaceColor
    )
    CompositionLocalProvider(
        LocalMaterialBlurBackdrop provides backdrop,
        content = content
    )
}

@Composable
fun materialMonetTopAppBarContainerColor(): Color {
    return if (LocalMaterialBlurBackdrop.current != null) {
        Color.Transparent
    } else {
        materialMonetPageContainerColor()
    }
}

@Composable
fun Modifier.materialMonetTopAppBarBlur(): Modifier = materialBarBlur()

@Composable
fun Modifier.materialMonetBlurSource(): Modifier {
    return miuixBlurSource(LocalMaterialBlurBackdrop.current)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun materialMonetTopAppBarColors(): TopAppBarColors {
    val iconColor = materialMonetActionIconColor()
    val containerColor = materialMonetTopAppBarContainerColor()
    return TopAppBarDefaults.topAppBarColors(
        containerColor = containerColor,
        scrolledContainerColor = containerColor,
        navigationIconContentColor = iconColor,
        actionIconContentColor = iconColor,
        titleContentColor = MaterialTheme.colorScheme.onSurface
    )
}
