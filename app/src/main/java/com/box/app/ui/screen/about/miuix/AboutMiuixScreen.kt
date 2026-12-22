package com.box.app.ui.screen.about.miuix
import com.box.app.ui.screen.about.AboutAppIconPreview

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.box.app.BuildConfig
import com.box.app.BuildVariantConfig
import com.box.app.R
import com.box.app.data.AppIconManager
import com.box.app.ui.effect.BgEffectBackground
import com.box.app.ui.modifier.noRippleClickable
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.theme.LocalIsDarkTheme
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.isMiuixRenderEffectAvailable
import com.box.app.ui.util.isMiuixRuntimeShaderAvailable
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import com.box.app.ui.component.miuix.MiuixCard as Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private val AboutMiuixCornerRadius = 18.dp

private data class AboutMiuixLinkItem(
    val title: String,
    val url: String
)

private data class AboutMiuixEngineItem(
    val title: String,
    val url: String
)

@Composable
fun AboutMiuixScreen(
    onBack: () -> Unit,
    onOpenLibraries: () -> Unit,
    onOpenSponsorship: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    val density = LocalDensity.current
    var logoHeightPx by remember { mutableIntStateOf(0) }
    var logoHeightDp by remember { mutableStateOf(0.dp) }
    var logoAreaY by remember { mutableFloatStateOf(0f) }
    var iconY by remember { mutableFloatStateOf(0f) }
    var projectNameY by remember { mutableFloatStateOf(0f) }
    var versionCodeY by remember { mutableFloatStateOf(0f) }
    var iconProgress by remember { mutableFloatStateOf(0f) }
    var projectNameProgress by remember { mutableFloatStateOf(0f) }
    var versionCodeProgress by remember { mutableFloatStateOf(0f) }
    var initialLogoAreaY by remember { mutableFloatStateOf(0f) }
    val enableBlur = LocalEnableBlur.current
    val isDark = LocalIsDarkTheme.current
    val renderEffectAvailable = isMiuixRenderEffectAvailable()
    val runtimeShaderAvailable = isMiuixRuntimeShaderAvailable()
    val blurEnable = enableBlur && renderEffectAvailable
    val dynamicBackground = runtimeShaderAvailable
    val effectBackground = runtimeShaderAvailable
    val needsBackdropSource = blurEnable || dynamicBackground || effectBackground
    val blurRadius = 60f
    val noiseCoefficient = BlurDefaults.NoiseCoefficient
    val brightness = 0f
    val contrast = 1f
    val saturation = 1f
    val scrollProgress by remember {
        derivedStateOf {
            if (logoHeightPx <= 0) {
                0f
            } else {
                val index = lazyListState.firstVisibleItemIndex
                val offset = lazyListState.firstVisibleItemScrollOffset
                if (index > 0) 1f else (offset.toFloat() / logoHeightPx).coerceIn(0f, 1f)
            }
        }
    }
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    var selectedIconVariant by rememberSaveable {
        mutableStateOf(AppIconManager.load(context))
    }
    var showIconDialog by rememberSaveable { mutableStateOf(false) }
    val iconSwitchedText = stringResource(R.string.about_app_icon_switched)
    val backdrop = rememberLayerBackdrop()
    val uriHandler = LocalUriHandler.current
    val layoutDirection = LocalLayoutDirection.current
    val surface = MiuixTheme.colorScheme.surface.copy(alpha = 0.6f)
    val currentConfigValue = remember(isDark, surface) {
        if (isDark) {
            listOf(BlendColorEntry(Color(0x757A7A7A), BlurBlendMode.Luminosity))
        } else {
            listOf(
                BlendColorEntry(Color(0x340034F9), BlurBlendMode.Overlay),
                BlendColorEntry(Color(0xB3FFFFFF), BlurBlendMode.HardLight)
            )
        }
    }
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
    val links = listOf(
        AboutMiuixLinkItem(
            stringResource(R.string.about_link_github_title),
            BuildVariantConfig.projectGitHubUrl
        ),
        AboutMiuixLinkItem(
            stringResource(R.string.about_link_telegram_title),
            stringResource(R.string.about_link_telegram_url)
        )
    )
    val engines = listOf(
        AboutMiuixEngineItem("mihomo", "https://github.com/metacubex/mihomo"),
        AboutMiuixEngineItem("sing-box", "https://github.com/sagernet/sing-box"),
        AboutMiuixEngineItem("xray", "https://github.com/xtls/xray-core"),
        AboutMiuixEngineItem("v2fly", "https://github.com/v2fly/v2ray-core"),
        AboutMiuixEngineItem("hysteria", "https://github.com/apernet/hysteria")
    )
    val blurActive = blurBackdrop != null && scrollProgress == 1f
    LaunchedEffect(lazyListState) {
        snapshotFlow {
            lazyListState.firstVisibleItemIndex to lazyListState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            if (index > 0) {
                iconProgress = 1f
                projectNameProgress = 1f
                versionCodeProgress = 1f
                return@collect
            }

            if (initialLogoAreaY == 0f && logoAreaY > 0f) {
                initialLogoAreaY = logoAreaY
            }
            val refLogoAreaY = if (initialLogoAreaY > 0f) initialLogoAreaY else logoAreaY
            val stage1TotalLength = refLogoAreaY - versionCodeY
            val stage2TotalLength = versionCodeY - projectNameY
            val stage3TotalLength = projectNameY - iconY
            val versionCodeDelay = stage1TotalLength * 0.5f
            versionCodeProgress =
                ((offset.toFloat() - versionCodeDelay) / (stage1TotalLength - versionCodeDelay).coerceAtLeast(1f))
                    .coerceIn(0f, 1f)
            projectNameProgress =
                ((offset.toFloat() - stage1TotalLength) / stage2TotalLength.coerceAtLeast(1f))
                    .coerceIn(0f, 1f)
            iconProgress =
                ((offset.toFloat() - stage1TotalLength - stage2TotalLength) / stage3TotalLength.coerceAtLeast(1f))
                    .coerceIn(0f, 1f)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
        topBar = {
            Box(
                modifier = Modifier.miuixTopBarProgressiveBlur(
                    backdrop = if (blurActive) blurBackdrop else null
                )
            ) {
                SmallTopAppBar(
                    color = if (blurActive) {
                        Color.Transparent
                    } else {
                        MiuixTheme.colorScheme.surface.copy(alpha = if (scrollProgress == 1f) 1f else 0f)
                    },
                    titleColor = MiuixTheme.colorScheme.onSurface.copy(alpha = scrollProgress),
                    title = stringResource(R.string.about_title),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = MiuixIcons.Back,
                                contentDescription = stringResource(R.string.back),
                                tint = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            }
        },
        popupHost = { },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        val logoTopPadding = innerPadding.calculateTopPadding() + 92.dp
        val listContentPadding = PaddingValues(
            start = innerPadding.calculateStartPadding(layoutDirection) + 12.dp,
            top = innerPadding.calculateTopPadding(),
            end = innerPadding.calculateEndPadding(layoutDirection) + 12.dp,
            bottom = innerPadding.calculateBottomPadding()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .miuixBlurSource(blurBackdrop)
        ) {
            BgEffectBackground(
                dynamicBackground = dynamicBackground,
                isOs3Effect = true,
                modifier = Modifier
                    .fillMaxSize(),
                bgModifier = if (needsBackdropSource) Modifier.layerBackdrop(backdrop) else Modifier,
                effectBackground = effectBackground,
                alpha = { 1f - scrollProgress }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = logoTopPadding,
                            start = listContentPadding.calculateStartPadding(layoutDirection),
                            end = listContentPadding.calculateEndPadding(layoutDirection)
                        )
                        .onSizeChanged { size ->
                            logoHeightDp = with(density) { size.height.toDp() }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .graphicsLayer {
                                alpha = 1f - iconProgress
                                val scale = 1f - iconProgress * 0.05f
                                scaleX = scale
                                scaleY = scale
                            }
                            .onGloballyPositioned { coordinates ->
                                if (iconY != 0f) return@onGloballyPositioned
                                iconY = coordinates.positionInWindow().y + coordinates.size.height
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AboutAppIconPreview(
                            variant = selectedIconVariant,
                            modifier = Modifier
                                .requiredSize(188.dp)
                                .textureBlur(
                                    backdrop = backdrop,
                                    shape = RoundedCornerShape(AboutMiuixCornerRadius),
                                    blurRadius = 200f,
                                    noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                    colors = BlurColors(blendColors = logoBlend),
                                    contentBlendMode = BlendMode.DstIn,
                                    enabled = blurEnable
                                ),
                            frameless = true,
                            onClick = { showIconDialog = true }
                        )
                    }
                    Text(
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 5.dp)
                            .graphicsLayer {
                                alpha = 1f - projectNameProgress
                                val scale = 1f - projectNameProgress * 0.05f
                                scaleX = scale
                                scaleY = scale
                            }
                            .onGloballyPositioned { coordinates ->
                                if (projectNameY != 0f) return@onGloballyPositioned
                                projectNameY = coordinates.positionInWindow().y + coordinates.size.height
                            }
                            .textureBlur(
                                backdrop = backdrop,
                                shape = RoundedCornerShape(AboutMiuixCornerRadius),
                                blurRadius = 150f,
                                noiseCoefficient = noiseCoefficient,
                                colors = BlurColors(blendColors = logoBlend),
                                contentBlendMode = BlendMode.DstIn,
                                enabled = blurEnable
                            ),
                        text = stringResource(R.string.app_name),
                        fontWeight = FontWeight.Bold,
                        fontSize = 35.sp
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = 1f - versionCodeProgress
                                val scale = 1f - versionCodeProgress * 0.05f
                                scaleX = scale
                                scaleY = scale
                            }
                            .onGloballyPositioned { coordinates ->
                                if (versionCodeY != 0f) return@onGloballyPositioned
                                versionCodeY = coordinates.positionInWindow().y + coordinates.size.height
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AboutMiuixVersionLine(
                            value = BuildConfig.VERSION_NAME
                        )
                    }
                }
            }

            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = listContentPadding,
                overscrollEffect = null
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(
                                logoHeightDp +
                                    52.dp +
                                    logoTopPadding -
                                    listContentPadding.calculateTopPadding() +
                                    176.dp
                            )
                            .onSizeChanged { size ->
                                logoHeightPx = size.height
                            }
                            .onGloballyPositioned { coordinates ->
                                logoAreaY = coordinates.positionInWindow().y + coordinates.size.height
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = logoTopPadding - listContentPadding.calculateTopPadding()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(112.dp)
                                    .noRippleClickable { showIconDialog = true }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Spacer(modifier = Modifier.height(58.dp))
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillParentMaxHeight()
                            .padding(bottom = listContentPadding.calculateBottomPadding())
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .textureBlur(
                                    backdrop = backdrop,
                                    shape = RoundedCornerShape(AboutMiuixCornerRadius),
                                    blurRadius = blurRadius,
                                    noiseCoefficient = noiseCoefficient,
                                    colors = BlurColors(
                                        blendColors = currentConfigValue,
                                        brightness = brightness,
                                        contrast = contrast,
                                        saturation = saturation
                                    ),
                                    enabled = blurEnable
                                ),
                            colors = CardDefaults.defaultColors(
                                if (blurEnable) Color.Transparent else MiuixTheme.colorScheme.surfaceContainer,
                                Color.Transparent
                            )
                        ) {
                            ArrowPreference(
                                title = stringResource(R.string.about_sponsorship_title),
                                onClick = onOpenSponsorship
                            )
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .textureBlur(
                                    backdrop = backdrop,
                                    shape = RoundedCornerShape(AboutMiuixCornerRadius),
                                    blurRadius = blurRadius,
                                    noiseCoefficient = noiseCoefficient,
                                    colors = BlurColors(
                                        blendColors = currentConfigValue,
                                        brightness = brightness,
                                        contrast = contrast,
                                        saturation = saturation
                                    ),
                                    enabled = blurEnable
                                ),
                            colors = CardDefaults.defaultColors(
                                if (blurEnable) Color.Transparent else MiuixTheme.colorScheme.surfaceContainer,
                                Color.Transparent
                            )
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                links.forEach { item ->
                                    ArrowPreference(
                                        title = item.title,
                                        onClick = { uriHandler.openUri(item.url) }
                                    )
                                }
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .textureBlur(
                                    backdrop = backdrop,
                                    shape = RoundedCornerShape(AboutMiuixCornerRadius),
                                    blurRadius = blurRadius,
                                    noiseCoefficient = noiseCoefficient,
                                    colors = BlurColors(
                                        blendColors = currentConfigValue,
                                        brightness = brightness,
                                        contrast = contrast,
                                        saturation = saturation
                                    ),
                                    enabled = blurEnable
                                ),
                            colors = CardDefaults.defaultColors(
                                if (blurEnable) Color.Transparent else MiuixTheme.colorScheme.surfaceContainer,
                                Color.Transparent
                            )
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                engines.forEach { item ->
                                    ArrowPreference(
                                        title = item.title,
                                        onClick = { uriHandler.openUri(item.url) }
                                    )
                                }
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .textureBlur(
                                    backdrop = backdrop,
                                    shape = RoundedCornerShape(AboutMiuixCornerRadius),
                                    blurRadius = blurRadius,
                                    noiseCoefficient = noiseCoefficient,
                                    colors = BlurColors(
                                        blendColors = currentConfigValue,
                                        brightness = brightness,
                                        contrast = contrast,
                                        saturation = saturation
                                    ),
                                    enabled = blurEnable
                                ),
                            colors = CardDefaults.defaultColors(
                                if (blurEnable) Color.Transparent else MiuixTheme.colorScheme.surfaceContainer,
                                Color.Transparent
                            )
                        ) {
                            ArrowPreference(
                                title = stringResource(R.string.about_libraries_title),
                                onClick = onOpenLibraries
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    AboutMiuixAppIconDialog(
        show = showIconDialog,
        selectedVariant = selectedIconVariant,
        onDismissRequest = { showIconDialog = false },
        onSelectVariant = { variant ->
            if (variant == selectedIconVariant) return@AboutMiuixAppIconDialog
            AppIconManager.apply(context, variant)
            selectedIconVariant = variant
            Toast.makeText(context, iconSwitchedText, Toast.LENGTH_SHORT).show()
        }
    )
}

@Composable
private fun AboutMiuixVersionLine(
    value: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = value,
            color = if (emphasized) {
                MiuixTheme.colorScheme.primary
            } else {
                MiuixTheme.colorScheme.onSurfaceVariantSummary
            },
            fontWeight = if (emphasized) FontWeight.Medium else FontWeight.Normal,
            fontSize = 13.sp
        )
    }
}
