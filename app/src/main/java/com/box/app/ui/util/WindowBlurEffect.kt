package com.box.app.ui.util

import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import java.util.function.Consumer

@Composable
fun WindowBlurEffect(
    enabled: Boolean,
    blurRadius: Int = 30
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val window = findCurrentWindow() ?: return
    val blurEnabledBySystem = isCrossWindowBlurEnabled()

    DisposableEffect(window, enabled, blurRadius, blurEnabledBySystem) {
        if (enabled && blurEnabledBySystem && blurRadius > 0) {
            window.applyBlurBehind(blurRadius)
        } else {
            window.clearBlurBehind()
        }

        onDispose {
            window.clearBlurBehind()
        }
    }
}

@Composable
private fun findCurrentWindow(): Window? {
    val view = LocalView.current
    val dialogWindow = (view.parent as? DialogWindowProvider)?.window
    if (dialogWindow != null) return dialogWindow
    return LocalActivity.current?.window
}

@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun isCrossWindowBlurEnabled(): Boolean {
    val context = LocalContext.current
    val windowManager = remember(context) {
        context.getSystemService(WindowManager::class.java)
    }
    var enabled by remember { mutableStateOf(windowManager.isCrossWindowBlurEnabled) }

    DisposableEffect(windowManager) {
        val listener = Consumer<Boolean> { enabled = it }
        windowManager.addCrossWindowBlurEnabledListener(listener)
        onDispose {
            windowManager.removeCrossWindowBlurEnabledListener(listener)
        }
    }

    return enabled
}

@RequiresApi(Build.VERSION_CODES.S)
private fun Window.applyBlurBehind(radius: Int) {
    addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
    attributes = attributes.apply {
        blurBehindRadius = radius.coerceIn(0, 150)
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun Window.clearBlurBehind() {
    clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
    attributes = attributes.apply {
        blurBehindRadius = 0
    }
}
