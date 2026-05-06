@file:OptIn(ExperimentalScrollBarApi::class)

package com.xz.wallflip.ui.about

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.BlendMode as ComposeBlendMode
import com.xz.wallflip.BuildConfig
import com.xz.wallflip.ui.about.blend.ColorBlendToken
import com.xz.wallflip.ui.about.effect.BgEffectBackground
import kotlinx.coroutines.flow.onEach
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.DropdownDefaults
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.isRenderEffectSupported
import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.shapes.SmoothRoundedCornerShape
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

@Composable
fun AboutPage(
    padding: PaddingValues,
    onNavigateBack: () -> Unit,
    onNavigateToLicense: () -> Unit = {},
) {
    val topAppBarScrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    val textureState = rememberAboutTextureState()
    var logoHeightPx by remember { mutableIntStateOf(0) }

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

    val isInDark = isSystemInDarkTheme()
    val surface = colorScheme.background.copy(alpha = 0.6f)
    val blendConfigs = remember(isInDark, surface) {
        mapOf(
            // No blend
            "Default" to if (isInDark) ColorBlendToken.Overlay_Thin_Light else ColorBlendToken.Pured_Regular_Light,
            "None" to emptyList(),
            // Standard SkBlendMode (GPU hardware)
            "SrcOver" to listOf(BlendColorEntry(surface, BlurBlendMode.SrcOver)),
            "Screen" to listOf(BlendColorEntry(surface, BlurBlendMode.Screen)),
            "Multiply" to listOf(BlendColorEntry(surface, BlurBlendMode.Multiply)),
            "Overlay" to listOf(BlendColorEntry(surface, BlurBlendMode.Overlay)),
            "Soft Light" to listOf(BlendColorEntry(surface, BlurBlendMode.SoftLight)),
            // Xiaomi custom modes (runtime shader)
            "Linear Light" to listOf(BlendColorEntry(surface, BlurBlendMode.LinearLight)),
            "Linear Light Grey" to listOf(BlendColorEntry(surface, BlurBlendMode.LinearLightWithGreyscale)),
            "Linear Light Lab" to listOf(BlendColorEntry(surface, BlurBlendMode.LinearLightLab)),
            "Lab Lighten" to listOf(BlendColorEntry(surface, BlurBlendMode.LabLightenWithGreyscale)),
            "Lab Darken" to listOf(BlendColorEntry(surface, BlurBlendMode.LabDarkenWithGreyscale)),
            "MI Difference" to listOf(BlendColorEntry(surface, BlurBlendMode.MiDifference)),
            "MI Color Dodge" to listOf(BlendColorEntry(surface, BlurBlendMode.MiColorDodge)),
            "MI Color Burn" to listOf(BlendColorEntry(surface, BlurBlendMode.MiColorBurn)),
            "Plus Lighter" to listOf(BlendColorEntry(surface, BlurBlendMode.PlusLighter)),
            "Plus Darker" to listOf(BlendColorEntry(surface, BlurBlendMode.PlusDarker)),
        )
    }
    val configEntries = blendConfigs.entries.toList()
    val currentConfigValue = configEntries.getOrNull(textureState.blendModeIndex)?.value ?: emptyList()
    val logoBlend = remember(isInDark) {
        if (isInDark) {
            listOf(
                BlendColorEntry(Color(0xe6a1a1a1), BlurBlendMode.ColorDodge),
                BlendColorEntry(Color(0x4de6e6e6), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af500), BlurBlendMode.Lab),
            )
        } else {
            listOf(
                BlendColorEntry(Color(0xcc4a4a4a), BlurBlendMode.ColorBurn),
                BlendColorEntry(Color(0xff4f4f4f), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af200), BlurBlendMode.Lab),
            )
        }
    }
    val topAppBarMaterialAlpha = scrollProgress.coerceIn(0f, 1f)
    val topAppBarBlendColors = remember(currentConfigValue, topAppBarMaterialAlpha) {
        currentConfigValue.map { entry ->
            entry.copy(
                color = entry.color.copy(alpha = entry.color.alpha * topAppBarMaterialAlpha),
            )
        }
    }
    val topAppBarBlurColors = remember(
        topAppBarBlendColors,
        textureState.brightness,
        textureState.contrast,
        textureState.saturation,
        topAppBarMaterialAlpha,
    ) {
        BlurColors(
            blendColors = topAppBarBlendColors,
            brightness = textureState.brightness * topAppBarMaterialAlpha,
            contrast = 1f + (textureState.contrast - 1f) * topAppBarMaterialAlpha,
            saturation = 1f + (textureState.saturation - 1f) * topAppBarMaterialAlpha,
        )
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                modifier = Modifier.textureBlur(
                    backdrop = textureState.backdrop,
                    shape = RoundedCornerShape(0.dp),
                    blurRadius = textureState.blurRadius * topAppBarMaterialAlpha,
                    noiseCoefficient = textureState.noiseCoefficient * topAppBarMaterialAlpha,
                    colors = topAppBarBlurColors,
                    enabled = textureState.blurEnable,
                ),
                title = "关于",
                scrollBehavior = topAppBarScrollBehavior,
                color = if (textureState.blurEnable) {
                    Color.Transparent
                } else {
                    colorScheme.background.copy(alpha = topAppBarMaterialAlpha)
                },
                titleColor = colorScheme.onSurface.copy(alpha = scrollProgress),
                defaultWindowInsetsPadding = false,
                navigationIcon = {
                    BackNavigationIcon(
                        onClick = onNavigateBack,
                    )
                },
            )
        },
    ) { innerPadding ->
        AboutContent(
            padding = PaddingValues(
                top = innerPadding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding(),
            ),
            topAppBarScrollBehavior = topAppBarScrollBehavior,
            lazyListState = lazyListState,
            scrollProgress = scrollProgress,
            textureState = textureState,
            blendConfigs = blendConfigs,
            configEntries = configEntries,
            currentConfigValue = currentConfigValue,
            logoBlend = logoBlend,
            onLogoHeightChanged = { logoHeightPx = it },
            onNavigateToLicense = onNavigateToLicense,
        )
    }
}

private class AboutTextureState(
    val backdrop: LayerBackdrop,
    initialBlurEnable: Boolean,
    initialShaderEnable: Boolean,
) {
    var isOs3Effect by mutableStateOf(true)
    var blurRadius by mutableFloatStateOf(60f)
    var noiseCoefficient by mutableFloatStateOf(BlurDefaults.NoiseCoefficient)
    var brightness by mutableFloatStateOf(0f)
    var contrast by mutableFloatStateOf(1f)
    var saturation by mutableFloatStateOf(1f)
    var blurEnable by mutableStateOf(initialBlurEnable)
    var dynamicBackground by mutableStateOf(initialShaderEnable)
    var effectBackground by mutableStateOf(initialShaderEnable)
    var blendModeIndex by mutableIntStateOf(0)
}

@Composable
private fun rememberAboutTextureState(): AboutTextureState {
    val backdrop = rememberLayerBackdrop()
    val blurSupported = remember { isRenderEffectSupported() }
    val shaderSupported = remember { isRuntimeShaderSupported() }
    return remember(backdrop, blurSupported, shaderSupported) {
        AboutTextureState(
            backdrop = backdrop,
            initialBlurEnable = blurSupported,
            initialShaderEnable = shaderSupported,
        )
    }
}

@Composable
private fun AboutContent(
    padding: PaddingValues,
    topAppBarScrollBehavior: ScrollBehavior,
    lazyListState: LazyListState,
    scrollProgress: Float,
    textureState: AboutTextureState,
    blendConfigs: Map<String, List<BlendColorEntry>>,
    configEntries: List<Map.Entry<String, List<BlendColorEntry>>>,
    currentConfigValue: List<BlendColorEntry>,
    logoBlend: List<BlendColorEntry>,
    onLogoHeightChanged: (Int) -> Unit,
    onNavigateToLicense: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current

    var showTextureSet by remember { mutableStateOf(false) }
    val scrollPadding = pageContentPadding(
        padding,
        padding,
        false,
        extraStart = WindowInsets.displayCutout.asPaddingValues().calculateLeftPadding(LayoutDirection.Ltr),
        extraEnd = WindowInsets.displayCutout.asPaddingValues().calculateRightPadding(LayoutDirection.Ltr),
    )
    val logoPadding = pageContentPadding(
        padding,
        padding,
        false,
        extraTop = 40.dp,
        extraStart = WindowInsets.displayCutout.asPaddingValues().calculateLeftPadding(LayoutDirection.Ltr),
        extraEnd = WindowInsets.displayCutout.asPaddingValues().calculateRightPadding(LayoutDirection.Ltr),
    )

    val density = LocalDensity.current
    var logoHeightDp by remember { mutableStateOf(300.dp) }
    var logoAreaY by remember { mutableFloatStateOf(0f) }
    var projectNameY by remember { mutableFloatStateOf(0f) }
    var versionCodeY by remember { mutableFloatStateOf(0f) }

    var iconProgress by remember { mutableFloatStateOf(0f) }
    var projectNameProgress by remember { mutableFloatStateOf(0f) }
    var versionCodeProgress by remember { mutableFloatStateOf(0f) }
    var initialLogoAreaY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(lazyListState) {
        snapshotFlow { lazyListState.firstVisibleItemScrollOffset }
            .onEach { offset ->
                if (lazyListState.firstVisibleItemIndex > 0) {
                    if (iconProgress != 1f) iconProgress = 1f
                    if (projectNameProgress != 1f) projectNameProgress = 1f
                    if (versionCodeProgress != 1f) versionCodeProgress = 1f
                    return@onEach
                }

                if (initialLogoAreaY == 0f && logoAreaY > 0f) {
                    initialLogoAreaY = logoAreaY
                }
                val refLogoAreaY = if (initialLogoAreaY > 0f) initialLogoAreaY else logoAreaY

                val stage1TotalLength = refLogoAreaY - versionCodeY
                val stage2TotalLength = versionCodeY - projectNameY
                val stage3TotalLength = projectNameY

                val versionCodeDelay = stage1TotalLength * 0.5f
                versionCodeProgress = ((offset.toFloat() - versionCodeDelay) / (stage1TotalLength - versionCodeDelay).coerceAtLeast(1f))
                    .coerceIn(0f, 1f)
                projectNameProgress = ((offset.toFloat() - stage1TotalLength) / stage2TotalLength.coerceAtLeast(1f))
                    .coerceIn(0f, 1f)
                iconProgress = ((offset.toFloat() - stage1TotalLength - stage2TotalLength) / stage3TotalLength.coerceAtLeast(1f))
                    .coerceIn(0f, 1f)
            }
            .collect { }
    }

    BgEffectBackground(
        dynamicBackground = textureState.dynamicBackground,
        isOs3Effect = textureState.isOs3Effect,
        modifier = Modifier.fillMaxSize(),
        bgModifier = Modifier.layerBackdrop(textureState.backdrop),
        effectBackground = textureState.effectBackground,
        alpha = { 1f - scrollProgress },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = logoPadding.calculateTopPadding() + 52.dp,
                    start = logoPadding.calculateLeftPadding(LayoutDirection.Ltr),
                    end = logoPadding.calculateRightPadding(LayoutDirection.Ltr),
                )
                .onSizeChanged { size ->
                    with(density) { logoHeightDp = size.height.toDp() }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                modifier = Modifier.padding(bottom = 5.dp)
                    .onGloballyPositioned { coordinates ->
                        if (projectNameY != 0f) return@onGloballyPositioned
                        val y = coordinates.positionInWindow().y
                        val size = coordinates.size
                        projectNameY = y + size.height
                    }
                    .graphicsLayer {
                        alpha = 1 - projectNameProgress
                        scaleX = 1 - (projectNameProgress * 0.05f)
                        scaleY = 1 - (projectNameProgress * 0.05f)
                    }
                    .textureBlur(
                        backdrop = textureState.backdrop,
                        shape = SmoothRoundedCornerShape(16.dp),
                        blurRadius = 150f,
                        noiseCoefficient = textureState.noiseCoefficient,
                        colors = BlurColors(
                            blendColors = logoBlend,
                        ),
                        contentBlendMode = ComposeBlendMode.DstIn,
                        enabled = textureState.blurEnable,
                    ),
                text = "WallFlip",
                color = colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
                fontSize = 35.sp,
            )
            Text(
                modifier = Modifier.fillMaxWidth()
                    .graphicsLayer {
                        alpha = 1 - versionCodeProgress
                        scaleX = 1 - (versionCodeProgress * 0.05f)
                        scaleY = 1 - (versionCodeProgress * 0.05f)
                    }
                    .onGloballyPositioned { coordinates ->
                        if (versionCodeY != 0f) return@onGloballyPositioned
                        val y = coordinates.positionInWindow().y
                        val size = coordinates.size
                        versionCodeY = y + size.height
                    },
                color = colorScheme.onSurfaceVariantSummary,
                text = "v" + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")",
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
        }

        // Scrollable content
        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize().pageScrollModifiers(
                topAppBarScrollBehavior,
            ),
            contentPadding = PaddingValues(
                top = scrollPadding.calculateTopPadding(),
                start = scrollPadding.calculateLeftPadding(LayoutDirection.Ltr),
                end = scrollPadding.calculateRightPadding(LayoutDirection.Ltr),
            ),
        ) {
            // Transparent spacer matching logo height
            item(key = "logoSpacer") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(
                            logoHeightDp + 52.dp + logoPadding.calculateTopPadding() - scrollPadding.calculateTopPadding() + 126.dp,
                        )
                        .onSizeChanged { size ->
                            onLogoHeightChanged(size.height)
                        }
                        .pointerInput(Unit) {
                            detectTapGestures {
                                showTextureSet = true
                            }
                        }
                        .onGloballyPositioned { coordinates ->
                            val y = coordinates.positionInWindow().y
                            val size = coordinates.size
                            logoAreaY = y + size.height
                        },
                    contentAlignment = Alignment.TopCenter,
                    content = { },
                )
            }

            item(key = "about") {
                Column(
                    modifier = Modifier
                        .fillParentMaxHeight()
                        .padding(bottom = scrollPadding.calculateBottomPadding()),
                ) {
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp)
                            .textureBlur(
                                backdrop = textureState.backdrop,
                                shape = SmoothRoundedCornerShape(16.dp),
                                blurRadius = textureState.blurRadius,
                                noiseCoefficient = textureState.noiseCoefficient,
                                colors = BlurColors(
                                    blendColors = currentConfigValue,
                                    brightness = textureState.brightness,
                                    contrast = textureState.contrast,
                                    saturation = textureState.saturation,
                                ),
                                enabled = textureState.blurEnable,
                            ),
                        colors = CardDefaults.defaultColors(
                            if (textureState.blurEnable) Color.Transparent else colorScheme.surfaceContainer,
                            Color.Transparent,
                        ),
                    ) {
                        ArrowPreference(
                            title = "查看源码",
                            endActions = {
                                Text(
                                    text = "GitHub",
                                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                                    color = colorScheme.onSurfaceVariantActions,
                                )
                            },
                            onClick = { uriHandler.openUri("https://github.com/XiaoZhi/WallFlip") },
                        )
                        ArrowPreference(
                            title = "加入群组",
                            endActions = {
                                Text(
                                    text = "Telegram",
                                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                                    color = colorScheme.onSurfaceVariantActions,
                                )
                            },
                            onClick = { uriHandler.openUri("https://t.me/YuKongA13579") },
                        )
                    }
                    Card(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .padding(top = 12.dp)
                            .textureBlur(
                                backdrop = textureState.backdrop,
                                shape = SmoothRoundedCornerShape(16.dp),
                                blurRadius = textureState.blurRadius,
                                noiseCoefficient = textureState.noiseCoefficient,
                                colors = BlurColors(
                                    blendColors = currentConfigValue,
                                    brightness = textureState.brightness,
                                    contrast = textureState.contrast,
                                    saturation = textureState.saturation,
                                ),
                                enabled = textureState.blurEnable,
                            ),
                        colors = CardDefaults.defaultColors(
                            if (textureState.blurEnable) Color.Transparent else colorScheme.surfaceContainer,
                            Color.Transparent,
                        ),
                    ) {
                        ArrowPreference(
                            title = "开源许可",
                            endActions = {
                                Text(
                                    text = "Apache-2.0",
                                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                                    color = colorScheme.onSurfaceVariantActions,
                                )
                            },
                            onClick = {
                                uriHandler.openUri("https://www.apache.org/licenses/LICENSE-2.0.txt")
                            },
                        )
                        ArrowPreference(
                            title = "开源项目使用",
                            onClick = onNavigateToLicense,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
        VerticalScrollBar(
            adapter = rememberScrollBarAdapter(lazyListState),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            trackPadding = scrollPadding,
        )
    }

    OverlayBottomSheet(
        show = showTextureSet,
        title = "纹理设置",
        onDismissRequest = {
            showTextureSet = false
        },
        insideMargin = DpSize(0.dp, 0.dp),
    ) {
        LazyColumn {
            item {
                val effectVariantOptions = listOf("OS2", "OS3")
                val selectedIndex = if (textureState.isOs3Effect) 1 else 0
                var isDropdownExpanded by remember { mutableStateOf(false) }
                var isHoldDown by remember { mutableStateOf(false) }
                val hapticFeedback = LocalHapticFeedback.current

                BasicComponent(
                    title = "特效变体",
                    insideMargin = PaddingValues(16.dp, 0.dp, 16.dp, 0.dp),
                    onClick = {
                        isDropdownExpanded = !isDropdownExpanded
                        if (isDropdownExpanded) {
                            isHoldDown = true
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                        }
                    },
                    holdDownState = isHoldDown,
                    endActions = {
                        Text(
                            text = effectVariantOptions[selectedIndex],
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .align(Alignment.CenterVertically),
                            fontSize = MiuixTheme.textStyles.body2.fontSize,
                            color = colorScheme.onSurfaceVariantActions,
                            textAlign = TextAlign.End,
                        )

                        DropdownArrowEndAction(
                            actionColor = colorScheme.onSurfaceVariantActions,
                        )

                        OverlayListPopup(
                            show = isDropdownExpanded,
                            alignment = PopupPositionProvider.Align.End,
                            onDismissRequest = { isDropdownExpanded = false },
                            onDismissFinished = { isHoldDown = false },
                        ) {
                            val dismiss = LocalDismissState.current
                            ListPopupColumn {
                                effectVariantOptions.forEachIndexed { index, text ->
                                    key(index) {
                                        DropdownImpl(
                                            text = text,
                                            optionSize = effectVariantOptions.size,
                                            isSelected = selectedIndex == index,
                                            dropdownColors = DropdownDefaults.dropdownColors(),
                                            index = index,
                                            onSelectedIndexChange = { selectedIdx ->
                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                                textureState.isOs3Effect = (selectedIdx == 1)
                                                dismiss?.invoke()
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    },
                )
            }
            item {
                BasicComponent(
                    title = "启用特效背景",
                    endActions = {
                        Switch(
                            textureState.effectBackground,
                            {
                                textureState.effectBackground = it
                            },
                        )
                    },
                    insideMargin = PaddingValues(16.dp, 16.dp, 16.dp, 0.dp),
                )
            }
            item {
                BasicComponent(
                    title = "启用动态背景",
                    endActions = {
                        Switch(
                            textureState.dynamicBackground,
                            {
                                textureState.dynamicBackground = it
                            },
                        )
                    },
                    insideMargin = PaddingValues(16.dp, 16.dp, 16.dp, 0.dp),
                )
            }
            item {
                BasicComponent(
                    title = "启用模糊",
                    endActions = {
                        Switch(
                            textureState.blurEnable,
                            {
                                textureState.blurEnable = it
                            },
                        )
                    },
                    insideMargin = PaddingValues(16.dp, 16.dp, 16.dp, 0.dp),
                )
            }
            item {
                // Blur radius
                BasicComponent(
                    title = "模糊半径",
                    endActions = { ValueText("${textureState.blurRadius.toInt()}") },
                    bottomAction = {
                        Slider(
                            value = textureState.blurRadius / 200f,
                            onValueChange = { textureState.blurRadius = it * 200f },
                        )
                    },
                    insideMargin = PaddingValues(16.dp, 16.dp, 16.dp, 0.dp),
                )
            }
            item {
                // Noise
                BasicComponent(
                    title = "噪点",
                    endActions = { ValueText("${(textureState.noiseCoefficient * 10000).toInt() / 10000f}") },
                    bottomAction = {
                        Slider(
                            value = textureState.noiseCoefficient / 0.1f,
                            onValueChange = { textureState.noiseCoefficient = it * 0.1f },
                        )
                    },
                    insideMargin = PaddingValues(16.dp, 16.dp, 16.dp, 0.dp),
                )
            }
            item {
                // Brightness
                BasicComponent(
                    title = "亮度",
                    endActions = { ValueText("${(textureState.brightness * 100).toInt() / 100f}") },
                    bottomAction = {
                        Slider(
                            value = (textureState.brightness + 1f) / 2f,
                            onValueChange = { textureState.brightness = it * 2f - 1f },
                        )
                    },
                    insideMargin = PaddingValues(16.dp, 16.dp, 16.dp, 0.dp),
                )
            }
            item {
                // Contrast
                BasicComponent(
                    title = "对比度",
                    endActions = { ValueText("${(textureState.contrast * 100).toInt() / 100f}") },
                    bottomAction = {
                        Slider(
                            value = textureState.contrast / 3f,
                            onValueChange = { textureState.contrast = it * 3f },
                        )
                    },
                    insideMargin = PaddingValues(16.dp, 16.dp, 16.dp, 0.dp),
                )
            }
            item {
                // Saturation
                BasicComponent(
                    title = "饱和度",
                    endActions = { ValueText("${(textureState.saturation * 100).toInt() / 100f}") },
                    bottomAction = {
                        Slider(
                            value = textureState.saturation / 3f,
                            onValueChange = { textureState.saturation = it * 3f },
                        )
                    },
                    insideMargin = PaddingValues(16.dp, 16.dp, 16.dp, 0.dp),
                )
            }
            item {
                // Blend mode
                val currentConfigName = configEntries.getOrNull(textureState.blendModeIndex)?.key ?: "Default"
                val modeId = blendConfigs[currentConfigName]
                BasicComponent(
                    title = "混合模式",
                    endActions = {
                        ValueText(currentConfigName + if (modeId != null) " ($modeId)" else "")
                    },
                    bottomAction = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            TextButton(
                                text = "上一个",
                                onClick = {
                                    textureState.blendModeIndex = (textureState.blendModeIndex - 1 + blendConfigs.size) % blendConfigs.size
                                },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = "下一个",
                                onClick = {
                                    textureState.blendModeIndex = (textureState.blendModeIndex + 1) % blendConfigs.size
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    },
                )
            }
            item { Spacer(modifier = Modifier.height(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())) }
        }
    }
}

@Suppress("FunctionName")
@Composable
private fun ValueText(text: String) {
    Text(
        text = text,
        fontSize = MiuixTheme.textStyles.body2.fontSize,
        color = colorScheme.onSurfaceVariantActions,
    )
}
