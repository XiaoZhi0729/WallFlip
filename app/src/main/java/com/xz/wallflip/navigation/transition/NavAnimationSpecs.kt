package com.xz.wallflip.navigation.transition

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.geometry.Offset

data class NavAnimationSpecs(
    val swipeEnter: SpringSpec<Float>,
    val swipeExit: SpringSpec<Float>,
    val zoomEnter: SpringSpec<Float>,
    val zoomExit: SpringSpec<Float>,
    val zoomPan: SpringSpec<Offset>,
    val stretchEnter: SpringSpec<Float>,
    val stretchExit: SpringSpec<Float>,
    val dialogEnter: SpringSpec<Float>,
    val dialogExit: SpringSpec<Float>,
    val backEnter: SpringSpec<Float>,
    val backExit: SpringSpec<Float>
) {
    companion object {
        val Default = NavAnimationSpecs(
            swipeEnter = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 300f,
                visibilityThreshold = 0.001f
            ),
            swipeExit = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 300f,
                visibilityThreshold = 0.001f
            ),
            zoomEnter = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 300f,
                visibilityThreshold = 0.001f
            ),
            zoomExit = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 300f,
                visibilityThreshold = 0.001f
            ),
            zoomPan = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 300f,
                visibilityThreshold = Offset(0.001f, 0.001f)
            ),
            stretchEnter = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 300f,
                visibilityThreshold = 0.001f
            ),
            stretchExit = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 300f,
                visibilityThreshold = 0.001f
            ),
            dialogEnter = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 600f,
                visibilityThreshold = 0.001f
            ),
            dialogExit = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 1000f,
                visibilityThreshold = 0.001f
            ),
            backEnter = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 300f,
                visibilityThreshold = 0.001f
            ),
            backExit = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 300f,
                visibilityThreshold = 0.001f
            )
        )
    }
}