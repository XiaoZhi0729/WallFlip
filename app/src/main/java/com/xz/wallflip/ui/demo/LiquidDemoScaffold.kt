package com.xz.wallflip.ui.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/**
 * 项目版 BackdropDemoScaffold：提供一张彩色背景作为玻璃折射的 backdrop 源，
 * content 作为背景层的兄弟浮在上面（绝不能放进 layerBackdrop 子树，否则循环引用 SIGSEGV）。
 *
 * @param modifier 叠加在背景层上的修饰（如 Dialog 的遮罩 drawWithContent）
 */
@Composable
fun LiquidDemoScaffold(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(backdrop: LayerBackdrop) -> Unit
) {
    Box(
        Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val backdrop = rememberLayerBackdrop()

        // 背景源：高饱和多色渐变，折射/模糊/色差才看得清楚
        Box(
            Modifier
                .layerBackdrop(backdrop)
                .then(modifier)
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFFFF3B30), Color(0xFFFF9500), Color(0xFFFFCC00),
                            Color(0xFF34C759), Color(0xFF00C7BE), Color(0xFF0A84FF),
                            Color(0xFF5E5CE6), Color(0xFFBF5AF2), Color(0xFFFF2D55)
                        )
                    )
                )
        )

        content(backdrop)
    }
}
