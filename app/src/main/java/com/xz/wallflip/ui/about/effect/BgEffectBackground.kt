package com.xz.wallflip.ui.about.effect

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntSize
import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun BgEffectBackground(
    dynamicBackground: Boolean,
    modifier: Modifier = Modifier,
    bgModifier: Modifier = Modifier,
    isFullSize: Boolean = false,
    effectBackground: Boolean = true,
    isOs3Effect: Boolean = true,
    alpha: () -> Float = { 1f },
    content: @Composable (BoxScope.() -> Unit),
) {
    val shaderSupported = remember { isRuntimeShaderSupported() }
    if (!shaderSupported) {
        Box(modifier = modifier, content = content)
        return
    }
    Box(
        modifier = modifier,
    ) {
        val surface = MiuixTheme.colorScheme.background
        val painter = remember(isOs3Effect) { BgEffectPainter(isOs3Effect) }
        val animTime = rememberFrameTimeSeconds(dynamicBackground)
        val isDark = isSystemInDarkTheme()
        val deviceType = DeviceType.PHONE

        val preset = remember(isDark, deviceType, isOs3Effect) {
            BgEffectConfig.get(deviceType, isDark, isOs3Effect)
        }

        val colorStage = remember { Animatable(0f) }

        LaunchedEffect(dynamicBackground, preset) {
            if (!dynamicBackground) return@LaunchedEffect
            var targetStage = 1f
            while (isActive) {
                delay((preset.colorInterpPeriod * 500).toLong())
                colorStage.animateTo(
                    targetValue = targetStage,
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 35f),
                )
                targetStage += 1f
            }
        }

        val backgroundLayer = rememberGraphicsLayer()

        key(isOs3Effect) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .then(bgModifier),
            ) {
                drawRect(surface)
                if (effectBackground) {
                    val drawHeight = if (isFullSize) size.height else size.height * 0.78f

                    val stage = colorStage.value
                    val base = stage.toInt()
                    val fraction = stage - base

                    val getColors = { index: Int ->
                        when (index % 4) {
                            0 -> preset.colors2
                            1 -> preset.colors1
                            2 -> preset.colors2
                            3 -> preset.colors3
                            else -> preset.colors2
                        }
                    }

                    val start = getColors(base)
                    val end = getColors(base + 1)
                    val currentColors = FloatArray(16) { i ->
                        start[i] + (end[i] - start[i]) * fraction
                    }

                    val downscale = 4f
                    val lowResWidth = (size.width / downscale).coerceAtLeast(1f)
                    val lowResHeight = (size.height / downscale).coerceAtLeast(1f)

                    painter.updateResolution(lowResWidth, lowResHeight)
                    painter.updatePresetIfNeeded(drawHeight / downscale, size.height / downscale, size.width / downscale, isDark)
                    painter.updateColors(currentColors)
                    painter.updateAnimTime(animTime())

                    backgroundLayer.record(size = IntSize(lowResWidth.toInt(), lowResHeight.toInt())) {
                        drawRect(painter.brush, alpha = alpha())
                    }

                    scale(downscale, downscale, androidx.compose.ui.geometry.Offset.Zero) {
                        drawLayer(backgroundLayer)
                    }
                }
            }
        }
        content()
    }
}
