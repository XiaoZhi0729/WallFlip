package com.xz.wallflip.ui.modifier

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize

/**
 * 按压时产生 3D 倾斜的修饰符（类似 Windows 10 磁贴）。移植自 Cresto TiltModifier，
 * 唯一改动：glasense `Springs` → Compose `spring()`。
 *
 * 直接用 [pointerInput] + `PointerEventPass.Initial` 抢先消费，保证在可滚动容器内也零延迟反馈。
 *
 * @param maxTilt 最大倾斜角度（度）。
 * @param maxScale 按压时的缩放系数。
 * @param onClick 在元素边界内松手时回调（单击）。
 */
fun Modifier.tiltOnPress(
    maxTilt: Float = 20f,
    maxScale: Float = 0.98f,
    onClick: () -> Unit = {},
): Modifier = composed {
    var isPressed by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var tapOffset by remember { mutableStateOf(Offset.Zero) }

    // smooth：临界阻尼无回弹；bouncy：松手轻微回弹
    val pressSpec = spring<Float>(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow)
    val releaseSpec = spring<Float>(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)

    val tiltX by animateFloatAsState(
        targetValue = if (isPressed && size.height > 0) {
            val centerY = size.height / 2f
            val deltaY = (tapOffset.y - centerY) / centerY
            -deltaY.coerceIn(-1f, 1f) * maxTilt
        } else 0f,
        animationSpec = if (isPressed) pressSpec else releaseSpec,
        label = "tiltX",
    )

    val tiltY by animateFloatAsState(
        targetValue = if (isPressed && size.width > 0) {
            val centerX = size.width / 2f
            val deltaX = (tapOffset.x - centerX) / centerX
            deltaX.coerceIn(-1f, 1f) * maxTilt
        } else 0f,
        animationSpec = if (isPressed) pressSpec else releaseSpec,
        label = "tiltY",
    )

    val scale by animateFloatAsState(
        targetValue = if (isPressed) maxScale else 1f,
        animationSpec = if (isPressed) pressSpec else releaseSpec,
        label = "scale",
    )

    this
        .onGloballyPositioned { size = it.size }
        .pointerInput(onClick) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull()
                    if (change != null) {
                        if (change.pressed) {
                            isPressed = true
                            tapOffset = change.position
                        } else {
                            val releasedInside = change.position.x in 0f..size.width.toFloat() &&
                                change.position.y in 0f..size.height.toFloat()
                            if (isPressed && releasedInside) onClick()
                            isPressed = false
                        }
                    }
                }
            }
        }
        .graphicsLayer {
            rotationX = tiltX
            rotationY = tiltY
            scaleX = scale
            scaleY = scale
            cameraDistance = 12f * density
        }
}
