package com.xz.wallflip.navigation.back

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

class MutableBackTransformation {
    var isInBack by mutableStateOf(false)
    
    val scale = Animatable(1f)
    val translateX = Animatable(0f)
    val translateY = Animatable(0f)
    val alpha = Animatable(1f)
    val blurRadius = Animatable(0f)
    
    val cornerProgress = Animatable(0f)

    val isActive by derivedStateOf {
        isInBack || scale.value != 1f || translateX.value != 0f || translateY.value != 0f || alpha.value != 1f || blurRadius.value > 0f || cornerProgress.value > 0f
    }

    suspend fun snapTo(s: Float, tx: Float, ty: Float, a: Float, blur: Float, cornerRatio: Float = 0f) {
        scale.snapTo(s)
        translateX.snapTo(tx)
        translateY.snapTo(ty)
        alpha.snapTo(a)
        blurRadius.snapTo(blur)
        if (cornerProgress.value != cornerRatio) {
            cornerProgress.snapTo(cornerRatio)
        }
    }

    suspend fun resetSmoothly() {
        coroutineScope {
            launch {
                scale.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                translateX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                translateY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                alpha.animateTo(1f, tween(250))
            }
            launch {
                blurRadius.animateTo(0f, tween(250))
            }
        }
        cornerProgress.animateTo(0f, tween(150, easing = LinearOutSlowInEasing))
        isInBack = false
    }

    suspend fun reset() {
        scale.snapTo(1f)
        translateX.snapTo(0f)
        translateY.snapTo(0f)
        alpha.snapTo(1f)
        blurRadius.snapTo(0f)
        cornerProgress.snapTo(0f)
        isInBack = false
    }
}