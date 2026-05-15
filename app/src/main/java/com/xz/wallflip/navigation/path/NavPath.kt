package com.xz.wallflip.navigation.path

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import com.xz.wallflip.navigation.transition.NavItemAppearance
import com.xz.wallflip.navigation.transition.NavTransitionType
import com.xz.wallflip.navigation.transition.NavDirection
import com.xz.wallflip.navigation.transition.swipe.SwipeNavTransition
import com.xz.wallflip.navigation.transition.zoom.ZoomNavTransition
import com.xz.wallflip.navigation.transition.zoom.ZoomNavTransitionState
import com.xz.wallflip.navigation.transition.stretch.StretchNavTransition

val LocalNavigator = compositionLocalOf<NavPath<*>> { 
    error("No NavPath provided. Check if MainActivity wraps content in CompositionLocalProvider.") 
}

class NavPath<T : Any>(
    private val animationScope: CoroutineScope,
    val sharedTransitionState: ZoomNavTransitionState = ZoomNavTransitionState()
) {
    val states = mutableStateListOf<NavItemState<T>>()
    private var increment = mutableIntStateOf(0)
    private var isNavigating = false

    val canGoBack: Boolean 
        get() {
            return states.size > 1
        }

    fun push(item: T, type: NavTransitionType, sharedKey: String? = null) {
        if (isNavigating) return
        isNavigating = true
        
        val isRoot = states.isEmpty()
        val key = increment.intValue++
        val transition = createTransition(type, sharedKey, isRoot)
        val state = NavItemState(key, item, transition, sharedKey, type)
        states.add(state)
        
        animationScope.launch {
            try {
                if (isRoot) {
                    transition.appearance = NavItemAppearance.Entered
                } else {
                    transition.enter()
                }
            } finally {
                isNavigating = false
            }
        }
    }

    fun pop() {
        if (isNavigating || !canGoBack) return
        isNavigating = true
        
        val last = states.last()
        animationScope.launch {
            try {
                last.transition.exit()
                states.remove(last)
            } finally {
                isNavigating = false
            }
        }
    }

    private fun createTransition(
        type: NavTransitionType, 
        sharedKey: String?, 
        isRoot: Boolean
    ) = when (type) {
        NavTransitionType.SwipeUp -> SwipeNavTransition(
            direction = NavDirection.Up, 
            onPop = {
                pop()
            }, 
            animationScope = animationScope, 
            isRoot = isRoot
        )
        NavTransitionType.SwipeDown -> SwipeNavTransition(
            direction = NavDirection.Down, 
            onPop = {
                pop()
            }, 
            animationScope = animationScope, 
            isRoot = isRoot
        )
        NavTransitionType.SwipeLeft -> SwipeNavTransition(
            direction = NavDirection.Left, 
            onPop = {
                pop()
            }, 
            animationScope = animationScope, 
            isRoot = isRoot
        )
        NavTransitionType.SwipeRight -> SwipeNavTransition(
            direction = NavDirection.Right, 
            onPop = {
                pop()
            }, 
            animationScope = animationScope, 
            isRoot = isRoot
        )
        NavTransitionType.Zoom -> ZoomNavTransition(
            onPop = {
                pop()
            }, 
            animationScope = animationScope, 
            sharedState = sharedTransitionState, 
            sharedElementKey = sharedKey, 
            isRoot = isRoot
        )
        NavTransitionType.StretchUp -> StretchNavTransition(
            direction = NavDirection.Up, 
            onPop = {
                pop()
            }, 
            animationScope = animationScope, 
            sharedState = sharedTransitionState, 
            sharedElementKey = sharedKey, 
            isRoot = isRoot
        )
        NavTransitionType.StretchDown -> StretchNavTransition(
            direction = NavDirection.Down, 
            onPop = {
                pop()
            }, 
            animationScope = animationScope, 
            sharedState = sharedTransitionState, 
            sharedElementKey = sharedKey, 
            isRoot = isRoot
        )
        NavTransitionType.StretchLeft -> StretchNavTransition(
            direction = NavDirection.Left, 
            onPop = {
                pop()
            }, 
            animationScope = animationScope, 
            sharedState = sharedTransitionState, 
            sharedElementKey = sharedKey, 
            isRoot = isRoot
        )
        NavTransitionType.StretchRight -> StretchNavTransition(
            direction = NavDirection.Right, 
            onPop = {
                pop()
            }, 
            animationScope = animationScope, 
            sharedState = sharedTransitionState, 
            sharedElementKey = sharedKey, 
            isRoot = isRoot
        )
    }
}