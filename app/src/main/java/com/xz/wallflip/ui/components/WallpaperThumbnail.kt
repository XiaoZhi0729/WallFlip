package com.xz.wallflip.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.data.model.WallpaperTransform
import java.io.File
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Photos
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixShape

@Composable
fun WallpaperThumbnail(
    source: WallpaperSource?,
    modifier: Modifier = Modifier,
    size: Dp? = 80.dp,
    onClick: (() -> Unit)? = null,
    showBorder: Boolean = false,
    showBackground: Boolean = true,
    useTransform: Boolean = true,
    placeholderIcon: androidx.compose.ui.graphics.vector.ImageVector = MiuixIcons.Photos,
    fillParent: Boolean = false
) {
    val explicitSize = size
    val shape = miuixShape(8.dp)
    val sizeModifier = when {
        fillParent -> Modifier.fillMaxSize()
        explicitSize != null -> Modifier.width(explicitSize).height(explicitSize * (19.5f / 9f))
        else -> Modifier.fillMaxWidth().aspectRatio(9f / 19.5f)
    }
    val thumbModifier = Modifier
        .then(sizeModifier)
        .then(modifier)
        .then(
            if (showBorder) {
                Modifier.border(
                    width = 0.5.dp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions.copy(alpha = 0.12f),
                    shape = shape
                )
            } else Modifier
        )
        .clip(shape)
        .then(
            if (showBackground) {
                Modifier.background(MiuixTheme.colorScheme.surfaceVariant)
            } else Modifier
        )
        .then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        )
    Box(modifier = thumbModifier) {
        when (source) {
            is WallpaperSource.LocalImage -> {
                val configuration = LocalConfiguration.current
                val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
                val isLargeScreen = configuration.smallestScreenWidthDp >= 600
                val useLandscape = isLargeScreen && isLandscape
                val activeTransform = if (useLandscape) source.landscapeTransform else source.portraitTransform
                val activeCachePath = if (useLandscape) source.renderedLandscapeCachePath else source.renderedCachePath

                val renderedCacheFile = activeCachePath
                    ?.takeIf { useTransform && activeTransform.blurRadius > 0f }
                    ?.let(::File)
                    ?.takeIf { it.exists() }

                if (renderedCacheFile != null) {
                    AsyncImage(
                        model = renderedCacheFile,
                        contentDescription = "壁纸预览",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.Low
                    )
                } else if (useTransform) {
                    val density = LocalDensity.current
                    val blurRadiusInt = activeTransform.blurRadius.roundToInt()
                    val (targetRes, blurDp) = when {
                        blurRadiusInt <= 0  -> -1 to 0f
                        blurRadiusInt <= 6  -> 300 to 6f
                        blurRadiusInt <= 12 -> 150 to 16f
                        blurRadiusInt <= 18 -> 80 to 28f
                        else                -> 40 to 48f
                    }
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val containerWidth = constraints.maxWidth
                        val containerHeight = constraints.maxHeight
                        val imgW = source.imageWidth
                        val imgH = source.imageHeight
                        val hasImageSize = imgW > 0 && imgH > 0
                        val baseScale = if (hasImageSize) {
                            maxOf(containerWidth.toFloat() / imgW, containerHeight.toFloat() / imgH)
                        } else 1f
                        val drawnWidthPx = if (hasImageSize) imgW * baseScale else containerWidth.toFloat()
                        val drawnHeightPx = if (hasImageSize) imgH * baseScale else containerHeight.toFloat()
                        val drawnWidth = with(density) { drawnWidthPx.toDp() }
                        val drawnHeight = with(density) { drawnHeightPx.toDp() }
                        val context = LocalContext.current
                        val finalModel = remember(source.uri, targetRes, drawnWidthPx, drawnHeightPx) {
                            if (targetRes > 0 && drawnWidthPx > 0f && drawnHeightPx > 0f) {
                                val ratio = drawnHeightPx / drawnWidthPx
                                ImageRequest.Builder(context)
                                    .data(source.uri)
                                    .size(targetRes, (targetRes * ratio).roundToInt().coerceAtLeast(1))
                                    .scale(coil3.size.Scale.FILL)
                                    .build()
                            } else {
                                ImageRequest.Builder(context)
                                    .data(source.uri)
                                    .size(containerWidth.coerceAtLeast(1), containerHeight.coerceAtLeast(1))
                                    .scale(coil3.size.Scale.FILL)
                                    .build()
                            }
                        }
                        AsyncImage(
                            model = finalModel,
                            contentDescription = "壁纸预览",
                            modifier = Modifier
                                .align(Alignment.Center)
                                .requiredWidth(drawnWidth)
                                .requiredHeight(drawnHeight)
                                .graphicsLayer {
                                    scaleX = activeTransform.scale.coerceAtLeast(1f)
                                    scaleY = activeTransform.scale.coerceAtLeast(1f)
                                    // 只有知道图片原始尺寸时才应用平移，否则图片尺寸=容器尺寸，平移会露出空白
                                    if (hasImageSize) {
                                        translationX = activeTransform.offsetX * containerWidth.toFloat()
                                        translationY = activeTransform.offsetY * containerHeight.toFloat()
                                    }
                                    rotationZ = activeTransform.rotationDegrees
                                    renderEffect = if (blurDp > 0f) {
                                        val blurPx = with(density) { blurDp.dp.toPx() }
                                        BlurEffect(radiusX = blurPx, radiusY = blurPx, edgeTreatment = TileMode.Clamp)
                                    } else null
                                },
                            contentScale = ContentScale.Crop,
                            filterQuality = FilterQuality.Low,
                            colorFilter = if (activeTransform.brightness != 0f) ColorFilter.colorMatrix(brightnessColorMatrix(activeTransform.brightness)) else null
                        )
                    }
                } else {
                    AsyncImage(
                        model = source.uri,
                        contentDescription = "壁纸预览",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            is WallpaperSource.NetworkImage -> {
                if (useTransform) {
                    // ✨ 修正点 2：同步移除幽灵参数 ignoreBlur
                    TransformedWallpaperImage(
                        model = source.url,
                        transform = WallpaperTransform.Default
                    )
                } else {
                    AsyncImage(
                        model = source.url,
                        contentDescription = "壁纸预览",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            is WallpaperSource.SolidColor -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(source.color))
                )
            }
            null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = placeholderIcon,
                        contentDescription = "添加壁纸",
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
        }
    }
}

/**
 * 协同升级版：支持视口自适应补偿的高性能卡片模糊器
 */
@Composable
fun TransformedWallpaperImage(
    model: Any,
    transform: WallpaperTransform,
    backdrop: LayerBackdrop? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    
    // 🌟 核心修正：优先检查是否有预渲染好的磁盘缓存
    val cachePath = (transform as? WallpaperTransform)?.let { null } // WallpaperTransform 没有 cachePath，是 WallpaperSource.LocalImage 才有
    // 重来，我们需要从 source 获取 cachePath，但 TransformedWallpaperImage 只接收 model 和 transform
    // 实际上 model 如果是 String 且指向一个文件，我们可以直接用。
    // 但在 TransformedWallpaperImage 里，model 通常是原始 Uri。
    // 我们需要调整这个组件的接口，或者在调用处处理。
    
    // 检查 model 是否已经是缓存文件路径
    val isCached = model is java.io.File || (model is String && model.startsWith("/"))

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewWidthPx = constraints.maxWidth
        val viewHeightPx = constraints.maxHeight

        if (isCached) {
            // 如果已经是渲染好的缓存图，直接加载，不跑任何模糊逻辑
            AsyncImage(
                model = model,
                contentDescription = "壁纸预览(已渲染缓存)",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Low
            )
        } else {
            // 原有的实时渲染逻辑（兜底）
            val blurRadiusInt = transform.blurRadius.roundToInt()
            val (targetRes, blurDp) = when {
                blurRadiusInt <= 0  -> -1 to 0f
                blurRadiusInt <= 6  -> 300 to 6f
                blurRadiusInt <= 12 -> 150 to 16f
                blurRadiusInt <= 18 -> 80 to 28f
                else                -> 40 to 48f
            }

            LaunchedEffect(viewWidthPx, viewHeightPx, blurRadiusInt, targetRes, blurDp) {
                android.util.Log.d(
                    "WallFlipBlur", 
                    "[Thumbnail 卡片展示区] 卡片物理窗口宽: ${viewWidthPx}px, 高: ${viewHeightPx}px | " +
                    "降维目标宽: ${targetRes}px | " +
                    "固定模糊半径: ${blurDp}dp"
                )
            }

            val context = LocalContext.current
            val finalModel = remember(model, targetRes, viewWidthPx, viewHeightPx) {
                if (targetRes > 0 && viewWidthPx > 0 && viewHeightPx > 0) {
                    val ratio = viewHeightPx.toFloat() / viewWidthPx.toFloat()
                    coil3.request.ImageRequest.Builder(context)
                        .data(model)
                        .size(
                            width = targetRes,
                            height = (targetRes * ratio).roundToInt().coerceAtLeast(1)
                        )
                        .scale(coil3.size.Scale.FILL)
                        .build()
                } else {
                    coil3.request.ImageRequest.Builder(context)
                        .data(model)
                        .size(viewWidthPx, viewHeightPx)
                        .scale(coil3.size.Scale.FILL)
                        .build()
                }
            }

            AsyncImage(
                model = finalModel,
                contentDescription = "壁纸预览",
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = transform.scale.coerceAtLeast(1f)
                        scaleY = transform.scale.coerceAtLeast(1f)
                        translationX = transform.offsetX * size.width
                        translationY = transform.offsetY * size.height
                        rotationZ = transform.rotationDegrees
                        
                        renderEffect = if (blurDp > 0f) {
                            val blurPx = with(density) { blurDp.dp.toPx() }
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