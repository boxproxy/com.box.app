package com.box.app.ui.navigation

import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.fastRoundToInt
import top.yukonga.miuix.kmp.nav.transition.NavSwipeEdge
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.nav.transition.navDirectionalTransition
import top.yukonga.miuix.kmp.nav.transition.navGraphicsTransition

internal val miuixFollowSwipeEdgeTransition: NavTransition = navDirectionalTransition(
    push = NavTransitions.MiuixDefault,
    pop = NavTransitions.MiuixDefault,
    predictivePop = navGraphicsTransition(opaqueDepth = 1f) { scope ->
        val direction = when (scope.gesture?.swipeEdge) {
            NavSwipeEdge.Left -> 1f
            NavSwipeEdge.Right -> -1f
            NavSwipeEdge.None, null -> if (scope.layoutDirection == LayoutDirection.Rtl) -1f else 1f
        }
        val depth = scope.relativeDepth
        val width = scope.layoutSize.width.toFloat()
        if (depth <= 0f) {
            translationX = (direction * (-depth).coerceIn(0f, 1f) * width).fastRoundToInt().toFloat()
        } else {
            val coveredProgress = depth.coerceIn(0f, 1f)
            translationX = -direction * coveredProgress * width * 0.25f
            alpha = 1f - 0.1f * coveredProgress
        }
    }
)
