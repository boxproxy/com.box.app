package com.box.app.ui.component.bottombar

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.box.app.ui.theme.LocalUiMode
import com.box.app.ui.theme.UiMode
import com.box.app.ui.util.MiuixBlurBackdrop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.Backdrop
import kotlin.math.abs

class MainPagerState(
    val pagerState: PagerState,
    private val coroutineScope: CoroutineScope
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set

    var isNavigating by mutableStateOf(false)
        private set

    private var navJob: Job? = null

    fun animateToPage(targetIndex: Int) {
        if (targetIndex == selectedPage) return

        navJob?.cancel()
        selectedPage = targetIndex
        isNavigating = true

        val distance = abs(targetIndex - pagerState.currentPage).coerceAtLeast(2)
        val duration = 100 * distance + 100
        val layoutInfo = pagerState.layoutInfo
        val pageSize = layoutInfo.pageSize + layoutInfo.pageSpacing
        val currentDistanceInPages = targetIndex -
            pagerState.currentPage -
            pagerState.currentPageOffsetFraction
        val animationSpec = tween<Float>(
            easing = EaseInOut,
            durationMillis = duration
        )

        navJob = coroutineScope.launch {
            val myJob = coroutineContext.job
            try {
                if (pageSize > 0) {
                    pagerState.animateScrollBy(
                        value = currentDistanceInPages * pageSize,
                        animationSpec = animationSpec
                    )
                } else {
                    pagerState.animateScrollToPage(
                        page = targetIndex,
                        animationSpec = animationSpec
                    )
                }
            } finally {
                if (navJob == myJob) {
                    isNavigating = false
                    if (pagerState.currentPage != targetIndex) {
                        selectedPage = pagerState.currentPage
                    }
                }
            }
        }
    }

    fun snapToPage(targetIndex: Int) {
        navJob?.cancel()
        selectedPage = targetIndex
        isNavigating = false
        pagerState.requestScrollToPage(targetIndex)
    }

    fun syncPage() {
        if (!isNavigating && selectedPage != pagerState.currentPage) {
            selectedPage = pagerState.currentPage
        }
    }
}

@Composable
fun rememberMainPagerState(
    pagerState: PagerState,
    coroutineScope: CoroutineScope = rememberCoroutineScope()
): MainPagerState {
    return remember(pagerState, coroutineScope) {
        MainPagerState(pagerState, coroutineScope)
    }
}

val LocalMainPagerState = staticCompositionLocalOf<MainPagerState> {
    error("LocalMainPagerState not provided")
}

@Composable
fun BottomBar(
    destinations: List<BottomBarDestination> = BottomBarDestination.entries.toList(),
    blurBackdrop: MiuixBlurBackdrop? = null,
    backdrop: Backdrop? = null,
    modifier: Modifier = Modifier,
) {
    when (LocalUiMode.current) {
        UiMode.Material -> BottomBarMaterial(
            destinations = destinations,
            blurBackdrop = blurBackdrop,
            backdrop = backdrop,
            modifier = modifier
        )
        UiMode.Miuix -> BottomBarMiuix(
            destinations = destinations,
            blurBackdrop = blurBackdrop,
            backdrop = backdrop,
            modifier = modifier
        )
    }
}
