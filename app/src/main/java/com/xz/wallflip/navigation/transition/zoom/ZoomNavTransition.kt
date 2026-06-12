package com.xz.wallflip.navigation.transition.zoom

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import com.xz.wallflip.navigation.transition.NavItemAppearance
import com.xz.wallflip.navigation.transition.NavTransition
import com.xz.wallflip.navigation.transition.NavAnimationSpecs
import com.xz.wallflip.navigation.ui.rememberDeviceCornerRadiusPx

class ZoomNavTransition(
    private val onPop: () -> Unit,
    override val animationScope: CoroutineScope,
    val sharedState: ZoomNavTransitionState,
    var sharedElementKey: String? = null,
    isRoot: Boolean = false
) : NavTransition() {

    val progressAnim = Animatable(if (isRoot) 0f else 1f)
    override val progress: Float 
        get() {
            return progressAnim.value
        }
    
    val expandedCornerAnim = Animatable(if (isRoot) 0f else 1f)
    
    val scaleAnim = Animatable(1f)
    val rotAnim = Animatable(0f)
    val offsetXAnim = Animatable(0f)
    val offsetYAnim = Animatable(0f)
    
    var screenWidth = 0f
    var screenHeight = 0f

    override val modifier: Modifier = Modifier

    @Composable
    override fun Content(topProgress: Float, content: @Composable () -> Unit) {
        val maxCornerPx = rememberDeviceCornerRadiusPx()
        val elementKey = sharedElementKey
        
        Box(
            contentAlignment = androidx.compose.ui.Alignment.Center,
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

                    if (sharedContent != null) {
                        Box(
                            contentAlignment = androidx.compose.ui.Alignment.Center,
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
                                    val baseProxyAlpha = when {
                                        tP <= 0.85f -> 1f
                                        else -> 1f - ((tP - 0.85f) / 0.15f)
                                    }
                                    alpha = baseProxyAlpha.coerceIn(0f, 1f)
                                    
                                    if (alpha <= 0f) return@graphicsLayer
                                    val startW = topRect.width
                                    val startH = topRect.height
                                    val startCx = topRect.left + startW / 2f
                                    val startCy = topRect.top + startH / 2f
                                    val effectiveHalfW = if (screenWidth > 0f) screenWidth / 2f else size.width / 2f
                                    val effectiveHalfH = if (screenHeight > 0f) screenHeight / 2f else size.height / 2f
                                    val curCx = startCx + (effectiveHalfW - startCx) * tP
                                    val curCy = startCy + (effectiveHalfH - startCy) * tP
                                    val easeOutManual = if (appearance == NavItemAppearance.Exiting) tP else 1f
                                    translationX = (curCx - effectiveHalfW) + offsetXAnim.value * easeOutManual
                                    translationY = (curCy - effectiveHalfH) + offsetYAnim.value * easeOutManual
                                    scaleX = 1f + (scaleAnim.value - 1f) * easeOutManual
                                    scaleY = scaleX
                                    rotationZ = rotAnim.value * easeOutManual
                                    
                                    val safeSourceCorner = sharedState.sharedElementCorners[elementKey] ?: 0f
                                    val landingRatio = (topProgress / 0.05f).coerceIn(0f, 1f)
                                    val currentMaxCorner = if (isPredictiveBacking) {
                                        maxCornerPx 
                                    } else {
                                        maxOf(expandedCornerAnim.value.coerceIn(0f, 1f), landingRatio) * maxCornerPx
                                    }
                                    
                                    val flightCorner = safeSourceCorner * (1f - tP) + currentMaxCorner * tP
                                    val dragCorner = currentMaxCorner * maxOf(kotlin.math.abs(1f - scaleAnim.value) / 0.05f, Offset(offsetXAnim.value, offsetYAnim.value).getDistance() / 50f).coerceIn(0f, 1f)
                                    val curCorner = maxOf(flightCorner, dragCorner)
                                    
                                    val shapeCornerPx = if (scaleX > 0f) curCorner / scaleX else 0f
                                    shape = RoundedCornerShape(shapeCornerPx)
                                    clip = true
                                }
                        ) { 
                            sharedContent.invoke() 
                        }
                    }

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

                                val baseBAlpha = when {
                                    t <= 0.1f -> 0f
                                    t <= 0.8f -> (t - 0.1f) / 0.7f
                                    else -> 1f
                                }
                                
                                val easeOutManual = if (appearance == NavItemAppearance.Exiting) t else 1f
                                val mScale = 1f + (scaleAnim.value - 1f) * easeOutManual
                                val mTx = offsetXAnim.value * easeOutManual
                                val mTy = offsetYAnim.value * easeOutManual
                                val mRot = rotAnim.value * easeOutManual

                                scaleX = (curW / endW) * mScale
                                scaleY = (curH / endH) * mScale
                                translationX = (curCx - endCx) + mTx
                                translationY = (curCy - endCy) + mTy
                                rotationZ = mRot
                                alpha = baseBAlpha.coerceIn(0f, 1f)

                                val safeSourceCorner = sharedState.sharedElementCorners[elementKey] ?: 0f
                                val landingRatio = (topProgress / 0.05f).coerceIn(0f, 1f)
                                val currentMaxCorner = if (isPredictiveBacking) {
                                    maxCornerPx 
                                } else {
                                    maxOf(expandedCornerAnim.value.coerceIn(0f, 1f), landingRatio) * maxCornerPx
                                }
                                
                                val flightCorner = safeSourceCorner * (1f - t) + currentMaxCorner * t
                                val dragCorner = currentMaxCorner * maxOf(kotlin.math.abs(1f - scaleAnim.value) / 0.05f, Offset(offsetXAnim.value, offsetYAnim.value).getDistance() / 50f).coerceIn(0f, 1f)
                                val curCorner = maxOf(flightCorner, dragCorner)
                                
                                val shapeCornerPx = if (scaleX > 0f) curCorner / scaleX else 0f
                                shape = RoundedCornerShape(shapeCornerPx)
                                clip = true
                                
                                val isShrinking = topProgress > 0f || scaleAnim.value < 1f || offsetXAnim.value != 0f || offsetYAnim.value != 0f
                                val isOuterShadowHandling = isPredictiveBacking && topProgress == 0f
                                if (isShrinking && !isOuterShadowHandling) {
                                    shadowElevation = 25.dp.toPx()
                                    spotShadowColor = Color.Black.copy(alpha = 0.60f)
                                    ambientShadowColor = Color.Black.copy(alpha = 0.40f)
                                } else {
                                    shadowElevation = 0f
                                }
                            }
                    ) { 
                        content() 
                    }
                    
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scaleAnim.value * (1f - topProgress * 0.2f)
                                scaleY = scaleX
                                rotationZ = rotAnim.value
                                translationX = offsetXAnim.value
                                translationY = offsetYAnim.value
                                
                                val baseAlpha = if (appearance == NavItemAppearance.Exiting) {
                                    ((1f - topProgress - 0.5f) * 2f).coerceIn(0f, 1f) 
                                } else {
                                    (1f - topProgress).coerceIn(0f, 1f)
                                }
                                alpha = baseAlpha.coerceIn(0f, 1f)
                                
                                val landingRatio = (topProgress / 0.05f).coerceIn(0f, 1f)
                                val currentRatio = if (isPredictiveBacking) 1f else maxOf(expandedCornerAnim.value.coerceIn(0f, 1f), landingRatio)
                                val curCorner = currentRatio * maxCornerPx
                                
                                val shapeCornerPx = if (scaleX > 0f) curCorner / scaleX else 0f
                                shape = RoundedCornerShape(shapeCornerPx)
                                clip = true
                                
                                val isShrinking = topProgress > 0f || scaleAnim.value < 1f || offsetXAnim.value != 0f || offsetYAnim.value != 0f
                                val isOuterShadowHandling = isPredictiveBacking && topProgress == 0f
                                if (isShrinking && !isOuterShadowHandling) {
                                    shadowElevation = 25.dp.toPx()
                                    spotShadowColor = Color.Black.copy(alpha = 0.60f)
                                    ambientShadowColor = Color.Black.copy(alpha = 0.40f)
                                } else { 
                                    shadowElevation = 0f 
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
                            scaleX = scaleAnim.value * (1f - topProgress * 0.2f)
                            scaleY = scaleX
                            rotationZ = rotAnim.value
                            translationX = offsetXAnim.value
                            translationY = offsetYAnim.value
                            
                            val baseAlpha = if (appearance == NavItemAppearance.Exiting) {
                                ((1f - topProgress - 0.5f) * 2f).coerceIn(0f, 1f) 
                            } else {
                                (1f - topProgress).coerceIn(0f, 1f)
                            }
                            alpha = baseAlpha.coerceIn(0f, 1f)
                            
                            val landingRatio = (topProgress / 0.05f).coerceIn(0f, 1f)
                            val currentRatio = if (isPredictiveBacking) 1f else maxOf(expandedCornerAnim.value.coerceIn(0f, 1f), landingRatio)
                            val curCorner = currentRatio * maxCornerPx
                            
                            val shapeCornerPx = if (scaleX > 0f) curCorner / scaleX else 0f
                            shape = RoundedCornerShape(shapeCornerPx)
                            clip = true
                            
                            val isShrinking = topProgress > 0f || scaleAnim.value < 1f || offsetXAnim.value != 0f || offsetYAnim.value != 0f
                            val isOuterShadowHandling = isPredictiveBacking && topProgress == 0f
                            if (isShrinking && !isOuterShadowHandling) {
                                shadowElevation = 25.dp.toPx()
                                spotShadowColor = Color.Black.copy(alpha = 0.60f)
                                ambientShadowColor = Color.Black.copy(alpha = 0.40f)
                            } else { 
                                shadowElevation = 0f 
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
                        alpha = if (scaleAnim.value != 1f || offsetXAnim.value != 0f || offsetYAnim.value != 0f || t > 0f) {
                            (if (sharedElementKey != null && sharedState.sharedElementRects[sharedElementKey] != null) 0.6f else 0.4f) * t
                        } else {
                            0f
                        }
                    }
                    .background(Color.Black)
            )
        }
    }

    override suspend fun enter() {
        appearance = NavItemAppearance.Entering
        withFrameNanos {}
        expandedCornerAnim.snapTo(1f) 
        
        sharedElementKey?.let { 
            if (!sharedState.hiddenElementKeys.contains(it)) {
                sharedState.hiddenElementKeys.add(it) 
            }
        }
        
        coroutineScope { 
            launch { 
                progressAnim.snapTo(1f) 
            }
            launch { 
                scaleAnim.snapTo(1f) 
            }
            launch { 
                offsetXAnim.snapTo(0f) 
            }
            launch { 
                offsetYAnim.snapTo(0f) 
            }
            launch { 
                rotAnim.snapTo(0f) 
            }
        }
        
        try {
            progressAnim.animateTo(0f, NavAnimationSpecs.Default.zoomEnter)
            expandedCornerAnim.animateTo(0f, tween(150, easing = LinearOutSlowInEasing))
        } finally {
            appearance = NavItemAppearance.Entered
        }
    }

    override suspend fun exit() {
        if (appearance == NavItemAppearance.Exiting) return
        appearance = NavItemAppearance.Exiting
        
        sharedElementKey?.let { 
            if (!sharedState.hiddenElementKeys.contains(it)) {
                sharedState.hiddenElementKeys.add(it) 
            }
        }
        
        try {
            if (isPredictiveBacking) {
                expandedCornerAnim.snapTo(1f)
            } else {
                animationScope.launch { 
                    expandedCornerAnim.animateTo(1f, tween(100)) 
                }
            }
            
            progressAnim.animateTo(1f, NavAnimationSpecs.Default.zoomExit)
        } finally {
            if (sharedElementKey != null) { 
                sharedState.hiddenElementKeys.remove(sharedElementKey) 
            }
            appearance = NavItemAppearance.Exited
            onPop()
        }
    }
}