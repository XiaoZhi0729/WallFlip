package com.xz.wallflip.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.xz.wallflip.data.model.WallpaperSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.miuixShape
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private val CardCornerRadius = 8.dp

@Composable
fun StackedWallpaperThumbnail(
    daySource: WallpaperSource?,
    nightSource: WallpaperSource?,
    size: Dp = 56.dp,
    stackOffset: Dp = 10.dp,
    backScale: Float = 0.95f
) {
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val cardShape = miuixShape(CardCornerRadius)

    val sources = remember(daySource, nightSource) {
        listOfNotNull(daySource, nightSource)
    }

    if (sources.isEmpty()) {
        WallpaperThumbnail(source = null, size = size, showBorder = true, showBackground = true)
        return
    }
    if (sources.size == 1) {
        Box(
            modifier = Modifier
                .shadow(elevation = 8.dp, shape = cardShape)
                .clip(cardShape)
        ) {
            WallpaperThumbnail(source = sources[0], size = size, showBorder = false, showBackground = false)
        }
        return
    }

    val cardHeightPx = with(density) { (size * 1.6f).toPx() }
    val stackOffsetPx = with(density) { stackOffset.toPx() }

    val scrollProgress = remember { Animatable(0f) }
    var animJob by remember { mutableStateOf<Job?>(null) }

    val exitSpring    = spring<Float>(stiffness = 550f, dampingRatio = 0.95f)
    val snapBackSpring = spring<Float>(stiffness = 380f, dampingRatio = 0.78f)

    val draggableState = rememberDraggableState { delta ->
        coroutineScope.launch {
            val next = scrollProgress.value - (delta / cardHeightPx) * 0.92f
            scrollProgress.snapTo(next.coerceAtLeast(floor(scrollProgress.value)))
        }
    }

    Box(
        modifier = Modifier
            .size(width = size, height = size * 1.6f + stackOffset)
            .graphicsLayer { clip = false }
            .draggable(
                state = draggableState,
                orientation = Orientation.Vertical,
                onDragStopped = { velocity ->
                    val cur = scrollProgress.value
                    val frac = cur - floor(cur)
                    val normVel = -velocity / cardHeightPx
                    val shouldSwitch = abs(normVel) > 0.5f || frac > 0.42f

                    animJob?.cancel()
                    animJob = coroutineScope.launch {
                        scrollProgress.animateTo(
                            targetValue = if (shouldSwitch) ceil(cur) else floor(cur),
                            animationSpec = if (shouldSwitch) exitSpring else snapBackSpring,
                            initialVelocity = normVel
                        )
                    }
                }
            )
    ) {
        val progress = scrollProgress.value
        val whole = floor(progress).toInt()
        val frac  = (progress - floor(progress)).coerceIn(0f, 1f)
        val n = sources.size
        val borderColor = MiuixTheme.colorScheme.onSurfaceVariantActions.copy(alpha = 0.12f)
        fun idx(offset: Int) = ((whole + offset) % n + n) % n

        // ── Layer 0: 未来 back 卡 ───────────────────────────────────────
        val fbFrac    = ((frac - 0.5f) / 0.5f).coerceIn(0f, 1f)
        val fbTranslY = (stackOffsetPx * (1f + 0.6f * (1f - fbFrac))).roundToInt()
        val fbScale   = backScale * (0.92f + 0.08f * fbFrac)

        Box(
            modifier = Modifier
                .offset { IntOffset(0, fbTranslY) }
                .graphicsLayer {
                    scaleX = fbScale
                    scaleY = fbScale
                    alpha  = fbFrac
                }
                .border(0.5.dp, borderColor, miuixShape(CardCornerRadius))
                .clip(miuixShape(CardCornerRadius))
        ) {
            WallpaperThumbnail(source = sources[idx(2)], size = size, showBorder = false, showBackground = false)
        }

        // ── Layer 1: 当前 back 卡 ───────────────────────────────────────
        val bTranslY = (stackOffsetPx * (1f - frac)).roundToInt()
        val bScale   = backScale + (1f - backScale) * frac
        val bElevation = with(density) { (2.dp + (14.dp - 2.dp) * frac).toPx() }

        Box(
            modifier = Modifier
                .offset { IntOffset(0, bTranslY) }
                .graphicsLayer {
                    scaleX = bScale
                    scaleY = bScale
                    shadowElevation = bElevation
                    shape = cardShape
                    clip = true
                }
        ) {
            WallpaperThumbnail(source = sources[idx(1)], size = size, showBorder = false, showBackground = false)
        }

        // ── Layer 2: 当前 front 卡 ──────────────────────────────────────
        val fTranslY = (-frac * cardHeightPx * 1.3f).roundToInt()
        val fAlpha   = (1f - frac * 1.6f).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .offset { IntOffset(0, fTranslY) }
                .shadow(elevation = 14.dp, shape = miuixShape(CardCornerRadius))
                .graphicsLayer { alpha = fAlpha }
                .clip(miuixShape(CardCornerRadius))
        ) {
            WallpaperThumbnail(source = sources[idx(0)], size = size, showBorder = false, showBackground = false)
        }
    }
}
