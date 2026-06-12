package com.xz.wallflip.navigation.path

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import com.xz.wallflip.navigation.transition.NavItemAppearance
import com.xz.wallflip.navigation.transition.NavTransitionType
import com.xz.wallflip.navigation.transition.NavDirection
import com.xz.wallflip.navigation.transition.NoOpNavTransition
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

    fun updateTopSharedKey(newKey: String?) {
        val top = states.lastOrNull() ?: return
        val oldKey = top.sharedElementKey
        if (oldKey != null) sharedTransitionState.hiddenElementKeys.remove(oldKey)
        top.sharedElementKey = newKey
        (top.transition as? ZoomNavTransition)?.let { it.sharedElementKey = newKey }
        // Note: Don't add newKey to hiddenElementKeys here — let exit() handle it
        // Adding it here causes elements to be hidden prematurely before they compose
    }

    fun pop() {
        if (isNavigating || !canGoBack) return
        val last = states.last()
        if (last.transition.isExited) {
            states.remove(last)
            return
        }
        isNavigating = true
        animationScope.launch {
            try {
                last.transition.exit()
                states.remove(last)
            } finally {
                isNavigating = false
            }
        }
    }

    fun replaceRoot(item: T, type: NavTransitionType, sharedKey: String? = null) {
        if (isNavigating) return
        isNavigating = true

        val key = increment.intValue++
        val transition = createTransition(type, sharedKey, true)
        states.clear()
        states.add(NavItemState(key, item, transition, sharedKey, type))

        animationScope.launch {
            try {
                transition.appearance = NavItemAppearance.Entered
            } finally {
                isNavigating = false
            }
        }
    }

    fun pushAndClearHistory(item: T, type: NavTransitionType, sharedKey: String? = null) {
        if (isNavigating) return
        isNavigating = true

        val key = increment.intValue++
        val transition = createTransition(type, sharedKey, false)
        val newState = NavItemState(key, item, transition, sharedKey, type)
        states.add(newState)

        animationScope.launch {
            try {
                transition.enter()
            } finally {
                val idx = states.indexOf(newState)
                if (idx > 0) {
                    states.subList(0, idx).clear()
                }
                isNavigating = false
            }
        }
    }

    private fun createTransition(
        type: NavTransitionType, 
        sharedKey: String?, 
        isRoot: Boolean
    ) = when (type) {
        NavTransitionType.None -> NoOpNavTransition(
            onPop = {
                pop()
            },
            animationScope = animationScope
        )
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