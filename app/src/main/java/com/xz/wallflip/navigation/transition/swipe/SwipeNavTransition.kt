package com.xz.wallflip.navigation.transition.swipe

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import com.xz.wallflip.navigation.transition.NavItemAppearance
import com.xz.wallflip.navigation.transition.NavTransition
import com.xz.wallflip.navigation.transition.NavDirection
import com.xz.wallflip.navigation.transition.NavAnimationSpecs
import com.xz.wallflip.navigation.ui.rememberDeviceCornerRadiusPx

class SwipeNavTransition(
    private val direction: NavDirection = NavDirection.Right,
    private val onPop: () -> Unit,
    override val animationScope: CoroutineScope,
    isRoot: Boolean = false
) : NavTransition() {

    private var _fakeProgress by mutableFloatStateOf(if (isRoot) 0f else 1f)
    override val progress: Float 
        get() {
            return _fakeProgress
        }
    
    val progressAnim = Animatable(if (isRoot) 0f else 1f)
    val expandedCornerAnim = Animatable(if (isRoot) 0f else 1f)

    private var exitVelocity = 0f
    private var enterJob: Job? = null

    override val modifier: Modifier = if (isRoot) Modifier else Modifier.pointerInput(direction) {
        val edgeWidthPx = 50.dp.toPx() 
        var activeDrag = false
        var resetJob: Job? = null
        val velocityTracker = VelocityTracker()

        if (direction == NavDirection.Left || direction == NavDirection.Right) {
            detectHorizontalDragGestures(
                onDragStart = { offset ->
                    val isValidEdge = if (direction == NavDirection.Right) {
                        offset.x <= edgeWidthPx
                    } else {
                        offset.x >= size.width - edgeWidthPx
                    }
                    if (appearance != NavItemAppearance.Exiting && appearance != NavItemAppearance.Exited && isValidEdge) {
                        activeDrag = true
                        velocityTracker.resetTracking()
                        resetJob?.cancel() 
                        animationScope.launch { 
                            expandedCornerAnim.snapTo(1f) 
                        }
                    }
                },
                onDragEnd = {
                    if (activeDrag) {
                        activeDrag = false
                        val velocityX = velocityTracker.calculateVelocity().x
                        val sign = if (direction == NavDirection.Right) 1f else -1f
                        val progressVelocity = (velocityX * sign) / size.width
                        
                        if (progressAnim.value > 0.15f || progressVelocity > 0.5f) {
                            exitVelocity = progressVelocity.coerceAtLeast(0f)
                            animationScope.launch { 
                                exit() 
                            }
                        } else {
                            resetJob = animationScope.launch { 
                                progressAnim.animateTo(0f, NavAnimationSpecs.Default.swipeEnter, initialVelocity = progressVelocity)
                                expandedCornerAnim.animateTo(0f, tween(150, easing = LinearOutSlowInEasing))
                            }
                        }
                    }
                },
                onDragCancel = {
                    if (activeDrag) {
                        activeDrag = false
                        resetJob = animationScope.launch { 
                            progressAnim.animateTo(0f, NavAnimationSpecs.Default.swipeEnter)
                            expandedCornerAnim.animateTo(0f, tween(150, easing = LinearOutSlowInEasing))
                        }
                    }
                },
                onHorizontalDrag = { change, dragAmount ->
                    val w = size.width.toFloat()
                    if (activeDrag && w > 0f) {
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val sign = if (direction == NavDirection.Right) 1f else -1f
                        val delta = (dragAmount * sign) / w
                        val newProgress = (progressAnim.value + delta).coerceIn(0f, 1f)
                        animationScope.launch { 
                            progressAnim.snapTo(newProgress) 
                        }
                    }
                }
            )
        } else {
            detectVerticalDragGestures(
                onDragStart = { offset ->
                    val isValidEdge = if (direction == NavDirection.Down) {
                        offset.y <= edgeWidthPx
                    } else {
                        offset.y >= size.height - edgeWidthPx
                    }
                    if (appearance != NavItemAppearance.Exiting && appearance != NavItemAppearance.Exited && isValidEdge) {
                        activeDrag = true
                        velocityTracker.resetTracking()
                        resetJob?.cancel() 
                        animationScope.launch { 
                            expandedCornerAnim.snapTo(1f) 
                        }
                    }
                },
                onDragEnd = {
                    if (activeDrag) {
                        activeDrag = false
                        val velocityY = velocityTracker.calculateVelocity().y
                        val sign = if (direction == NavDirection.Down) 1f else -1f
                        val progressVelocity = (velocityY * sign) / size.height
                        
                        if (progressAnim.value > 0.15f || progressVelocity > 0.5f) {
                            exitVelocity = progressVelocity.coerceAtLeast(0f)
                            animationScope.launch { 
                                exit() 
                            }
                        } else {
                            resetJob = animationScope.launch { 
                                progressAnim.animateTo(0f, NavAnimationSpecs.Default.swipeEnter, initialVelocity = progressVelocity)
                                expandedCornerAnim.animateTo(0f, tween(150, easing = LinearOutSlowInEasing))
                            }
                        }
                    }
                },
                onDragCancel = {
                    if (activeDrag) {
                        activeDrag = false
                        resetJob = animationScope.launch { 
                            progressAnim.animateTo(0f, NavAnimationSpecs.Default.swipeEnter)
                            expandedCornerAnim.animateTo(0f, tween(150, easing = LinearOutSlowInEasing))
                        }
                    }
                },
                onVerticalDrag = { change, dragAmount ->
                    val h = size.height.toFloat()
                    if (activeDrag && h > 0f) {
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val sign = if (direction == NavDirection.Down) 1f else -1f
                        val delta = (dragAmount * sign) / h
                        val newProgress = (progressAnim.value + delta).coerceIn(0f, 1f)
                        animationScope.launch { 
                            progressAnim.snapTo(newProgress) 
                        }
                    }
                }
            )
        }
    }

    @Composable
    override fun Content(topProgress: Float, content: @Composable () -> Unit) {
        val maxCornerPx = rememberDeviceCornerRadiusPx()
        
        Box(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progressAnim.value.coerceIn(0f, 1f)
                    
                    when (direction) {
                        NavDirection.Up -> translationY = -size.height * p
                        NavDirection.Down -> translationY = size.height * p
                        NavDirection.Left -> translationX = -size.width * p
                        NavDirection.Right -> translationX = size.width * p
                    }
                    
                    val currentRatio = if (isPredictiveBacking) 1f else expandedCornerAnim.value.coerceIn(0f, 1f)
                    val currentRadiusPx = currentRatio * maxCornerPx
                    
                    if (p > 0f || currentRadiusPx > 0f) {
                        val isOuterShadowHandling = isPredictiveBacking && p == 0f
                        if (!isOuterShadowHandling) {
                            shadowElevation = 25.dp.toPx()
                            spotShadowColor = Color.Black.copy(alpha = 0.60f)
                            ambientShadowColor = Color.Black.copy(alpha = 0.40f)
                            shape = RoundedCornerShape(currentRadiusPx)
                            clip = true
                        } else {
                            shape = RoundedCornerShape(currentRadiusPx)
                            clip = true
                            shadowElevation = 0f
                        }
                    } else {
                        clip = false
                        shadowElevation = 0f
                    }
                }
        ) { 
            content() 
        }
    }

    @Composable
    override fun BackgroundContent(topProgress: Float, content: @Composable () -> Unit) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progressAnim.value.coerceIn(0f, 1f)
                    val parallax = if (isPredictiveBacking) 0f else (p - 1f) * 0.25f
                    
                    when (direction) {
                        NavDirection.Up -> translationY = -size.height * parallax
                        NavDirection.Down -> translationY = size.height * parallax
                        NavDirection.Left -> translationX = -size.width * parallax
                        NavDirection.Right -> translationX = size.width * parallax
                    }
                }
        ) {
            content()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { 
                        val p = progressAnim.value.coerceIn(0f, 1f)
                        alpha = (1f - p) * 0.4f 
                    }
                    .background(Color.Black)
            )
        }
    }

    override suspend fun enter() {
        if (appearance == NavItemAppearance.Exiting || appearance == NavItemAppearance.Exited) return
        
        coroutineScope {
            enterJob = coroutineContext[Job]
            
            appearance = NavItemAppearance.Entering
            withFrameNanos {}
            
            if (appearance != NavItemAppearance.Entering) return@coroutineScope
            
            _fakeProgress = 1f
            progressAnim.snapTo(1f) 
            expandedCornerAnim.snapTo(1f) 
            
            try {
                progressAnim.animateTo(0f, NavAnimationSpecs.Default.swipeEnter)
                expandedCornerAnim.animateTo(0f, tween(150, easing = LinearOutSlowInEasing))
            } finally {
                _fakeProgress = 0f
                if (appearance == NavItemAppearance.Entering) {
                    appearance = NavItemAppearance.Entered
                }
            }
        }
    }

    override suspend fun exit() {
        enterJob?.cancel() 
        
        if (appearance == NavItemAppearance.Exiting) return
        appearance = NavItemAppearance.Exiting
        _fakeProgress = 1f
        try {
            if (isPredictiveBacking) {
                expandedCornerAnim.snapTo(1f)
            } else {
                animationScope.launch { 
                    expandedCornerAnim.animateTo(1f, tween(100)) 
                }
            }
            progressAnim.animateTo(1f, NavAnimationSpecs.Default.swipeExit, initialVelocity = exitVelocity)
        } finally {
            appearance = NavItemAppearance.Exited
            onPop()
        }
    }
}