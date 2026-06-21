package com.xz.wallflip.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.shader.isRenderEffectSupported
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun rememberTopBarBlurBackdrop(
    surfaceColor: Color = MiuixTheme.colorScheme.background,
): LayerBackdrop {
    return rememberLayerBackdrop {
        drawRect(surfaceColor)
        drawContent()
    }
}

@Composable
fun BlurredTopBar(
    backdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val surfaceColor = MiuixTheme.colorScheme.background
    val blurEnabled = remember { isRenderEffectSupported() }
    val blurColors = remember(surfaceColor) {
        BlurColors(
            blendColors = listOf(
                BlendColorEntry(
                    color = surfaceColor.copy(alpha = 0.8f),
                    mode = BlurBlendMode.SrcOver,
                ),
            ),
        )
    }
    Box(
        modifier = modifier.textureBlur(
            backdrop = backdrop,
            shape = RectangleShape,
            blurRadius = 25f,
            colors = blurColors,
            enabled = blurEnabled,
        ),
    ) {
        content()
    }
}
