package com.xz.wallflip.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.blendColors
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.effect
import top.yukonga.miuix.kmp.shader.isRenderEffectSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixCapsuleShape

/**
 * 背景模糊（毛玻璃）按钮。
 *
 * 结构对齐首页 [BlurredTopBar]：单个 [Row] 容器，模糊是**唯一**的形状裁切层，
 * 不再包 MIUIX Button——避免 Button 内部 `squircleSurface` 的裁切与本组件模糊裁切
 * 两层不同形状叠加导致曲线边缘锯齿。点击波纹 / Role.Button 语义 / 最小尺寸在此手动补齐。
 *
 * **不走 textureBlur 的自动降采样**：`textureBlur` 内部 `blur()` 会按半径自动降采样
 * （半径 25 → 8×），升回原尺寸后在小尺寸按钮 + 高频壁纸背景上呈块状锯齿。这里改用
 * `drawBackdrop` + 全分辨率 Compose [BlurEffect]（downscaleFactor 保持 1）+ [blendColors]，
 * 边缘干净。配色仍与 [BlurredTopBar] 一致：叠 0.8 透明度的主题背景色。
 * 设备不支持 RenderEffect 时自动跳过模糊。
 *
 * 用法（[backdrop] 必须来自页面级 [top.yukonga.miuix.kmp.blur.rememberLayerBackdrop]，
 * 且其源节点不能是本按钮的祖先，否则渲染树自引用导致栈溢出）：
 * ```
 * BlurButton(onClick = { ... }, backdrop = wallpaperBackdrop) {
 *     Text("模糊按钮")
 * }
 * ```
 *
 * @param onClick 点击回调。
 * @param backdrop 提供被模糊背景内容的 [LayerBackdrop]。
 * @param modifier 应用到按钮的修饰符。
 * @param enabled 是否可点击。
 * @param shape 按钮形状（同时用于模糊裁切与点击波纹），默认胶囊形。
 * @param blurRadius 模糊半径（dp），默认 25（与 [BlurredTopBar] 一致）。
 * @param colors 模糊后的颜色调整，默认叠 0.8 透明度的主题背景色（与 [BlurredTopBar] 一致）。
 * @param minWidth 最小宽度。
 * @param minHeight 最小高度。
 * @param insideMargin 按钮内边距。
 * @param content 按钮内容。
 */
@Composable
fun BlurButton(
    onClick: () -> Unit,
    backdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = miuixCapsuleShape(),
    blurRadius: Float = 40f,
    colors: BlurColors = defaultTopBarBlurColors(),
    minWidth: Dp = 58.dp,
    minHeight: Dp = 40.dp,
    insideMargin: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val blurEnabled = remember { isRenderEffectSupported() }
    val interactionSource = remember { MutableInteractionSource() }
    val density = LocalDensity.current
    Row(
        modifier = modifier
            .semantics { role = Role.Button }
            .defaultMinSize(minWidth = minWidth, minHeight = minHeight)
            .then(
                if (blurEnabled) {
                    Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { shape },
                        effects = {
                            // 全分辨率 BlurEffect：不触碰 downscaleFactor（保持 1），避免块状锯齿
                            val blurPx = with(density) { blurRadius.dp.toPx() }
                            if (blurPx > 0f) {
                                effect(BlurEffect(blurPx, blurPx, TileMode.Clamp))
                            }
                            blendColors(colors)
                        },
                    )
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(insideMargin),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** 与首页 [BlurredTopBar] 一致的毛玻璃配色：叠一层 0.8 透明度的主题背景色。 */
@Composable
private fun defaultTopBarBlurColors(): BlurColors {
    val surfaceColor = MiuixTheme.colorScheme.background
    return remember(surfaceColor) {
        BlurColors(
            blendColors = listOf(
                BlendColorEntry(
                    color = surfaceColor.copy(alpha = 0.8f),
                    mode = BlurBlendMode.SrcOver,
                ),
            ),
        )
    }
}

/** 在模糊背景上叠一层指定颜色（SrcOver），用于按钮的主题着色（灰 / 蓝）。 */
@Composable
fun blurTintColors(color: Color): BlurColors = remember(color) {
    BlurColors(
        blendColors = listOf(
            BlendColorEntry(color = color, mode = BlurBlendMode.SrcOver),
        ),
    )
}
