package com.xz.wallflip.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.runtimeShaderEffect
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 顶栏渐进模糊 backdrop 源（Cresto 验证配方）。
 *
 * 关键：在被捕获内容**背后垫一层超大的不透明背景色矩形**（3 倍尺寸 + 向外偏移）。这是
 * "不透明合成底"——模糊核在边缘、甚至采到内容边界外时，背后始终有不透明底色，不会采到
 * 透明像素，从根上消除边缘 alpha 发虚（晕染/光晕）。等价于 Haze 的 backgroundColor。
 *
 * ⚠️ 不可与 MIUIX layerBackdrop 捕获同一内容树（会 RenderThread SIGSEGV）。
 */
@Composable
fun rememberKyantTopBarBackdrop(
    surfaceColor: Color = MiuixTheme.colorScheme.background,
): LayerBackdrop {
    return rememberLayerBackdrop {
        drawRect(
            color = surfaceColor,
            size = Size(size.width * 3f, size.height * 3f),
            topLeft = Offset(-size.width, -size.height),
        )
        drawContent()
    }
}

/**
 * 顶栏渐进模糊（kyant0，Cresto 配方）。
 *
 * 用极小半径 [blurRadius]（3dp）+ alpha 遮罩 shader，配合 [rememberKyantTopBarBackdrop]
 * 提供的不透明底，实现接近 iOS 质感的渐进磨砂。blurAlpha 与 tintAlpha 用不同 smoothstep
 * 系数（0.7 / 0.6），让提色比模糊稍早收住。
 *
 * @param backdrop 须由 [rememberKyantTopBarBackdrop] 创建（含不透明底），且源为滚动内容层。
 */
@Composable
fun KyantProgressiveBlurTopBar(
    backdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 4.dp,
    tint: Color = MiuixTheme.colorScheme.background,
    tintIntensity: Float = 0.8f,
    extendBelow: Dp = 48.dp,
    reserveBelow: Dp = 20.dp,
    exportedBackdrop: LayerBackdrop? = null,
    intensity: () -> Float = { 1f },
    content: @Composable () -> Unit,
) {
    val shader = remember { KYANT_PROGRESSIVE_SHADER }
    Box(
        // intensity 只淡化"可见顶栏"，不影响导出层：
        //   - graphicsLayer{alpha} 在最外层，只在屏幕合成时淡化已绘制的磨砂条；
        //   - exportedBackdrop 由 kyant 内部 recordLayer 录制，捕获的是 shader 满强度结果，
        //     不受外层 alpha 影响。
        // 这样采样导出层的浮动按钮始终拿到完整磨砂玻璃，不会跟着 intensity 变两种形态，
        // 转场时也不会把"近透明的空层"盖到上一页按钮上。
        modifier = modifier
            .graphicsLayer { alpha = intensity().coerceIn(0f, 1f) }
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val trim = (extendBelow.roundToPx() - reserveBelow.roundToPx()).coerceAtLeast(0)
                val reportedHeight = (placeable.height - trim).coerceAtLeast(0)
                layout(placeable.width, reportedHeight) {
                    placeable.place(0, 0)
                }
            }
            .drawPlainBackdrop(
                backdrop = backdrop,
                shape = { RectangleShape },
                effects = {
                    blur(blurRadius.toPx())
                    runtimeShaderEffect("AlphaMask", shader, "content") {
                        setFloatUniform("size", size.width, size.height)
                        setColorUniform("tint", tint)
                        setFloatUniform("tintIntensity", tintIntensity)
                    }
                },
                exportedBackdrop = exportedBackdrop,
            ),
    ) {
        Column {
            Spacer(Modifier.fillMaxWidth().height(10.dp))
            content()
            Spacer(Modifier.fillMaxWidth().height(extendBelow))
        }
    }
}

private const val KYANT_PROGRESSIVE_SHADER = """
uniform shader content;
uniform float2 size;
layout(color) uniform half4 tint;
uniform float tintIntensity;
half4 main(float2 coord) {
    float blurAlpha = smoothstep(size.y, size.y * 0.5, coord.y);
    float tintAlpha = smoothstep(size.y, size.y * 0.5, coord.y);
    return mix(content.eval(coord) * blurAlpha, tint * tintAlpha, tintIntensity);
}"""
