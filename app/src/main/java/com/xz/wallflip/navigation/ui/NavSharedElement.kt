package com.xz.wallflip.navigation.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xz.wallflip.navigation.transition.zoom.ZoomNavTransitionState

val LocalSharedTransitionState = compositionLocalOf<ZoomNavTransitionState> { 
    error("No SharedState provided.") 
}

@Composable
fun NavSharedElement(
    key: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 0.dp,
    clipContent: Boolean = true,
    content: @Composable () -> Unit
) {
    val sharedState = LocalSharedTransitionState.current
    val isHidden = sharedState.hiddenElementKeys.contains(key)
    val alpha = if (isHidden) 0f else 1f

    DisposableEffect(key) {
        sharedState.registerSharedElement(key, content)
        onDispose { 
            sharedState.unregisterSharedElement(key) 
        }
    }
    
    val cornerPx = with(LocalDensity.current) { 
        cornerRadius.toPx() 
    }
    LaunchedEffect(cornerPx) {
        sharedState.sharedElementCorners[key] = cornerPx
    }

    Box(
        modifier = modifier
            .alpha(alpha)
            .then(if (clipContent) Modifier.clip(RoundedCornerShape(cornerPx)) else Modifier)
            .onGloballyPositioned { coordinates ->
                if (!isHidden) {
                    val position = coordinates.positionInRoot()
                    val size = coordinates.size

                    val trueRect = androidx.compose.ui.geometry.Rect(
                        left = position.x,
                        top = position.y,
                        right = position.x + size.width.toFloat(),
                        bottom = position.y + size.height.toFloat()
                    )

                    if (sharedState.sharedElementRects[key] != trueRect) {
                        sharedState.sharedElementRects[key] = trueRect
                    }
                }
            }
    ) {
        content()
    }
}