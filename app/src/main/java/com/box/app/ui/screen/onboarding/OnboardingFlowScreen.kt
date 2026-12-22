package com.box.app.ui.screen.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.box.app.R
import com.box.app.data.AppIconManager
import com.box.app.data.backend.RootShellExecutor
import com.box.app.ui.effect.BgEffectBackground
import com.box.app.ui.modifier.noRippleClickable
import com.box.app.ui.screen.about.AboutAppIconPreview
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.theme.LocalIsDarkTheme
import com.box.app.ui.util.isMiuixRenderEffectAvailable
import com.box.app.ui.util.isMiuixRuntimeShaderAvailable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val OnboardingSurfaceCornerRadius = 18.dp
private val OnboardingButtonCornerRadius = 20.dp

private enum class OnboardingPage {
    Welcome,
    Disclaimer,
    RootCheck
}

@Composable
fun OnboardingFlowScreen(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enableBlur = LocalEnableBlur.current
    val isDark = LocalIsDarkTheme.current
    val renderEffectAvailable = isMiuixRenderEffectAvailable()
    val runtimeShaderAvailable = isMiuixRuntimeShaderAvailable()
    val blurEnable = enableBlur && renderEffectAvailable
    val dynamicBackground = runtimeShaderAvailable
    val needsBackdropSource = blurEnable || dynamicBackground
    val backdrop = rememberLayerBackdrop()
    val logoBlend = remember(isDark) {
        if (isDark) {
            listOf(
                BlendColorEntry(Color(0xe6a1a1a1), BlurBlendMode.ColorDodge),
                BlendColorEntry(Color(0x4de6e6e6), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af500), BlurBlendMode.Lab)
            )
        } else {
            listOf(
                BlendColorEntry(Color(0xcc4a4a4a), BlurBlendMode.ColorBurn),
                BlendColorEntry(Color(0xff4f4f4f), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af200), BlurBlendMode.Lab)
            )
        }
    }
    val buttonBlend = remember(isDark) {
        if (isDark) {
            listOf(
                BlendColorEntry(Color(0x667A7A7A), BlurBlendMode.Luminosity),
                BlendColorEntry(Color(0x332A2A2A), BlurBlendMode.HardLight)
            )
        } else {
            listOf(
                BlendColorEntry(Color(0x52FFFFFF), BlurBlendMode.HardLight),
                BlendColorEntry(Color(0x260034F9), BlurBlendMode.Overlay)
            )
        }
    }
    val surfaceBlend = remember(isDark) {
        if (isDark) {
            listOf(
                BlendColorEntry(Color(0x757A7A7A), BlurBlendMode.Luminosity),
                BlendColorEntry(Color(0x262A2A2A), BlurBlendMode.HardLight)
            )
        } else {
            listOf(
                BlendColorEntry(Color(0x340034F9), BlurBlendMode.Overlay),
                BlendColorEntry(Color(0xB3FFFFFF), BlurBlendMode.HardLight)
            )
        }
    }
    var page by rememberSaveable { mutableStateOf(OnboardingPage.Welcome) }

    BgEffectBackground(
        dynamicBackground = dynamicBackground,
        modifier = modifier.fillMaxSize(),
        bgModifier = if (needsBackdropSource) Modifier.layerBackdrop(backdrop) else Modifier,
        isFullSize = true,
        effectBackground = dynamicBackground,
        isOs3Effect = true
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .noRippleClickable {}
        )
        AnimatedContent(
            targetState = page,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                val enter = slideInHorizontally(
                    animationSpec = tween(480)
                ) { fullWidth -> if (forward) fullWidth else -fullWidth } + fadeIn(tween(360))
                val exit = slideOutHorizontally(
                    animationSpec = tween(480)
                ) { fullWidth -> if (forward) -fullWidth else fullWidth } + fadeOut(tween(300))
                enter togetherWith exit using SizeTransform(clip = false)
            },
            label = "OnboardingPage"
        ) { currentPage ->
            when (currentPage) {
                OnboardingPage.Welcome -> WelcomeOnboardingPage(
                    backdrop = backdrop,
                    blurEnable = blurEnable,
                    isDark = isDark,
                    logoBlend = logoBlend,
                    buttonBlend = buttonBlend,
                    onContinue = { page = OnboardingPage.Disclaimer }
                )

                OnboardingPage.Disclaimer -> DisclaimerOnboardingPage(
                    backdrop = backdrop,
                    blurEnable = blurEnable,
                    isDark = isDark,
                    logoBlend = logoBlend,
                    buttonBlend = buttonBlend,
                    surfaceBlend = surfaceBlend,
                    onBack = { page = OnboardingPage.Welcome },
                    onNext = { page = OnboardingPage.RootCheck }
                )

                OnboardingPage.RootCheck -> RootCheckOnboardingPage(
                    backdrop = backdrop,
                    blurEnable = blurEnable,
                    isDark = isDark,
                    logoBlend = logoBlend,
                    buttonBlend = buttonBlend,
                    surfaceBlend = surfaceBlend,
                    onBack = { page = OnboardingPage.Disclaimer },
                    onComplete = onComplete
                )
            }
        }
    }
}

@Composable
private fun WelcomeOnboardingPage(
    backdrop: LayerBackdrop,
    blurEnable: Boolean,
    isDark: Boolean,
    logoBlend: List<BlendColorEntry>,
    buttonBlend: List<BlendColorEntry>,
    onContinue: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val iconVariant = remember { AppIconManager.load(context) }
    var iconVisible by remember { mutableStateOf(false) }
    var titleVisible by remember { mutableStateOf(false) }
    var buttonVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(120)
        iconVisible = true
        delay(140)
        titleVisible = true
        delay(180)
        buttonVisible = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .weight(0.58f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(144.dp),
                    contentAlignment = Alignment.Center
                ) {
                    OnboardingPop(visible = iconVisible) {
                        AboutAppIconPreview(
                            variant = iconVariant,
                            frameless = true,
                            modifier = Modifier
                                .requiredSize(188.dp)
                                .textureBlur(
                                    backdrop = backdrop,
                                    shape = RoundedCornerShape(OnboardingSurfaceCornerRadius),
                                    blurRadius = 200f,
                                    noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                    colors = BlurColors(blendColors = logoBlend),
                                    contentBlendMode = BlendMode.DstIn,
                                    enabled = blurEnable
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier.height(50.dp),
                    contentAlignment = Alignment.Center
                ) {
                    OnboardingPop(visible = titleVisible) {
                        Text(
                            modifier = Modifier
                                .padding(top = 2.dp, bottom = 4.dp)
                                .textureBlur(
                                    backdrop = backdrop,
                                    shape = RoundedCornerShape(OnboardingSurfaceCornerRadius),
                                    blurRadius = 150f,
                                    noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                    colors = BlurColors(blendColors = logoBlend),
                                    contentBlendMode = BlendMode.DstIn,
                                    enabled = blurEnable
                                ),
                            text = stringResource(R.string.app_name),
                            color = MiuixTheme.colorScheme.onSurface,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .weight(0.42f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            OnboardingPop(visible = buttonVisible) {
                OnboardingCircleButton(
                    backdrop = backdrop,
                    blurEnable = blurEnable,
                    isDark = isDark,
                    buttonBlend = buttonBlend,
                    onClick = onContinue
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DisclaimerOnboardingPage(
    backdrop: LayerBackdrop,
    blurEnable: Boolean,
    isDark: Boolean,
    logoBlend: List<BlendColorEntry>,
    buttonBlend: List<BlendColorEntry>,
    surfaceBlend: List<BlendColorEntry>,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    var accepted by rememberSaveable { mutableStateOf(false) }
    var iconVisible by remember { mutableStateOf(false) }
    var cardVisible by remember { mutableStateOf(false) }
    var buttonsVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        iconVisible = true
        delay(180)
        cardVisible = true
        delay(150)
        buttonsVisible = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .weight(0.36f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            OnboardingPop(visible = iconVisible) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.76f),
                    modifier = Modifier
                        .size(164.dp)
                        .textureBlur(
                            backdrop = backdrop,
                            shape = RoundedCornerShape(OnboardingSurfaceCornerRadius),
                            blurRadius = 160f,
                            noiseCoefficient = BlurDefaults.NoiseCoefficient,
                            colors = BlurColors(blendColors = logoBlend),
                            contentBlendMode = BlendMode.DstIn,
                            enabled = blurEnable
                        )
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(0.43f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            OnboardingPop(visible = cardVisible) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .squircleClip(cornerRadius = OnboardingSurfaceCornerRadius)
                        .textureBlur(
                            backdrop = backdrop,
                            shape = RoundedCornerShape(OnboardingSurfaceCornerRadius),
                            blurRadius = 60f,
                            noiseCoefficient = BlurDefaults.NoiseCoefficient,
                            colors = BlurColors(blendColors = surfaceBlend),
                            enabled = blurEnable
                        )
                        .background(
                            if (blurEnable) {
                                Color.White.copy(alpha = if (isDark) 0.10f else 0.34f)
                            } else {
                                MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
                            }
                        )
                        .padding(horizontal = 22.dp, vertical = 20.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_disclaimer_title),
                        color = MiuixTheme.colorScheme.onSurface,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.onboarding_disclaimer_body),
                        color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .squircleClip(cornerRadius = 18.dp)
                            .noRippleClickable { accepted = !accepted }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            state = ToggleableState(accepted),
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.onboarding_disclaimer_accept),
                            color = MiuixTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .weight(0.21f)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OnboardingPop(
                visible = buttonsVisible,
                modifier = Modifier.weight(1f)
            ) {
                OnboardingPillButton(
                    backdrop = backdrop,
                    blurEnable = blurEnable,
                    isDark = isDark,
                    buttonBlend = buttonBlend,
                    onClick = onBack,
                    label = stringResource(R.string.back)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            OnboardingPop(
                visible = buttonsVisible,
                modifier = Modifier.weight(1f)
            ) {
                OnboardingPillButton(
                    backdrop = backdrop,
                    blurEnable = blurEnable,
                    isDark = isDark,
                    buttonBlend = buttonBlend,
                    enabled = accepted,
                    onClick = onNext,
                    label = stringResource(R.string.onboarding_next),
                    isPrimaryAction = true
                )
            }
        }
    }
}

private enum class RootCheckStatus {
    Checking,
    Granted,
    Denied
}

@Composable
private fun RootCheckOnboardingPage(
    backdrop: LayerBackdrop,
    blurEnable: Boolean,
    isDark: Boolean,
    logoBlend: List<BlendColorEntry>,
    buttonBlend: List<BlendColorEntry>,
    surfaceBlend: List<BlendColorEntry>,
    onBack: () -> Unit,
    onComplete: () -> Unit
) {
    var status by remember { mutableStateOf(RootCheckStatus.Checking) }
    var iconVisible by remember { mutableStateOf(false) }
    var cardVisible by remember { mutableStateOf(false) }
    var buttonsVisible by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        iconVisible = true
        delay(180)
        cardVisible = true
        delay(150)
        buttonsVisible = true
    }
    LaunchedEffect(Unit) {
        status = RootCheckStatus.Checking
        status = if (RootShellExecutor.isRootGrantedPassive()) {
            RootCheckStatus.Granted
        } else {
            RootCheckStatus.Denied
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .weight(0.36f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            OnboardingPop(visible = iconVisible) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.76f),
                    modifier = Modifier
                        .size(164.dp)
                        .textureBlur(
                            backdrop = backdrop,
                            shape = RoundedCornerShape(OnboardingSurfaceCornerRadius),
                            blurRadius = 160f,
                            noiseCoefficient = BlurDefaults.NoiseCoefficient,
                            colors = BlurColors(blendColors = logoBlend),
                            contentBlendMode = BlendMode.DstIn,
                            enabled = blurEnable
                        )
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(0.43f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            OnboardingPop(visible = cardVisible) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .squircleClip(cornerRadius = OnboardingSurfaceCornerRadius)
                        .textureBlur(
                            backdrop = backdrop,
                            shape = RoundedCornerShape(OnboardingSurfaceCornerRadius),
                            blurRadius = 60f,
                            noiseCoefficient = BlurDefaults.NoiseCoefficient,
                            colors = BlurColors(blendColors = surfaceBlend),
                            enabled = blurEnable
                        )
                        .background(
                            if (blurEnable) {
                                Color.White.copy(alpha = if (isDark) 0.10f else 0.34f)
                            } else {
                                MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
                            }
                        )
                        .padding(horizontal = 22.dp, vertical = 20.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_root_title),
                        color = MiuixTheme.colorScheme.onSurface,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.onboarding_root_body),
                        color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    RootCheckStatusRow(status = status)
                }
            }
        }
        Row(
            modifier = Modifier
                .weight(0.21f)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OnboardingPop(
                visible = buttonsVisible,
                modifier = Modifier.weight(1f)
            ) {
                OnboardingPillButton(
                    backdrop = backdrop,
                    blurEnable = blurEnable,
                    isDark = isDark,
                    buttonBlend = buttonBlend,
                    onClick = onBack,
                    label = stringResource(R.string.back)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            OnboardingPop(
                visible = buttonsVisible,
                modifier = Modifier.weight(1f)
            ) {
                val rootGranted = status == RootCheckStatus.Granted
                val rootChecking = status == RootCheckStatus.Checking
                OnboardingPillButton(
                    backdrop = backdrop,
                    blurEnable = blurEnable,
                    isDark = isDark,
                    buttonBlend = buttonBlend,
                    enabled = !rootChecking,
                    onClick = {
                        if (rootGranted) {
                            onComplete()
                        } else {
                            scope.launch {
                                status = RootCheckStatus.Checking
                                status = if (RootShellExecutor.requestRootAccess()) {
                                    RootCheckStatus.Granted
                                } else {
                                    RootCheckStatus.Denied
                                }
                            }
                        }
                    },
                    label = stringResource(
                        if (rootGranted) {
                            R.string.onboarding_enter_app
                        } else {
                            R.string.onboarding_request_root
                        }
                    ),
                    isPrimaryAction = true
                )
            }
        }
    }
}

@Composable
private fun RootCheckStatusRow(status: RootCheckStatus) {
    val (text, color) = when (status) {
        RootCheckStatus.Checking -> stringResource(R.string.onboarding_root_checking) to
            MiuixTheme.colorScheme.onSurface.copy(alpha = 0.72f)
        RootCheckStatus.Granted -> stringResource(R.string.onboarding_root_granted) to
            Color(0xFF4CAF50)
        RootCheckStatus.Denied -> stringResource(R.string.onboarding_root_denied) to
            Color(0xFFFF9800)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (status) {
            RootCheckStatus.Checking -> CircularProgressIndicator(
                modifier = Modifier.requiredSize(24.dp),
                strokeWidth = 2.5.dp,
                color = MiuixTheme.colorScheme.primary
            )
            RootCheckStatus.Granted -> Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = color,
                modifier = Modifier.requiredSize(28.dp)
            )
            RootCheckStatus.Denied -> Icon(
                imageVector = Icons.Rounded.Error,
                contentDescription = null,
                tint = color,
                modifier = Modifier.requiredSize(28.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            modifier = Modifier.weight(1f),
            text = text,
            color = color,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun OnboardingPillButton(
    backdrop: LayerBackdrop,
    blurEnable: Boolean,
    isDark: Boolean,
    buttonBlend: List<BlendColorEntry>,
    enabled: Boolean = true,
    onClick: () -> Unit,
    label: String,
    isPrimaryAction: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .squircleClip(cornerRadius = OnboardingButtonCornerRadius)
            .textureBlur(
                backdrop = backdrop,
                shape = RoundedCornerShape(OnboardingButtonCornerRadius),
                blurRadius = 60f,
                noiseCoefficient = BlurDefaults.NoiseCoefficient,
                colors = BlurColors(blendColors = buttonBlend),
                enabled = blurEnable
            )
            .background(
                when {
                    !enabled -> MiuixTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.16f else 0.26f)
                    isPrimaryAction -> MiuixTheme.colorScheme.primary.copy(alpha = if (blurEnable) 0.86f else 1f)
                    blurEnable -> Color.White.copy(alpha = if (isDark) 0.13f else 0.28f)
                    else -> MiuixTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.20f else 0.46f)
                }
            )
            .noRippleClickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val labelColor = when {
            !enabled -> MiuixTheme.colorScheme.onSurface.copy(alpha = 0.36f)
            isPrimaryAction -> MiuixTheme.colorScheme.onPrimary
            else -> MiuixTheme.colorScheme.onSurface.copy(alpha = 0.86f)
        }
        Text(
            text = label,
            color = labelColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun OnboardingCircleButton(
    backdrop: LayerBackdrop,
    blurEnable: Boolean,
    isDark: Boolean,
    buttonBlend: List<BlendColorEntry>,
    enabled: Boolean = true,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .textureBlur(
                backdrop = backdrop,
                shape = CircleShape,
                blurRadius = 60f,
                noiseCoefficient = BlurDefaults.NoiseCoefficient,
                colors = BlurColors(blendColors = buttonBlend),
                enabled = blurEnable
            )
            .background(
                when {
                    !enabled -> MiuixTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.18f else 0.30f)
                    blurEnable -> Color.White.copy(alpha = if (isDark) 0.14f else 0.28f)
                    else -> MiuixTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.22f else 0.46f)
                }
            )
            .noRippleClickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun OnboardingPop(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow
            )
        ) + scaleIn(
            initialScale = 0.82f,
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + slideInVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) { it / 4 },
        exit = fadeOut()
    ) {
        content()
    }
}
