package pulsus.navigation.transition.stretch

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import pulsus.navigation.transition.NavItemAppearance
import pulsus.navigation.transition.NavTransition
import pulsus.navigation.transition.NavDirection
import pulsus.navigation.transition.NavAnimationSpecs
import pulsus.navigation.transition.zoom.ZoomNavTransitionState

class StretchNavTransition(
    private val direction: NavDirection = NavDirection.Up,
    private val onPop: () -> Unit,
    override val animationScope: CoroutineScope,
    val sharedState: ZoomNavTransitionState,
    val sharedElementKey: String? = null,
    isRoot: Boolean = false
) : NavTransition() {

    val progressAnim = Animatable(if (isRoot) 0f else 1f)
    override val progress: Float 
        get() {
            return progressAnim.value
        }
    
    var screenWidth = 0f
    var screenHeight = 0f

    override val modifier: Modifier = if (isRoot) Modifier else Modifier.pointerInput(direction) {
        var activeDrag = false

        if (direction == NavDirection.Up || direction == NavDirection.Down) {
            detectVerticalDragGestures(
                onDragStart = { offset ->
                    if (appearance != NavItemAppearance.Exiting && appearance != NavItemAppearance.Exited) {
                        activeDrag = true
                    }
                },
                onDragEnd = {
                    if (activeDrag) {
                        activeDrag = false
                        if (progressAnim.value > 0.3f) {
                            animationScope.launch { 
                                exit() 
                            } 
                        } else {
                            animationScope.launch { 
                                progressAnim.animateTo(0f, NavAnimationSpecs.Default.stretchEnter)
                                appearance = NavItemAppearance.Entered
                            }
                        }
                    }
                },
                onDragCancel = {
                    if (activeDrag) {
                        activeDrag = false
                        animationScope.launch { 
                            progressAnim.animateTo(0f, NavAnimationSpecs.Default.stretchEnter)
                            appearance = NavItemAppearance.Entered
                        }
                    }
                },
                onVerticalDrag = { change, dragAmount ->
                    if (activeDrag && screenHeight > 0) {
                        val validDrag = if (direction == NavDirection.Up) dragAmount > 0 else dragAmount < 0
                        val sign = if (direction == NavDirection.Up) 1f else -1f
                        
                        if (validDrag || progressAnim.value > 0f) {
                            change.consume()
                            val newProgress = (progressAnim.value + (dragAmount * sign) / screenHeight).coerceIn(0f, 1f)
                            animationScope.launch { 
                                progressAnim.snapTo(newProgress) 
                            }
                        }
                    }
                }
            )
        } else {
            detectHorizontalDragGestures(
                onDragStart = { offset ->
                    if (appearance != NavItemAppearance.Exiting && appearance != NavItemAppearance.Exited) {
                        activeDrag = true
                    }
                },
                onDragEnd = {
                    if (activeDrag) {
                        activeDrag = false
                        if (progressAnim.value > 0.3f) {
                            animationScope.launch { 
                                exit() 
                            }
                        } else {
                            animationScope.launch { 
                                progressAnim.animateTo(0f, NavAnimationSpecs.Default.stretchEnter)
                                appearance = NavItemAppearance.Entered
                            }
                        }
                    }
                },
                onDragCancel = {
                    if (activeDrag) {
                        activeDrag = false
                        animationScope.launch { 
                            progressAnim.animateTo(0f, NavAnimationSpecs.Default.stretchEnter)
                            appearance = NavItemAppearance.Entered
                        }
                    }
                },
                onHorizontalDrag = { change, dragAmount ->
                    if (activeDrag && screenWidth > 0) {
                        val validDrag = if (direction == NavDirection.Left) dragAmount < 0 else dragAmount > 0
                        val sign = if (direction == NavDirection.Left) -1f else 1f
                        
                        if (validDrag || progressAnim.value > 0f) {
                            change.consume()
                            val newProgress = (progressAnim.value + (dragAmount * sign) / screenWidth).coerceIn(0f, 1f)
                            animationScope.launch { 
                                progressAnim.snapTo(newProgress) 
                            }
                        }
                    }
                }
            )
        }
    }

    @Composable
    override fun Content(topProgress: Float, content: @Composable () -> Unit) {
        val elementKey = sharedElementKey
        
        Box(
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { 
                    screenWidth = it.width.toFloat()
                    screenHeight = it.height.toFloat() 
                }
        ) {
            if (elementKey != null) {
                val topRect = sharedState.sharedElementRects[elementKey]
                
                if (topRect != null) {
                    val t = 1f - topProgress
                    val sharedContent = sharedState.sharedElements[elementKey]
                    
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val startW = topRect.width
                                val startH = topRect.height
                                val startCx = topRect.left + startW / 2f
                                val startCy = topRect.top + startH / 2f
                                val endW = size.width
                                val endH = size.height
                                val endCx = size.width / 2f
                                val endCy = size.height / 2f
                                
                                val curW = startW + (endW - startW) * t
                                val curH = startH + (endH - startH) * t
                                val curCx = startCx + (endCx - startCx) * t
                                val curCy = startCy + (endCy - startCy) * t

                                val uniformScale = maxOf(curW / endW, curH / endH)
                                scaleX = uniformScale
                                scaleY = uniformScale
                                
                                val scaledWidth = endW * uniformScale
                                val scaledHeight = endH * uniformScale

                                val currentLeft = endCx - scaledWidth / 2f
                                val currentRight = endCx + scaledWidth / 2f
                                val currentTop = endCy - scaledHeight / 2f
                                val currentBottom = endCy + scaledHeight / 2f

                                val targetLeft = curCx - curW / 2f
                                val targetRight = curCx + curW / 2f
                                val targetTop = curCy - curH / 2f
                                val targetBottom = curCy + curH / 2f

                                val clipW = curW / uniformScale
                                val clipH = curH / uniformScale
                                var clipLeft = (endW - clipW) / 2f
                                var clipTop = (endH - clipH) / 2f

                                when (direction) {
                                    NavDirection.Up -> {
                                        translationX = curCx - endCx
                                        translationY = targetTop - currentTop
                                        clipTop = 0f 
                                    }
                                    NavDirection.Down -> {
                                        translationX = curCx - endCx
                                        translationY = targetBottom - currentBottom
                                        clipTop = endH - clipH
                                    }
                                    NavDirection.Left -> {
                                        translationX = targetLeft - currentLeft
                                        translationY = curCy - endCy
                                        clipLeft = 0f
                                    }
                                    NavDirection.Right -> {
                                        translationX = targetRight - currentRight
                                        translationY = curCy - endCy
                                        clipLeft = endW - clipW
                                    }
                                }
                                
                                val safeSourceCorner = sharedState.sharedElementCorners[elementKey] ?: 0f
                                val curCorner = safeSourceCorner * (1f - t) + 35.dp.toPx() * t
                                val shapeCornerPx = if (uniformScale > 0f) curCorner / uniformScale else 0f
                                
                                shape = object : Shape {
                                    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
                                        return Outline.Rounded(
                                            RoundRect(
                                                left = clipLeft, top = clipTop,
                                                right = clipLeft + clipW, bottom = clipTop + clipH,
                                                cornerRadius = CornerRadius(shapeCornerPx)
                                            )
                                        )
                                    }
                                }
                                clip = true
                                
                                val isShrinking = topProgress > 0f
                                if (isShrinking) {
                                    shadowElevation = 25.dp.toPx() * t
                                    spotShadowColor = Color.Black.copy(alpha = 0.35f)
                                    ambientShadowColor = Color.Black.copy(alpha = 0.15f)
                                } else {
                                    shadowElevation = 0f
                                }
                            }
                    ) { 
                        content() 
                    }

                    if (sharedContent != null) {
                        Box(
                            modifier = Modifier
                                .layout { measurable, constraints ->
                                    val tProxy = 1f - topProgress
                                    val startW = topRect.width
                                    val startH = topRect.height
                                    val endW = if (screenWidth > 0f) screenWidth else constraints.maxWidth.toFloat()
                                    val endH = if (screenHeight > 0f) screenHeight else constraints.maxHeight.toFloat()
                                    
                                    val curW = startW + (endW - startW) * tProxy
                                    val curH = startH + (endH - startH) * tProxy
                                    
                                    val placeable = measurable.measure(Constraints.fixed(curW.toInt().coerceAtLeast(1), curH.toInt().coerceAtLeast(1)))
                                    layout(placeable.width, placeable.height) { 
                                        placeable.placeRelative(0, 0) 
                                    }
                                }
                                .graphicsLayer {
                                    val tP = 1f - topProgress
                                    
                                    alpha = (1f - tP * 1.3f).coerceIn(0f, 1f) 
                                    if (alpha <= 0f) return@graphicsLayer
                                    
                                    val startW = topRect.width
                                    val startH = topRect.height
                                    val startCx = topRect.left + startW / 2f
                                    val startCy = topRect.top + startH / 2f
                                    val curCx = startCx + (screenWidth / 2f - startCx) * tP
                                    val curCy = startCy + (screenHeight / 2f - startCy) * tP
                                    
                                    translationX = curCx - size.width / 2f
                                    translationY = curCy - size.height / 2f
                                    
                                    val safeSourceCorner = sharedState.sharedElementCorners[elementKey] ?: 0f
                                    val curCorner = safeSourceCorner * (1f - tP) + 35.dp.toPx() * tP
                                    shape = RoundedCornerShape(curCorner)
                                    clip = true
                                }
                        ) { 
                            sharedContent.invoke() 
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { 
                                when (direction) {
                                    NavDirection.Up -> translationY = size.height * topProgress
                                    NavDirection.Down -> translationY = -size.height * topProgress
                                    NavDirection.Left -> translationX = size.width * topProgress
                                    NavDirection.Right -> translationX = -size.width * topProgress
                                }
                                
                                val maxRadiusPx = 35.dp.toPx()
                                val cornerFactor = (topProgress / 0.05f).coerceIn(0f, 1f)
                                val curCorner = maxRadiusPx * cornerFactor
                                shape = RoundedCornerShape(curCorner)
                                clip = topProgress > 0f
                                
                                if (topProgress > 0f) {
                                    shadowElevation = 25.dp.toPx()
                                    spotShadowColor = Color.Black.copy(alpha = 0.35f)
                                    ambientShadowColor = Color.Black.copy(alpha = 0.15f)
                                }
                            }
                    ) { 
                        content() 
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { 
                            when (direction) {
                                NavDirection.Up -> translationY = size.height * topProgress
                                NavDirection.Down -> translationY = -size.height * topProgress
                                NavDirection.Left -> translationX = size.width * topProgress
                                NavDirection.Right -> translationX = -size.width * topProgress
                            }
                            
                            val maxRadiusPx = 35.dp.toPx()
                            val cornerFactor = (topProgress / 0.05f).coerceIn(0f, 1f)
                            val curCorner = maxRadiusPx * cornerFactor
                            shape = RoundedCornerShape(curCorner)
                            clip = topProgress > 0f
                            
                            if (topProgress > 0f) {
                                shadowElevation = 25.dp.toPx()
                                spotShadowColor = Color.Black.copy(alpha = 0.35f)
                                ambientShadowColor = Color.Black.copy(alpha = 0.15f)
                            }
                        }
                ) { 
                    content() 
                }
            }
        }
    }

    @Composable
    override fun BackgroundContent(topProgress: Float, content: @Composable () -> Unit) {
        Box(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val t = 1f - topProgress
                        renderEffect = if (25f * t > 0.5f) BlurEffect(25f * t, 25f * t) else null
                    }
            ) { 
                content() 
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val t = 1f - topProgress
                        alpha = if (topProgress < 1f) 0.6f * t else 0f
                    }
                    .background(Color.Black)
            )
        }
    }

    override suspend fun enter() {
        appearance = NavItemAppearance.Entering
        withFrameNanos {}
        sharedElementKey?.let { 
            if (!sharedState.hiddenElementKeys.contains(it)) {
                sharedState.hiddenElementKeys.add(it) 
            }
        }
        
        try {
            progressAnim.snapTo(1f)
            progressAnim.animateTo(0f, NavAnimationSpecs.Default.stretchEnter)
        } finally {
            appearance = NavItemAppearance.Entered
        }
    }

    override suspend fun exit() {
        if (appearance == NavItemAppearance.Exiting) return
        appearance = NavItemAppearance.Exiting
        
        try {
            progressAnim.animateTo(1f, NavAnimationSpecs.Default.stretchExit)
        } finally {
            if (sharedElementKey != null) { 
                sharedState.hiddenElementKeys.remove(sharedElementKey) 
            }
            appearance = NavItemAppearance.Exited
            onPop()
        }
    }
}