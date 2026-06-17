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
    extendBelow: Dp = 20.dp,
    content: @Composable () -> Unit,
) {
    val shader = remember { KYANT_PROGRESSIVE_SHADER }
    Box(
        modifier = modifier.drawPlainBackdrop(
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
        ),
    ) {
        Column {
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
