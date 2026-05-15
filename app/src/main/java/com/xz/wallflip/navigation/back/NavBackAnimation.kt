package com.xz.wallflip.navigation.back

import androidx.compose.animation.core.CubicBezierEasing

object NavBackAnimation {
    const val maxTranslation = 16f 
    const val maxTranslationY = 48f
    
    val scaleEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
    val translateXEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
    val translateYEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

    var screenWidthPx = 0f
    var screenHeightPx = 0f
}