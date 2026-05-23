package com.xz.wallflip.ui.editor

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.xz.wallflip.data.model.WallpaperTransform
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.util.ImageHelper
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Album
import top.yukonga.miuix.kmp.icon.extended.Photos
import top.yukonga.miuix.kmp.shapes.AbsoluteSmoothUnevenRoundedCornerShape
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixCapsuleShape
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import com.xz.wallflip.ui.theme.WallFlipTheme
import androidx.compose.ui.graphics.FilterQuality
import coil3.request.ImageRequest
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
private const val MinWallpaperScale = 1f
private const val MaxWallpaperScale = 5f
private const val MaxScaleOvershoot = 0.5f
private const val MaxOffsetOvershoot = 0.18f
private const val MinBrightness = -0.5f
private const val MaxBrightness = 0.5f
private const val TabletPortraitPreviewFrameScale = 0.95f
private const val LandscapePreviewFrameScale = 0.8f
private val TabletPreviewOffsetAdjustment = (-18).dp
private val PreviewOffsetWithSheet = (-36).dp
private val PreviewOffsetNormal = 10.dp
private val BottomButtonDiameter = 56.dp
private val BottomButtonIconSize = 28.dp // ✨ 修正点：已完美拆开
private val BlurLevels = listOf(0f, 6f, 12f, 18f, 24f)

@Composable
fun WallpaperDualCropEditor(
    nav: NavPath<com.xz.wallflip.navigation.Screen>,
    viewModel: WallpaperDualCropViewModel,
    initialPage: Int
) {
    WallFlipTheme(darkTheme = true) {
        val dayState by viewModel.dayEditState.collectAsState()
        val nightState by viewModel.nightEditState.collectAsState()

        val pagerState = rememberPagerState(
            initialPage = initialPage,
            pageCount = { 2 }
        )
        val scope = rememberCoroutineScope()

        val currentPage = pagerState.currentPage
        val currentState = if (currentPage == 0) dayState else nightState
        val hasWallpaper = currentState.uri != null

        val context = LocalContext.current
        val configuration = LocalConfiguration.current
        val isLargeScreen = configuration.smallestScreenWidthDp >= 600
        val isLandscapeWindow = configuration.screenWidthDp > configuration.screenHeightDp
        val cropTarget = remember(isLargeScreen, isLandscapeWindow) {
            if (isLargeScreen && isLandscapeWindow) {
                WallpaperCropTarget.Landscape
            } else {
                WallpaperCropTarget.Portrait
            }
        }
        val previewAspectRatio = remember(
            cropTarget,
            isLargeScreen,
            configuration.screenWidthDp,
            configuration.screenHeightDp
        ) {
            if (isLargeScreen) {
                val width = configuration.screenWidthDp.toFloat()
                val height = configuration.screenHeightDp.toFloat()
                if (width > 0f && height > 0f) width / height else 9f / 16f
            } else {
                9f / 19.5f
            }
        }
        val currentTransform = currentState.transformFor(cropTarget)
        val previewFrameWidthFraction = when {
            cropTarget == WallpaperCropTarget.Landscape -> LandscapePreviewFrameScale
            isLargeScreen -> TabletPortraitPreviewFrameScale
            else -> 1f
        }
        val previewOffsetAdjustment = if (isLargeScreen) {
            TabletPreviewOffsetAdjustment
        } else {
            0.dp
        }
        var showEffectSheet by remember { mutableStateOf(false) }

        val elementAlpha by animateFloatAsState(
            targetValue = if (showEffectSheet) 0f else 1f,
            label = "elementAlpha"
        )
        val elementScale by animateFloatAsState(
            targetValue = if (showEffectSheet) 0.95f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            ),
            label = "elementScale"
        )

        var screenWidthPx by remember { mutableIntStateOf(0) }
        var screenHeightPx by remember { mutableIntStateOf(0) }

        val panelAlpha by animateFloatAsState(
            targetValue = if (showEffectSheet) 0f else 1f,
            label = "editorControlAlpha"
        )
        val previewOffsetY by animateFloatAsState(
            targetValue = if (showEffectSheet) PreviewOffsetWithSheet.value else PreviewOffsetNormal.value,
            label = "wallpaperPreviewOffsetY"
        )
        val imagePickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri ->
            uri?.let {
                val savedUri = ImageHelper.copyImageToInternalStorage(context, it) ?: it
                if (pagerState.currentPage == 0) {
                    viewModel.replaceDayImage(savedUri)
                } else {
                    viewModel.replaceNightImage(savedUri)
                }
            }
        }

        val isInitialized by viewModel.isInitialized.collectAsState()

        LaunchedEffect(pagerState.currentPage, hasWallpaper, isInitialized) {
            if (isInitialized && !hasWallpaper) {
                imagePickerLauncher.launch("image/*")
            }
        }
        var topButtonTextBottomPx by remember { mutableIntStateOf(0) }
        var previewTopPx by remember { mutableIntStateOf(0) }
        var previewBottomPx by remember { mutableIntStateOf(0) }
        var titleHeightPx by remember { mutableIntStateOf(0) }
        val fallbackTitleTopPx = with(LocalDensity.current) { 92.dp.roundToPx() }
        val cornerRadiusDp = 28.dp
        val smoothRounding = MiuixTheme.smoothRounding
        val screenShape = remember(cornerRadiusDp, smoothRounding) {
            if (smoothRounding) {
                AbsoluteSmoothUnevenRoundedCornerShape(
                    topLeft = cornerRadiusDp,
                    topRight = cornerRadiusDp,
                    bottomLeft = cornerRadiusDp,
                    bottomRight = cornerRadiusDp
                )
            } else {
                AbsoluteRoundedCornerShape(cornerRadiusDp)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1A1A1A))
                .onSizeChanged { 
                    screenWidthPx = it.width
                    screenHeightPx = it.height
                }
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .offset(y = previewOffsetY.dp + previewOffsetAdjustment),
                contentPadding = PaddingValues(horizontal = 60.dp),
                pageSpacing = 16.dp,
                userScrollEnabled = true,
                key = { it }
            ) { page ->
                val pageState = if (page == 0) dayState else nightState

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(previewFrameWidthFraction)
                            .aspectRatio(previewAspectRatio)
                            .clip(screenShape)
                            .background(MiuixTheme.colorScheme.surfaceContainer)
                            .onGloballyPositioned {
                                if (page == currentPage) {
                                    previewTopPx = it.positionInRoot().y.roundToInt()
                                    previewBottomPx = (it.positionInRoot().y + it.size.height).roundToInt()
                                }
                            }
                    ) {
                        TransformableWallpaperPreview(
                            uri = pageState.uri,
                            target = cropTarget,
                            transform = pageState.transformFor(cropTarget),
                            onTransformChange = {
                                if (page == 0) {
                                    viewModel.updateDayTransform(cropTarget, it)
                                } else {
                                    viewModel.updateNightTransform(cropTarget, it)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            for (page in 0..1) {
                Text(
                    text = if (page == 0) "浅色模式" else "深色模式",
                    color = Color.White,
                    style = MiuixTheme.textStyles.title4,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset {
                            val top = if (previewTopPx > topButtonTextBottomPx) {
                                topButtonTextBottomPx + (previewTopPx - topButtonTextBottomPx - titleHeightPx) / 2
                            } else {
                                fallbackTitleTopPx
                            }
                            IntOffset(0, top.coerceAtLeast(0))
                        }
                        .graphicsLayer {
                            val currentOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                            val distancePx = screenWidthPx - 120.dp.toPx() + 16.dp.toPx()
                            val absOffset = kotlin.math.abs(currentOffset)

                            translationX = -currentOffset * distancePx
                            alpha = (1f - absOffset * 2.5f).coerceIn(0f, 1f) * elementAlpha

                            val dynamicScale = (1f - absOffset * 0.3f).coerceIn(0.85f, 1f)
                            scaleX = elementScale * dynamicScale
                            scaleY = elementScale * dynamicScale
                        }
                        .onGloballyPositioned {
                            if (page == currentPage) {
                                titleHeightPx = it.size.height
                            }
                        }
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .offset { IntOffset(0, previewBottomPx) }
                        .padding(top = 20.dp)
                        .graphicsLayer {
                            val currentOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                            val distancePx = screenWidthPx - 120.dp.toPx() + 16.dp.toPx()
                            val absOffset = kotlin.math.abs(currentOffset)

                            translationX = -currentOffset * distancePx
                            alpha = (1f - absOffset * 2.5f).coerceIn(0f, 1f) * elementAlpha

                            val dynamicScale = (1f - absOffset * 0.3f).coerceIn(0.85f, 1f)
                            scaleX = elementScale * dynamicScale
                            scaleY = elementScale * dynamicScale
                        },
                    horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactActionButton(
                        icon = MiuixIcons.Photos,
                        label = "壁纸",
                        onClick = { imagePickerLauncher.launch("image/*") }
                    )
                    CompactActionButton(
                        icon = MiuixIcons.Album,
                        label = "效果",
                        onClick = { showEffectSheet = true }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 0.dp)
                    .align(Alignment.TopCenter)
                    .alpha(panelAlpha),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EditorChip(
                    text = "取消",
                    backgroundColor = Color(0xFF3E3E3E),
                    onClick = { nav.pop() },
                    onTextBottomPositioned = { topButtonTextBottomPx = it }
                )
                EditorChip(
                   text = "应用",
                   backgroundColor = if (hasWallpaper) Color(0xFF3382FF) else Color(0xFF3382FF).copy(alpha = 0.5f),
                   onTextBottomPositioned = {
                       topButtonTextBottomPx = maxOf(topButtonTextBottomPx, it)
                   },
                   onClick = {
                       val context = context
                       val screenWidth = screenWidthPx.toInt()
                       val screenHeight = screenHeightPx.toInt()
                       scope.launch {
                           viewModel.saveChanges(context, screenWidth, screenHeight)
                           nav.pop()
                       }
                   }
                )            }
        }

        EffectSheet(
            show = showEffectSheet,
            transform = currentTransform,
            onDismiss = { showEffectSheet = false },
            onBrightnessChange = { viewModel.updateBrightness(pagerState.currentPage, cropTarget, it) },
            onBlurChange = { viewModel.updateBlurLevel(pagerState.currentPage, cropTarget, it) }
        )
    }
}

@Composable
private fun EffectSheet(
    show: Boolean,
    transform: WallpaperTransform,
    onDismiss: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onBlurChange: (Float) -> Unit
) {
    WindowBottomSheet(
        show = show,
        title = "效果",
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 260.dp)
                .background(MiuixTheme.colorScheme.background)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "亮度",
                        color = MiuixTheme.colorScheme.onSurface,
                        style = MiuixTheme.textStyles.body1
                    )
                    Text(
                        text = "${(transform.brightness * 100).toInt()}%",
                        color = MiuixTheme.colorScheme.primary,
                        style = MiuixTheme.textStyles.body2
                    )
                }
                Slider(
                    value = transform.brightness.coerceIn(MinBrightness, MaxBrightness),
                    onValueChange = onBrightnessChange,
                    valueRange = MinBrightness..MaxBrightness,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "模糊",
                        color = MiuixTheme.colorScheme.onSurface,
                        style = MiuixTheme.textStyles.body1
                    )
                    Text(
                        text = blurLabel(transform.blurRadius),
                        color = MiuixTheme.colorScheme.primary,
                        style = MiuixTheme.textStyles.body2
                    )
                }
                Slider(
                    value = blurIndexForRadius(transform.blurRadius).toFloat(),
                    onValueChange = { value ->
                        val index = value.roundToInt().coerceIn(BlurLevels.indices)
                        onBlurChange(BlurLevels[index])
                    },
                    valueRange = 0f..(BlurLevels.lastIndex).toFloat(),
                    steps = (BlurLevels.size - 2).coerceAtLeast(0),
                    hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                    showKeyPoints = true,
                    keyPoints = BlurLevels.indices.map { it.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun EditorChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MiuixTheme.colorScheme.surfaceVariant,
    onTextBottomPositioned: (Int) -> Unit = {}
) {
    Box(
        modifier = modifier
            .clip(miuixCapsuleShape())
            .background(backgroundColor)
            .clickable(
                onClick = onClick,
                role = androidx.compose.ui.semantics.Role.Button
            )
            .padding(horizontal = 28.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MiuixTheme.textStyles.body1,
            modifier = Modifier.onGloballyPositioned {
                val position = it.positionInRoot()
                onTextBottomPositioned((position.y + it.size.height).roundToInt())
            }
        )
    }
}

@Composable
private fun CompactActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(BottomButtonDiameter)
                .clip(CircleShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF5C6065), Color(0xFF4C4D4D))
                    )
                )
                .clickable(
                    onClick = onClick,
                    role = androidx.compose.ui.semantics.Role.Button
                )
                .padding(0.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                modifier = Modifier.size(BottomButtonIconSize)
            )
        }
        Text(
            text = label,
            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
            style = MiuixTheme.textStyles.body2.copy(fontSize = 12.sp)
        )
    }
}

private fun blurLabel(radius: Float): String {
    return when (radius) {
        0f -> "无"
        6f -> "1档"
        12f -> "2档"
        18f -> "3档"
        else -> "4档"
    }
}

private fun blurIndexForRadius(radius: Float): Int {
    return BlurLevels.indices.minBy { index ->
        kotlin.math.abs(BlurLevels[index] - radius)
    }
}

@Composable
private fun TransformableWallpaperPreview(
    uri: Uri?,
    target: WallpaperCropTarget,
    transform: WallpaperTransform,
    onTransformChange: (WallpaperTransform) -> Unit,
    modifier: Modifier = Modifier
) {
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var isGestureActive by remember { mutableStateOf(false) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val latestTransform by rememberUpdatedState(transform)
    val latestOnTransformChange by rememberUpdatedState(onTransformChange)
    val context = LocalContext.current
    val imageSize by produceState(IntSize.Zero, uri) {
        value = withContext(Dispatchers.IO) { loadImageSize(context, uri) }
    }

    var isBackgroundLight by remember { mutableStateOf(false) }
    var sampledBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(uri) {
        if (uri != null) {
            withContext(Dispatchers.IO) {
                try {
                    val options = android.graphics.BitmapFactory.Options()
                    options.inJustDecodeBounds = true
                    context.contentResolver.openInputStream(uri)?.use {
                        android.graphics.BitmapFactory.decodeStream(it, null, options)
                    }
                    var sampleSize = 1
                    while (options.outWidth / sampleSize > 200 || options.outHeight / sampleSize > 200) {
                        sampleSize *= 2
                    }
                    options.inJustDecodeBounds = false
                    options.inSampleSize = sampleSize
                    context.contentResolver.openInputStream(uri)?.use {
                        sampledBitmap = android.graphics.BitmapFactory.decodeStream(it, null, options)
                    }
                } catch (e: Exception) {
                    sampledBitmap = null
                }
            }
        }
    }

    // ✨ 性能联动：引入 isGestureActive 作为 Key，滑动期间不触发复杂的 CPU 色彩遍历
    LaunchedEffect(sampledBitmap, transform, containerSize, imageSize, isGestureActive) {
        val bitmap = sampledBitmap ?: return@LaunchedEffect
        if (containerSize.width <= 0 || containerSize.height <= 0 || imageSize.width <= 0 || imageSize.height <= 0) return@LaunchedEffect

        if (isGestureActive) return@LaunchedEffect // 滑动时静止采样，保全掉帧率
        kotlinx.coroutines.delay(32) // 微小节流防抖

        withContext(Dispatchers.Default) {
            try {
                val baseScale = maxOf(
                    containerSize.width.toFloat() / imageSize.width.toFloat(),
                    containerSize.height.toFloat() / imageSize.height.toFloat()
                )
                val currentScale = baseScale * transform.scale
                val density = context.resources.displayMetrics.density

                val textTopPx = 16f * density
                val textBottomPx = 40f * density
                val textLeftPx = (containerSize.width - 200f * density) / 2f
                val textRightPx = (containerSize.width + 200f * density) / 2f

                val transX = transform.offsetX * containerSize.width
                val transY = transform.offsetY * containerSize.height

                val imageScreenStartX = containerSize.width / 2f + transX - (imageSize.width * currentScale) / 2f
                val imageScreenStartY = containerSize.height / 2f + transY - (imageSize.height * currentScale) / 2f

                val startU = ((textLeftPx - imageScreenStartX) / (imageSize.width * currentScale)).coerceIn(0f, 1f)
                val startV = ((textTopPx - imageScreenStartY) / (imageSize.height * currentScale)).coerceIn(0f, 1f)
                val endU = ((textRightPx - imageScreenStartX) / (imageSize.width * currentScale)).coerceIn(0f, 1f)
                val endV = ((textBottomPx - imageScreenStartY) / (imageSize.height * currentScale)).coerceIn(0f, 1f)

                val bStartX = (startU * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
                val bStartY = (startV * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
                val bEndX = (endU * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
                val bEndY = (endV * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)

                var r = 0L; var g = 0L; var b = 0L
                var count = 0
                val stepX = maxOf(1, (bEndX - bStartX) / 10)
                val stepY = maxOf(1, (bEndY - bStartY) / 5)

                for (x in bStartX..bEndX step stepX) {
                    for (y in bStartY..bEndY step stepY) {
                        val pixel = bitmap.getPixel(x, y)
                        r += android.graphics.Color.red(pixel)
                        g += android.graphics.Color.green(pixel)
                        b += android.graphics.Color.blue(pixel)
                        count++
                    }
                }

                if (count > 0) {
                    val luminance = (0.299f * (r / count) + 0.587f * (g / count) + 0.114f * (b / count))
                    val finalLuminance = luminance + (transform.brightness * 255f)
                    isBackgroundLight = finalLuminance > 140f
                }
            } catch (e: Exception) {
                // 静默失败
            }
        }
    }

    fun settleTransform(start: WallpaperTransform) {
        settleJob?.cancel()
        val target = start.clampToPreviewBounds(containerSize, imageSize)
        if (target == start) {
            latestOnTransformChange(target)
            return
        }

        settleJob = scope.launch {
            val progress = Animatable(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) {
                latestOnTransformChange(start.lerpTo(target, value.coerceIn(0f, 1f)))
            }
            latestOnTransformChange(target)
        }
    }

    LaunchedEffect(uri, target, containerSize, imageSize) {
        if (!isGestureActive && containerSize.width > 0 && containerSize.height > 0) {
            val clampedTransform = latestTransform.clampToPreviewBounds(containerSize, imageSize)
            if (clampedTransform != latestTransform) {
                latestOnTransformChange(clampedTransform)
            }
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { containerSize = it }
            .pointerInput(uri, target) {
                var gestureTransform = latestTransform
                detectTwoFingerPanZoomGestures(
                    onStart = {
                        if (uri != null) {
                            settleJob?.cancel()
                            isGestureActive = true
                            gestureTransform = latestTransform
                        }
                    },
                    onGesture = { pan, zoom ->
                        if (uri != null && containerSize.width > 0 && containerSize.height > 0) {
                            val current = gestureTransform
                            val next = current.copy(
                                scale = current.scale * zoom,
                                offsetX = current.offsetX + pan.x / containerSize.width,
                                offsetY = current.offsetY + pan.y / containerSize.height
                            ).applyElasticPreviewBounds(containerSize, imageSize)
                            gestureTransform = next
                            latestOnTransformChange(next)
                        }
                    },
                    onEnd = {
                        if (uri != null) {
                            isGestureActive = false
                            settleTransform(gestureTransform)
                        }
                    }
                )
            }
    ) {
        if (uri != null) {
            ElasticWallpaperImage(
                model = uri,
                transform = transform,
                imageSize = imageSize
            )
        } else {
            Icon(
                imageVector = MiuixIcons.Photos,
                contentDescription = "添加壁纸",
                tint = Color.White.copy(alpha = 0.3f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
            )
        }

        if (uri != null) {
            val textColor by androidx.compose.animation.animateColorAsState(
                targetValue = if (isBackgroundLight) Color(0xFF222222).copy(alpha = 0.8f) else Color.White.copy(alpha = 0.85f),
                animationSpec = androidx.compose.animation.core.tween(durationMillis = 300),
                label = "textColor"
            )

            Text(
                text = "双指滑动以缩放平移",
                style = MiuixTheme.textStyles.body2.copy(
                    fontSize = 13.sp,
                    color = textColor
                ),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
            )
        }
    }
}

// ✨ 完全体硬件级模糊渲染器（双线性平滑+低能耗微像素高斯化）
@Composable
private fun ElasticWallpaperImage(
    model: Any,
    transform: WallpaperTransform,
    imageSize: IntSize,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val containerWidth = constraints.maxWidth
        val containerHeight = constraints.maxHeight
        val imageWidth = imageSize.width
        val imageHeight = imageSize.height

        val baseScale = if (containerWidth > 0 && containerHeight > 0 && imageWidth > 0 && imageHeight > 0) {
            maxOf(containerWidth.toFloat() / imageWidth.toFloat(), containerHeight.toFloat() / imageHeight.toFloat())
        } else { 1f }

        val drawnWidthPx = if (imageWidth > 0) imageWidth * baseScale else containerWidth.toFloat()
        val drawnHeightPx = if (imageHeight > 0) imageHeight * baseScale else containerHeight.toFloat()

        val density = LocalDensity.current
        val drawnWidth = with(density) { drawnWidthPx.toDp() }
        val drawnHeight = with(density) { drawnHeightPx.toDp() }

        // 🌟 修正点 1：滑块数值转整型区间匹配
        val blurRadiusInt = transform.blurRadius.roundToInt()
        val (targetRes, blurDp) = when {
            blurRadiusInt <= 0  -> -1 to 0f
            blurRadiusInt <= 6  -> 300 to 6f
            blurRadiusInt <= 12 -> 150 to 16f
            blurRadiusInt <= 18 -> 80 to 28f
            else                -> 40 to 48f
        }

        // 📝 真实数据验证日志 3：壁纸编辑器预览全屏层
        LaunchedEffect(containerWidth, containerHeight, blurRadiusInt, targetRes, blurDp) {
            android.util.Log.d(
                "WallFlipBlur", 
                "[Editor 壁纸编辑区] 预览全屏画布宽: ${containerWidth}px, 高: ${containerHeight}px | " +
                "降维目标宽: ${targetRes}px | " +
                "固定模糊半径: ${blurDp}dp"
            )
        }

        val animatedBlurDp by animateFloatAsState(
            targetValue = blurDp,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "blurRadiusAnimation"
        )
        val blurLayerAlpha by animateFloatAsState(
            targetValue = if (transform.blurRadius > 0f) 1f else 0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "blurLayerAlphaAnimation"
        )

        AsyncImage(
            model = model,
            contentDescription = "壁纸原图底衬",
            modifier = Modifier
                .align(Alignment.Center)
                .requiredWidth(drawnWidth)
                .requiredHeight(drawnHeight)
                .graphicsLayer {
                    scaleX = transform.scale
                    scaleY = transform.scale
                    translationX = transform.offsetX * containerWidth.toFloat()
                    translationY = transform.offsetY * containerHeight.toFloat()
                    rotationZ = transform.rotationDegrees
                },
            contentScale = ContentScale.Crop,
            colorFilter = if (transform.brightness != 0f) ColorFilter.colorMatrix(brightnessColorMatrix(transform.brightness)) else null
        )

        if (blurLayerAlpha > 0f) {
            val context = LocalContext.current
            val finalModel = remember(model, targetRes, drawnWidthPx, drawnHeightPx) {
                if (targetRes > 0 && drawnWidthPx > 0f && drawnHeightPx > 0f) {
                    val ratio = drawnHeightPx / drawnWidthPx
                    coil3.request.ImageRequest.Builder(context)
                        .data(model)
                        .size(
                            width = targetRes,
                            height = (targetRes * ratio).roundToInt().coerceAtLeast(1)
                        )
                        .scale(coil3.size.Scale.FILL)
                        .build()
                } else { model }
            }

            AsyncImage(
                model = finalModel,
                contentDescription = "壁纸动态模糊层",
                modifier = Modifier
                    .align(Alignment.Center)
                    .requiredWidth(drawnWidth)
                    .requiredHeight(drawnHeight)
                    .graphicsLayer {
                        scaleX = transform.scale
                        scaleY = transform.scale
                        translationX = transform.offsetX * containerWidth.toFloat()
                        translationY = transform.offsetY * containerHeight.toFloat()
                        rotationZ = transform.rotationDegrees
                        alpha = blurLayerAlpha
                        
                        renderEffect = if (animatedBlurDp > 0f) {
                            val blurPx = with(density) { animatedBlurDp.dp.toPx() }
                            BlurEffect(radiusX = blurPx, radiusY = blurPx, edgeTreatment = TileMode.Clamp)
                        } else null
                    },
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Low,
                colorFilter = if (transform.brightness != 0f) ColorFilter.colorMatrix(brightnessColorMatrix(transform.brightness)) else null
            )
        }
    }
}
private fun brightnessColorMatrix(brightness: Float): ColorMatrix {
    val offset = brightness.coerceIn(-0.5f, 0.5f) * 255f
    return ColorMatrix(
        floatArrayOf(
            1f, 0f, 0f, 0f, offset,
            0f, 1f, 0f, 0f, offset,
            0f, 0f, 1f, 0f, offset,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

private fun WallpaperTransform.clampToPreviewBounds(
    containerSize: IntSize,
    imageSize: IntSize
): WallpaperTransform {
    val boundedScale = scale.coerceIn(MinWallpaperScale, MaxWallpaperScale)
    val maxOffsetX = maxOffsetForScaledImage(
        containerSize = containerSize,
        imageSize = imageSize,
        scale = boundedScale,
        horizontal = true
    )
    val maxOffsetY = maxOffsetForScaledImage(
        containerSize = containerSize,
        imageSize = imageSize,
        scale = boundedScale,
        horizontal = false
    )
    return copy(
        scale = boundedScale,
        offsetX = offsetX.coerceIn(-maxOffsetX, maxOffsetX),
        offsetY = offsetY.coerceIn(-maxOffsetY, maxOffsetY),
        blurRadius = blurRadius.coerceIn(BlurLevels.first(), BlurLevels.last()),
        brightness = brightness.coerceIn(MinBrightness, MaxBrightness)
    )
}

private fun WallpaperTransform.applyElasticPreviewBounds(
    containerSize: IntSize,
    imageSize: IntSize
): WallpaperTransform {
    val elasticScale = scale.withRubberBand(
        min = MinWallpaperScale,
        max = MaxWallpaperScale,
        maxOvershoot = MaxScaleOvershoot
    )
    val boundedScale = elasticScale.coerceIn(MinWallpaperScale, MaxWallpaperScale)
    val maxOffsetX = maxOffsetForScaledImage(
        containerSize = containerSize,
        imageSize = imageSize,
        scale = boundedScale,
        horizontal = true
    )
    val maxOffsetY = maxOffsetForScaledImage(
        containerSize = containerSize,
        imageSize = imageSize,
        scale = boundedScale,
        horizontal = false
    )
    return copy(
        scale = elasticScale,
        offsetX = offsetX.withRubberBand(
            min = -maxOffsetX,
            max = maxOffsetX,
            maxOvershoot = MaxOffsetOvershoot
        ),
        offsetY = offsetY.withRubberBand(
            min = -maxOffsetY,
            max = maxOffsetY,
            maxOvershoot = MaxOffsetOvershoot
        )
    )
}

private fun WallpaperTransform.lerpTo(target: WallpaperTransform, fraction: Float): WallpaperTransform {
    fun lerp(start: Float, end: Float): Float = start + (end - start) * fraction
    return copy(
        scale = lerp(scale, target.scale),
        offsetX = lerp(offsetX, target.offsetX),
        offsetY = lerp(offsetY, target.offsetY)
    )
}

private fun maxOffsetForScaledImage(
    containerSize: IntSize,
    imageSize: IntSize,
    scale: Float,
    horizontal: Boolean
): Float {
    if (containerSize.width <= 0 || containerSize.height <= 0 || imageSize.width <= 0 || imageSize.height <= 0) {
        return maxOffsetForScale(scale).coerceAtLeast(0.5f)
    }

    val baseScale = maxOf(
        containerSize.width.toFloat() / imageSize.width.toFloat(),
        containerSize.height.toFloat() / imageSize.height.toFloat()
    )
    val drawnSize = if (horizontal) {
        imageSize.width * baseScale * scale
    } else {
        imageSize.height * baseScale * scale
    }
    val targetSize = if (horizontal) containerSize.width else containerSize.height
    return ((drawnSize - targetSize) / (2f * targetSize)).coerceAtLeast(0f)
}

private fun maxOffsetForScale(scale: Float): Float {
    return ((scale - MinWallpaperScale) / 2f).coerceAtLeast(0f)
}

private fun loadImageSize(context: Context, uri: Uri?): IntSize {
    if (uri == null) return IntSize.Zero
    return try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeStream(input, null, options)
            IntSize(options.outWidth.coerceAtLeast(0), options.outHeight.coerceAtLeast(0))
        } ?: IntSize.Zero
    } catch (_: Exception) {
        IntSize.Zero
    }
}

private fun Float.withRubberBand(min: Float, max: Float, maxOvershoot: Float): Float {
    return when {
        this < min -> min - rubberBandDistance(min - this, maxOvershoot)
        this > max -> max + rubberBandDistance(this - max, maxOvershoot)
        else -> this
    }
}

private fun rubberBandDistance(distance: Float, maxOvershoot: Float): Float {
    return maxOvershoot * distance / (distance + maxOvershoot)
}

private suspend fun PointerInputScope.detectTwoFingerPanZoomGestures(
    onStart: () -> Unit,
    onGesture: (pan: Offset, zoom: Float) -> Unit,
    onEnd: () -> Unit
) {
    awaitEachGesture {
        var previousCentroid: Offset? = null
        var previousSpan = 0f
        var isActive = false

        while (true) {
            val event = awaitPointerEvent()
            val pressedChanges = event.changes.filter { it.pressed }

            if (pressedChanges.size < 2) {
                if (isActive) {
                    onEnd()
                    isActive = false
                }
                previousCentroid = null
                previousSpan = 0f
                if (pressedChanges.isEmpty()) break
                continue
            }

            if (!isActive) {
                onStart()
                isActive = true
            }

            val centroid = pressedChanges.centroid()
            val span = pressedChanges.averageDistanceTo(centroid)
            val lastCentroid = previousCentroid
            val lastSpan = previousSpan

            if (lastCentroid != null && lastSpan > 0f && span > 0f) {
                val zoom = (span / lastSpan).takeIf { it.isFinite() } ?: 1f
                val pan = centroid - lastCentroid
                if (pan != Offset.Zero || zoom != 1f) {
                    onGesture(pan, zoom)
                    pressedChanges.forEach { it.consume() }
                }
            }

            previousCentroid = centroid
            previousSpan = span
        }
    }
}

private fun List<PointerInputChange>.centroid(): Offset {
    var x = 0f
    var y = 0f
    forEach {
        x += it.position.x
        y += it.position.y
    }
    return Offset(x / size, y / size)
}

private fun List<PointerInputChange>.averageDistanceTo(centroid: Offset): Float {
    var totalDistance = 0f
    forEach {
        val dx = it.position.x - centroid.x
        val dy = it.position.y - centroid.y
        totalDistance += sqrt(dx * dx + dy * dy)
    }
    return totalDistance / size
}