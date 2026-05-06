package com.xz.wallflip.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.getRoundedCorner
import androidx.navigation3.ui.isInMultiWindowMode
import kotlin.math.max
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.shapes.AbsoluteSmoothUnevenRoundedCornerShape
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Launcher-style reveal used when the editor is opened from the home FAB.
 *
 * The FAB-colored surface grows first. The editor content is revealed only after
 * the motion has covered enough area to avoid showing a tiny editor preview.
 */
@Composable
fun ZoomRevealOverlay(
    fabBounds: FabBounds,
    onDismissed: () -> Unit,
    onProgressChanged: (Float) -> Unit = {},
    content: @Composable (requestClose: () -> Unit) -> Unit
) {
    val progress = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    val latestOnProgressChanged by androidx.compose.runtime.rememberUpdatedState(onProgressChanged)
    val latestOnDismissed by androidx.compose.runtime.rememberUpdatedState(onDismissed)

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 560,
                easing = FastOutSlowInEasing
            )
        )
    }

    LaunchedEffect(closing) {
        if (!closing) return@LaunchedEffect
        progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = 420,
                easing = FastOutSlowInEasing
            )
        )
        latestOnDismissed()
    }

    LaunchedEffect(progress) {
        snapshotFlow { progress.value.coerceIn(0f, 1f) }
            .collect { latestOnProgressChanged(it) }
    }

    val requestClose: () -> Unit = { if (!closing) closing = true }

    BackHandler(enabled = !closing) { requestClose() }

    val p = progress.value.coerceIn(0f, 1f)
    val settledProgress = p.coerceIn(0f, 1f)
    val pageAlpha = delayedProgress(settledProgress, start = 0.46f, end = 0.78f)
    val buttonAlpha = 1f - delayedProgress(settledProgress, start = 0.28f, end = 0.58f)
    val surfaceColor = lerpColor(
        MiuixTheme.colorScheme.primary,
        MiuixTheme.colorScheme.background,
        delayedProgress(settledProgress, start = 0.38f, end = 0.72f)
    )
    val density = LocalDensity.current
    val iconSize = 28.dp
    val iconSizePx = with(density) { iconSize.toPx() }
    val screenCorner = if (!isInMultiWindowMode()) getRoundedCorner() else 0.dp
    val smoothRounding = MiuixTheme.smoothRounding

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val sw = size.width
                    val sh = size.height
                    if (sw == 0f || sh == 0f) return@graphicsLayer

                    val screenCenterX = sw / 2f
                    val screenCenterY = sh / 2f
                    val startTranslationX = fabBounds.centerX - screenCenterX
                    val startTranslationY = fabBounds.centerY - screenCenterY
                    val startScaleX = (fabBounds.width / sw).coerceIn(0.01f, 1f)
                    val startScaleY = (fabBounds.height / sh).coerceIn(0.01f, 1f)
                    val currentScaleX = lerp(startScaleX, 1f, p)
                    val currentScaleY = lerp(startScaleY, 1f, p)

                    scaleX = currentScaleX
                    scaleY = currentScaleY
                    translationX = lerp(startTranslationX, 0f, settledProgress)
                    translationY = lerp(startTranslationY, 0f, settledProgress)
                    alpha = 1f

                    clip = true
                    // Match NavDisplay's system-corner source, then compensate for layer scaling
                    // so the visible screen corner does not flatten near the end of the motion.
                    shape = screenCornerShape(
                        corner = screenCorner / minOf(currentScaleX, currentScaleY).coerceAtLeast(0.01f),
                        smoothRounding = smoothRounding
                    )
                    shadowElevation = lerp(18f, 0f, settledProgress)

                    cameraDistance = 8f * max(sw, sh)
                }
                .background(surfaceColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = pageAlpha
                    }
            ) {
                content(requestClose)
            }
        }

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (fabBounds.centerX - iconSizePx / 2f).roundToInt(),
                        y = (fabBounds.centerY - iconSizePx / 2f).roundToInt()
                    )
                }
                .size(iconSize)
                .graphicsLayer {
                    alpha = buttonAlpha
                    val iconScale = lerp(1f, 0.72f, delayedProgress(settledProgress, 0.22f, 0.58f))
                    scaleX = iconScale
                    scaleY = iconScale
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = MiuixIcons.Add,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onPrimary
            )
        }
    }
}

private fun delayedProgress(progress: Float, start: Float, end: Float): Float {
    if (progress <= start) return 0f
    if (progress >= end) return 1f
    return FastOutSlowInEasing.transform((progress - start) / (end - start))
}

private fun lerp(start: Float, stop: Float, fraction: Float): Float {
    return start + (stop - start) * fraction
}

private fun screenCornerShape(
    corner: Dp,
    smoothRounding: Boolean
): Shape {
    return if (smoothRounding) {
        AbsoluteSmoothUnevenRoundedCornerShape(
            topLeft = corner,
            topRight = corner,
            bottomRight = corner,
            bottomLeft = corner
        )
    } else {
        AbsoluteRoundedCornerShape(corner)
    }
}
