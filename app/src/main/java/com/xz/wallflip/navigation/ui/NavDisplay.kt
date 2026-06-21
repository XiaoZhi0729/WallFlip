package com.xz.wallflip.navigation.ui

import android.os.Build
import android.view.RoundedCorner
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import com.xz.wallflip.navigation.back.NavBackAnimation
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.navigation.transition.NavItemAppearance
import com.xz.wallflip.navigation.transition.swipe.SwipeNavTransition
import com.xz.wallflip.navigation.transition.zoom.ZoomNavTransition

val LocalCurrentNavTransition = compositionLocalOf<com.xz.wallflip.navigation.transition.NavTransition?> { null }

class NavItemLifecycleOwner : LifecycleOwner {
    private val registry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = registry
    
    fun updateState(state: Lifecycle.State) {
        registry.currentState = state
    }
}

class AbortJobHolder {
    var job: kotlinx.coroutines.Job? = null
}

@Composable
fun rememberDeviceCornerRadiusPx(): Float {
    val view = LocalView.current
    val density = LocalDensity.current
    return remember(view, density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val insets = view.rootWindowInsets
            val corner = insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT) 
                ?: insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)
            corner?.radius?.toFloat() ?: with(density) { 
                35.dp.toPx() 
            }
        } else {
            with(density) { 
                35.dp.toPx() 
            }
        }
    }
}

@Composable
fun <T : Any> NavDisplay(
    path: NavPath<T>,
    modifier: Modifier = Modifier,
    contentProvider: @Composable (key: T) -> Unit
) {
    val saveableStateHolder = rememberSaveableStateHolder()
    val density = LocalDensity.current
    val config = LocalConfiguration.current
    
    val fallbackWidth = with(density) { 
        config.screenWidthDp.dp.toPx() 
    }
    val fallbackHeight = with(density) { 
        config.screenHeightDp.dp.toPx() 
    }
    
    val scope = rememberCoroutineScope()
    val abortJob = remember { AbortJobHolder() }
    
    val deviceMaxCornerPx = rememberDeviceCornerRadiusPx()

    CompositionLocalProvider(
        LocalSharedTransitionState provides path.sharedTransitionState
    ) {
        val topState = path.states.lastOrNull()
        val topTransition = topState?.transition
        val topProgress = topTransition?.progress ?: 0f
        
        val canHandlePredictiveBack = topTransition?.isNotExiting == true

        PredictiveBackHandler(enabled = path.canGoBack && canHandlePredictiveBack) { progressFlow ->
            val currentState = path.states.lastOrNull() ?: return@PredictiveBackHandler
            val prevState = if (path.states.size > 1) {
                path.states[path.states.size - 2] 
            } else {
                null
            }
            val transition = currentState.transition
            
            abortJob.job?.cancel()

            currentState.backTransformation.isInBack = true
            prevState?.backTransformation?.isInBack = true
            transition.isPredictiveBacking = true 

            try {
                progressFlow.collect { event ->
                    val progress = event.progress
                    val s = 1f - (progress * 0.1f) 
                    
                    val screenWidth = NavBackAnimation.screenWidthPx.takeIf { 
                        it > 0f 
                    } ?: fallbackWidth
                    val maxOffset = screenWidth * 0.03f
                    val edgeSign = if (event.swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                    val tx = progress * maxOffset * edgeSign
                    
                    val screenHeight = NavBackAnimation.screenHeightPx.takeIf { 
                        it > 0f 
                    } ?: fallbackHeight
                    val centerOffset = event.touchY - (screenHeight / 2f)
                    val ty = NavBackAnimation.translateYEasing.transform(progress) * (centerOffset / (screenHeight / 2f)) * NavBackAnimation.maxTranslationY * density.density
                    
                    prevState?.backTransformation?.snapTo(1f, 0f, 0f, 1f, progress * 25f, 0f)
                    currentState.backTransformation.snapTo(s, tx, ty, 1f, 0f, 1f)
                }
                
                scope.launch {
                    try {
                        coroutineScope {
                            launch { 
                                prevState?.backTransformation?.resetSmoothly() 
                            } 
                            
                            launch { 
                                currentState.backTransformation.resetSmoothly() 
                            }
                            
                            launch { 
                                transition.exit() 
                            } 
                        }
                        
                        currentState.backTransformation.reset()
                        prevState?.backTransformation?.reset()
                        transition.isPredictiveBacking = false
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    }
                }
            } catch (e: Exception) {
                abortJob.job = scope.launch {
                    try {
                        coroutineScope {
                            launch { 
                                currentState.backTransformation.resetSmoothly() 
                            }
                            launch { 
                                prevState?.backTransformation?.resetSmoothly() 
                            }
                        }
                        currentState.backTransformation.reset()
                        prevState?.backTransformation?.reset()
                        transition.isPredictiveBacking = false
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    }
                }
            }
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { 
                    NavBackAnimation.screenWidthPx = it.width.toFloat()
                    NavBackAnimation.screenHeightPx = it.height.toFloat()
                }
        ) {
            val totalStates = path.states.size
            
            for (index in 0 until totalStates) {
                val state = path.states[index]
                val isTop = index == totalStates - 1
                val isVisible = index >= totalStates - 2 

                key(state.key) {
                    val itemLifecycleOwner = remember(state.key) { 
                        NavItemLifecycleOwner() 
                    }

                    DisposableEffect(isTop, isVisible) {
                        val targetState = when {
                            isTop -> Lifecycle.State.RESUMED     
                            isVisible -> Lifecycle.State.STARTED 
                            else -> Lifecycle.State.CREATED      
                        }
                        itemLifecycleOwner.updateState(targetState)
                        onDispose {
                            if (!path.states.any { 
                                it.key == state.key 
                            }) {
                                itemLifecycleOwner.updateState(Lifecycle.State.DESTROYED)
                                saveableStateHolder.removeState(state.key.toString())
                            }
                        }
                    }

                    val screenContent = remember(state.key) {
                        movableContentOf {
                            CompositionLocalProvider(
                                LocalLifecycleOwner provides itemLifecycleOwner,
                                LocalCurrentNavTransition provides state.transition
                            ) {
                                saveableStateHolder.SaveableStateProvider(state.key.toString()) {
                                    contentProvider(state.item)
                                }
                            }
                        }
                    }

                    if (isVisible) {
                        val isBackground = !isTop

                        Box(
                            modifier = Modifier.graphicsLayer {
                                if (state.backTransformation.isActive) {
                                    val currentScale = state.backTransformation.scale.value
                                    scaleX = currentScale
                                    scaleY = currentScale
                                    translationX = state.backTransformation.translateX.value
                                    translationY = state.backTransformation.translateY.value
                                    alpha = state.backTransformation.alpha.value
                                    
                                    if (state.backTransformation.blurRadius.value > 0f) {
                                        renderEffect = BlurEffect(
                                            state.backTransformation.blurRadius.value, 
                                            state.backTransformation.blurRadius.value
                                        )
                                    } else {
                                        renderEffect = null
                                    }
                                    
                                    val currentCorner = deviceMaxCornerPx * state.backTransformation.cornerProgress.value
                                    val isExiting = state.transition.appearance == NavItemAppearance.Exiting || state.transition.appearance == NavItemAppearance.Exited
                                    val isFullyEntered = state.transition.progress == 0f
                                    
                                    if (currentCorner > 0f && !isExiting && isFullyEntered) {
                                        shape = RoundedCornerShape(currentCorner)
                                        clip = true
                                        
                                        val shadowProgress = if (deviceMaxCornerPx > 0f) {
                                            (currentCorner / deviceMaxCornerPx).coerceIn(0f, 1f) 
                                        } else {
                                            0f
                                        }
                                        shadowElevation = 25.dp.toPx() * shadowProgress
                                        spotShadowColor = Color.Black.copy(alpha = 0.35f * shadowProgress)
                                        ambientShadowColor = Color.Black.copy(alpha = 0.15f * shadowProgress)
                                    }
                                }
                            }
                        ) {
                            if (isBackground && topTransition != null) {
                                topTransition.BackgroundContent(topProgress = topProgress) {
                                    Box(Modifier.fillMaxSize()) {
                                        screenContent()
                                        Spacer(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .pointerInput(Unit) {
                                                    awaitPointerEventScope {
                                                        while (true) {
                                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                                            event.changes.forEach { 
                                                                it.consume() 
                                                            }
                                                        }
                                                    }
                                                }
                                        )
                                    }
                                }
                            } else {
                                state.transition.Content(topProgress = state.transition.progress) {
                                    Box(Modifier.fillMaxSize()) {
                                        screenContent()
                                        
                                        val isFlightMode by remember(state.transition) {
                                            derivedStateOf {
                                                val isZoomTransformed = (state.transition as? ZoomNavTransition)?.let {
                                                    it.scaleAnim.value < 1f || it.offsetXAnim.value != 0f || it.offsetYAnim.value != 0f
                                                } ?: false
                                                
                                                val isSwipeTransformed = (state.transition as? SwipeNavTransition)?.let {
                                                    it.progressAnim.value > 0f
                                                } ?: false

                                                state.transition.appearance != NavItemAppearance.Entered ||
                                                state.backTransformation.isActive ||
                                                isZoomTransformed || isSwipeTransformed
                                            }
                                        }

                                        if (isFlightMode) {
                                            Spacer(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .pointerInput(Unit) {
                                                        awaitPointerEventScope {
                                                            while (true) {
                                                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                                                event.changes.forEach { 
                                                                    it.consume() 
                                                                }
                                                            }
                                                        }
                                                    }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier.graphicsLayer { 
                                alpha = 0f 
                            }
                        ) {
                            screenContent()
                        }
                    }
                }
            }
        }
    }
}