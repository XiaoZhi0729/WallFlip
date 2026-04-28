package com.xz.wallflip.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.xz.wallflip.data.model.WallpaperSource
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixShape

@Composable
fun WallpaperThumbnail(
    source: WallpaperSource?,
    modifier: Modifier = Modifier,
    size: Dp? = 80.dp,
    onClick: (() -> Unit)? = null,
    showBorder: Boolean = false,
    showBackground: Boolean = true
) {
    val explicitSize = size
    val shape = miuixShape(8.dp)
    val thumbModifier = Modifier
        .then(
            if (explicitSize != null) {
                Modifier.width(explicitSize).height(explicitSize * 1.6f)
            } else {
                Modifier.fillMaxWidth().aspectRatio(9f / 16f)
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
                AsyncImage(
                    model = source.uri,
                    contentDescription = "壁纸预览",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            is WallpaperSource.NetworkImage -> {
                AsyncImage(
                    model = source.url,
                    contentDescription = "壁纸预览",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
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
                        imageVector = Icons.Outlined.Wallpaper,
                        contentDescription = "添加壁纸",
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}
