package com.xz.wallflip.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.data.model.WallpaperTransform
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
    useTransform: Boolean = true
) {
    val explicitSize = size
    val shape = miuixShape(8.dp)
    val thumbModifier = Modifier
        .then(
            if (explicitSize != null) {
                Modifier.width(explicitSize).height(explicitSize * (19.5f / 9f))
            } else {
                Modifier.fillMaxWidth().aspectRatio(9f / 19.5f)
            }
        )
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
                if (useTransform) {
                    TransformedWallpaperImage(
                        model = source.uri,
                        transform = source.portraitTransform
                    )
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
                        imageVector = MiuixIcons.Photos,
                        contentDescription = "添加壁纸",
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
fun TransformedWallpaperImage(
    model: Any,
    transform: WallpaperTransform,
    backdrop: LayerBackdrop? = null,
    modifier: Modifier = Modifier
) {
    AsyncImage(
        model = model,
        contentDescription = "壁纸预览",
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = transform.scale.coerceAtLeast(1f)
                scaleY = transform.scale.coerceAtLeast(1f)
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
