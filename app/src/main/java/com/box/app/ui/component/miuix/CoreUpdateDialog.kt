package com.box.app.ui.component.miuix

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.ui.component.miuix.rememberMiuixDialogContentMaxHeight
import com.box.app.ui.component.miuix.MiuixCard as Card
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.window.WindowDialog
import top.yukonga.miuix.kmp.preference.RadioButtonLocation
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

@Composable
fun CoreUpdateDialog(
    show: Boolean,
    title: String,
    summary: String,
    coreIds: List<String>,
    options: List<String>,
    descriptions: List<String>,
    selectedIndex: Int,
    mihomoStableEnabled: Boolean,
    singBoxStableEnabled: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (Int, Boolean, Boolean) -> Unit,
    onMihomoStableEnabledChange: (Boolean) -> Unit,
    onSingBoxStableEnabledChange: (Boolean) -> Unit
) {
    val contentMaxHeight = rememberMiuixDialogContentMaxHeight(
        portraitFraction = 0.46f,
        landscapeFraction = 0.5f,
        maxHeight = 440.dp,
        reservedHeight = 140.dp
    )
    val scrollState = rememberScrollState()

    WindowDialog(
        show = show,
        title = title,
        onDismissRequest = onDismissRequest
    ) {
        var pendingIndex by remember(show, selectedIndex) { mutableIntStateOf(selectedIndex) }
        var pendingMihomoStableEnabled by remember(show, selectedIndex, mihomoStableEnabled) {
            mutableStateOf(mihomoStableEnabled)
        }
        var pendingSingBoxStableEnabled by remember(show, selectedIndex, singBoxStableEnabled) {
            mutableStateOf(singBoxStableEnabled)
        }

        LaunchedEffect(show) {
            if (show) scrollState.scrollTo(0)
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            MiuixDialogScrollableContent(
                maxHeight = contentMaxHeight,
                scrollState = scrollState,
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = MiuixPopupDefaults.cardColors()
                ) {
                    Column {
                        SwitchPreference(
                            title = stringResource(R.string.tools_update_core_mihomo_stable_title),
                            checked = pendingMihomoStableEnabled,
                            onCheckedChange = {
                                pendingMihomoStableEnabled = it
                                onMihomoStableEnabledChange(it)
                            }
                        )
                        SwitchPreference(
                            title = stringResource(R.string.tools_update_core_singbox_stable_title),
                            checked = pendingSingBoxStableEnabled,
                            onCheckedChange = {
                                pendingSingBoxStableEnabled = it
                                onSingBoxStableEnabledChange(it)
                            }
                        )
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = MiuixPopupDefaults.cardColors()
                ) {
                    Column {
                        options.forEachIndexed { index, option ->
                            RadioButtonPreference(
                                title = option,
                                summary = descriptions.getOrElse(index) { "" },
                                selected = pendingIndex == index,
                                onClick = { pendingIndex = index },
                                radioButtonLocation = RadioButtonLocation.End
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(20.dp))
                TextButton(
                    text = stringResource(android.R.string.ok),
                    onClick = {
                        onConfirm(pendingIndex, pendingMihomoStableEnabled, pendingSingBoxStableEnabled)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary()
                )
            }
        }
    }
}
