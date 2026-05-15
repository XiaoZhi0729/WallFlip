package com.xz.wallflip.ui.editor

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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.size
import coil3.compose.AsyncImage
import com.xz.wallflip.data.model.WallpaperTransform
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.util.ImageHelper
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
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

private const val MinWallpaperScale = 1f
private const val MaxWallpaperScale = 5f
private const val MaxScaleOvershoot = 0.5f
private const val MaxOffsetOvershoot = 0.18f
private const val MinBrightness = -0.5f
private const val MaxBrightness = 0.5f
private val PreviewOffsetWithSheet = (-36).dp
private val PreviewOffsetNormal = 4.dp
private val BottomButtonDiameter = 58.dp
private val BottomButtonIconSize = 26.dp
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

        val isDayPage = initialPage == 0
        val currentState = if (isDayPage) dayState else nightState
        val hasWallpaper = currentState.uri != null
        val modeTitle = if (isDayPage) "浅色模式" else "深色模式"
        val context = LocalContext.current
        var showEffectSheet by remember { mutableStateOf(false) }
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
                if (isDayPage) {
                    viewModel.replaceDayImage(savedUri)
                } else {
                    viewModel.replaceNightImage(savedUri)
                }
            }
        }
        val scope = rememberCoroutineScope()
        var previewTopPx by remember { mutableIntStateOf(0) }
        var topButtonTextBottomPx by remember { mutableIntStateOf(0) }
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
                .background(MiuixTheme.colorScheme.background)
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .aspectRatio(9f / 19.5f)
                    .align(Alignment.Center)
                    .offset(y = previewOffsetY.dp)
                    .onGloballyPositioned {
                        previewTopPx = it.positionInRoot().y.roundToInt()
                    }
                    .clip(screenShape)
                    .background(MiuixTheme.colorScheme.surfaceContainer)
            ) {
                TransformableWallpaperPreview(
                    uri = currentState.uri,
                    transform = currentState.transform,
                    onTransformChange = {
                        if (isDayPage) {
                            viewModel.updateDayTransform(it)
                        } else {
                            viewModel.updateNightTransform(it)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            Text(
                text = modeTitle,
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
                    .alpha(panelAlpha)
                    .onGloballyPositioned {
                        titleHeightPx = it.size.height
                    }
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .align(Alignment.TopCenter)
                    .alpha(panelAlpha),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorChip(
                        text = "取消",
                        onClick = { nav.pop() },
                        onTextBottomPositioned = { topButtonTextBottomPx = it }
                    )
                    EditorChip(
                        text = "应用",
                        backgroundColor = if (hasWallpaper) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceVariant,
                        onTextBottomPositioned = {
                            topButtonTextBottomPx = maxOf(topButtonTextBottomPx, it)
                        },
                        onClick = {
                            scope.launch {
                                viewModel.saveChanges()
                                nav.pop()
                            }
                        }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .alpha(panelAlpha),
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

        EffectSheet(
            show = showEffectSheet,
            transform = currentState.transform,
            onDismiss = { showEffectSheet = false },
            onBrightnessChange = { viewModel.updateBrightness(initialPage, it) },
            onBlurChange = { viewModel.updateBlurLevel(initialPage, it) }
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
                .background(MiuixTheme.colorScheme.surfaceVariant)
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

    fun settleTransform(start: WallpaperTransform) {
        settleJob?.cancel()
        val target = start.clampToPreviewBounds()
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

    LaunchedEffect(uri, containerSize) {
        if (!isGestureActive && containerSize.width > 0 && containerSize.height > 0) {
            val clampedTransform = latestTransform.clampToPreviewBounds()
            if (clampedTransform != latestTransform) {
                latestOnTransformChange(clampedTransform)
            }
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { containerSize = it }
            .pointerInput(uri) {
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
                            ).applyElasticPreviewBounds()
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
                transform = transform
            )
        } else {
            Icon(
                imageVector = MiuixIcons.Photos,
                contentDescription = "添加壁纸",
                tint = Color.White.copy(alpha = 0.3f),
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun ElasticWallpaperImage(
    model: Any,
    transform: WallpaperTransform,
    modifier: Modifier = Modifier
) {
    AsyncImage(
        model = model,
        contentDescription = "壁纸预览",
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = transform.scale
                scaleY = transform.scale
                translationX = transform.offsetX * size.width
                translationY = transform.offsetY * size.height
                rotationZ = transform.rotationDegrees
                renderEffect = if (transform.blurRadius > 0f) {
                    BlurEffect(
                        radiusX = transform.blurRadius,
                        radiusY = transform.blurRadius,
                        edgeTreatment = TileMode.Clamp
                    )
                } else {
                    null
                }
            },
        contentScale = ContentScale.Crop,
        colorFilter = if (transform.brightness != 0f) {
            ColorFilter.colorMatrix(brightnessColorMatrix(transform.brightness))
        } else {
            null
        }
    )
}

private fun brightnessColorMatrix(brightness: Float): ColorMatrix {
    val offset = brightness.coerceIn(MinBrightness, MaxBrightness) * 255f
    return ColorMatrix(
        floatArrayOf(
            1f, 0f, 0f, 0f, offset,
            0f, 1f, 0f, 0f, offset,
            0f, 0f, 1f, 0f, offset,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

private fun WallpaperTransform.clampToPreviewBounds(): WallpaperTransform {
    val boundedScale = scale.coerceIn(MinWallpaperScale, MaxWallpaperScale)
    val maxOffset = maxOffsetForScale(boundedScale)
    return copy(
        scale = boundedScale,
        offsetX = offsetX.coerceIn(-maxOffset, maxOffset),
        offsetY = offsetY.coerceIn(-maxOffset, maxOffset),
        blurRadius = blurRadius.coerceIn(BlurLevels.first(), BlurLevels.last()),
        brightness = brightness.coerceIn(MinBrightness, MaxBrightness)
    )
}

private fun WallpaperTransform.applyElasticPreviewBounds(): WallpaperTransform {
    val elasticScale = scale.withRubberBand(
        min = MinWallpaperScale,
        max = MaxWallpaperScale,
        maxOvershoot = MaxScaleOvershoot
    )
    val maxOffset = maxOffsetForScale(elasticScale.coerceIn(MinWallpaperScale, MaxWallpaperScale))
    return copy(
        scale = elasticScale,
        offsetX = offsetX.withRubberBand(
            min = -maxOffset,
            max = maxOffset,
            maxOvershoot = MaxOffsetOvershoot
        ),
        offsetY = offsetY.withRubberBand(
            min = -maxOffset,
            max = maxOffset,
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

private fun maxOffsetForScale(scale: Float): Float {
    return ((scale - MinWallpaperScale) / 2f).coerceAtLeast(0f)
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
