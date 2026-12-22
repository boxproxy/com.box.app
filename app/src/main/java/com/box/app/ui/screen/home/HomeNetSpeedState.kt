package com.box.app.ui.screen.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.box.app.data.backend.HomeNetSpeedRepository
import kotlinx.coroutines.flow.collect

@Composable
internal fun rememberHomeNetSpeedState(
    active: Boolean
): HomeNetSpeedRepository.NetSpeedState {
    val state by produceState(
        initialValue = HomeNetSpeedRepository.state.value,
        active
    ) {
        if (active) {
            HomeNetSpeedRepository.state.collect { value = it }
        } else {
            value = HomeNetSpeedRepository.state.value
        }
    }
    return state
}
