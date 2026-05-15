package com.xz.wallflip.navigation

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

/**
 * FAB 展开动画规格配置
 * 参考 NavigationDemo 的 NavAnimationSpecs.kt
 */
object FabRevealAnimationSpecs {
    /**
     * 展开动画：从 FAB 缩放到全屏
     * 进度：1f → 0f
     */
    val enter: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 300f,
        visibilityThreshold = 0.001f
    )

    /**
     * 收起动画：从全屏缩放回 FAB
     * 进度：0f → 1f
     */
    val exit: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 300f,
        visibilityThreshold = 0.001f
    )
}
