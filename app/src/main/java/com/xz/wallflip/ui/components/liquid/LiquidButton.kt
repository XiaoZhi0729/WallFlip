package com.xz.wallflip.ui.components.liquid

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.DpOffset

@Composable
fun LiquidButton(
    onClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    isInteractive: Boolean = true,
    tint: Color = Color.Unspecified,
    surfaceColor: Color = Color.Unspecified,
    minWidth: Dp = 0f.dp,
    minHeight: Dp = 48f.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16f.dp),
    shadow: (() -> Shadow?)? = { Shadow.Default },
    highlight: (() -> Highlight?)? = null,
    effects: (BackdropEffectScope.() -> Unit)? = null,
    onDrawBackdrop: (DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit)? = null,
    layerAlpha: Float = 1f,
    bodyBlurRadius: Float = 0f,
    content: @Composable RowScope.() -> Unit
) {
    val animationScope = rememberCoroutineScope()

    val interactiveHighlight = remember(animationScope) {
        InteractiveHighlight(
            animationScope = animationScope
        )
    }

    // 当 isInteractive 变为 false 时，主动释放形变动画，避免瞬间跳回
    LaunchedEffect(isInteractive) {
        if (!isInteractive) {
            interactiveHighlight.release()
        }
    }

    val defaultEffects: BackdropEffectScope.() -> Unit = {
        vibrancy()
        blur(2f.dp.toPx())
        lens(12f.dp.toPx(), 24f.dp.toPx())
    }
    // 出现/消失动画时叠加在玻璃内容层上的高斯模糊（作用于 content 内层，不碰外/内阴影图层，避免裁切）。
    val bodyEffects: BackdropEffectScope.() -> Unit = {
        (effects ?: defaultEffects).invoke(this)
        if (bodyBlurRadius > 0.1f) {
            blur(bodyBlurRadius, TileMode.Decal)
        }
    }
    val defaultOnDrawBackdrop: DrawScope.(DrawScope.() -> Unit) -> Unit = { it() }
    val isLight = !isSystemInDarkTheme()

    // 白色高光（边缘提亮）。深色模式下做得更柔、更弱：弱提亮、边缘不明显。
    val defaultHighlight = {
        if (isLight) {
            Highlight(
                width = 1f.dp, // 线越宽越细、越密。
                blurRadius = 0.1f.dp, // 模糊半径越小越密、越模糊。
                alpha = 0.8f, // 透明度越小越透明。
                style = HighlightStyle.Default( // 默认样式：
                    color = Color.White.copy(alpha = 0.4f), // 颜色 alpha 压低，边缘提亮不明显。
                    angle = 90f, // 角度越小越直。
                ),
            )
        } else {
            Highlight(
                // 深色：线略宽 + 大模糊半径 → 高光柔和、过渡平滑。
                width = 1f.dp, // 线越宽越密、越密、越密、越密。
                blurRadius = 0.5f.dp, // 模糊半径越小越密、越模糊。
                alpha = 1f, // 透明度越小越透明。
                style = HighlightStyle.Default( // 默认样式：
                    // 弱提亮：白色 alpha 压低，边缘提亮不明显。 // 颜色 alpha 压低，边缘提亮不明显。
                    color = Color.White.copy(alpha = 0.3f), // 颜色 alpha 压低，边缘提亮不明显。
                    angle = 90f, // 角度越小越直。
                ),
            )
        }
    }
    // ========== 黑色环绕高光（浅色 + 深色都启用）==========
    // 想改黑边效果就改这一段。各数值作用见行尾注释。
    val blackSideHighlight = {
        if (isLight) {
            Highlight(
                // 【描边粗细】线越大越粗（单位 dp）。
                width = 0.5f.dp,
                // 【边缘虚化】越大越糊、越柔；越小越锐利。一般取 width 的一半左右。
                blurRadius = 0.2f.dp,
                // 【整层总透明度】0..1，所有黑色的总开关，和下面 color 的 alpha 相乘。
                // 想整体变深/变浅、又懒得动 color，就调这个。保持 1，深浅交给 color。
                alpha = 1f,
                style = WrapHighlightStyle(
                    // 【黑色深浅】左右最深处的黑色 alpha（0..1）。
                    color = Color.Black.copy(alpha = 0.5f),
                    // 黑色必须用 SrcOver；用 Plus（kyant 默认）黑色会完全不可见，别改。
                    blendMode = BlendMode.SrcOver,
                    // 【最深方向】单位度。0 = 左右两侧最深；90 = 上下最深。
                    angle = 0f,
                    // 【过渡曲线 pow(t,falloff)】<1 起点软、渐变拉长；=1 线性；>1 收成尖点。
                    falloff = 0.9f,
                    // 【上下保留比例】0..1。注意最终上下黑色 = baseline × color.alpha，
                    // 太低会导致上下肉眼看不见。当前 0.6 → 上下 ≈ 0.6×0.5 = 0.3，清晰可见。
                    // 想整圈更均匀就调高；想左右更突出就调低（但别低于 ~0.4，否则上下消失）。
                    baseline = 0.4f,
                ),
            )
        } else {
            // 深色模式黑边：同样的环绕配方，整体压淡一点（深色底下黑边对比更强）。
            Highlight(
                width = 0.4f.dp,
                blurRadius = 0.1f.dp,
                alpha = 1f,
                style = WrapHighlightStyle(
                    color = Color.Black.copy(alpha = 0.4f),
                    blendMode = BlendMode.SrcOver,
                    angle = 0f,
                    falloff = 0.9f,
                    baseline = 0.4f,
                ),
            )
        }
    }

    Row(
        modifier
            .then(
                if (isLight) {
                    Modifier.fixedInnerShadow(
                        shape = { Capsule() },
                        shadow = {
                            InnerShadow(
                                radius = 10.dp,
                                offset = DpOffset(0f.dp, 4f.dp),
                                color = Color.Black.copy(alpha = 0.2f),
                                alpha = layerAlpha,
                            )
                        },
                        pressProgress = { interactiveHighlight.pressProgress },
                        offset = { interactiveHighlight.offset },
                    )
                } else {
                    Modifier
                }
            )
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = bodyEffects,
                highlight = blackSideHighlight,
                shadow = shadow,
                innerShadow = null,
                onDrawBackdrop = onDrawBackdrop ?: defaultOnDrawBackdrop,
                layerBlock = {
                    val deform = liquidButtonDeform(
                        size = size,
                        pressProgress = interactiveHighlight.pressProgress,
                        offset = interactiveHighlight.offset,
                    )
                    translationX = deform.translationX
                    translationY = deform.translationY
                    scaleX = deform.scaleX
                    scaleY = deform.scaleY
                    alpha = layerAlpha
                    // ModulateAlpha：alpha 逐绘制指令应用，不分配 offscreen 缓冲、不裁到图层边界。
                    // 否则 Auto 策略在 alpha<1 时会把外阴影（超出按钮 40dp）裁成正方形。
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                },
                onDrawSurface = {
                    if (tint.isSpecified) {
                        drawRect(tint, blendMode = BlendMode.Hue)
                        drawRect(tint.copy(alpha = 0.75f))
                    }
                    if (surfaceColor.isSpecified) {
                        drawRect(surfaceColor)
                    }
                    // 深色模式：玻璃本体微微提亮（很淡的一层白），让按钮从深色背景里浮出来。
                    if (!isLight) {
                        drawRect(Color.White.copy(alpha = 0.06f))
                    }
                }
            )
            // 白色高光单独叠一层：用 emptyBackdrop() 不重新采样玻璃，
            // 因此不会盖住下层的黑色环绕高光，只在其上补一圈默认白高光。
            .drawBackdrop(
                backdrop = emptyBackdrop(),
                shape = { Capsule() },
                effects = {},
                highlight = highlight ?: defaultHighlight,
                shadow = null,
                onDrawBackdrop = {},
            )
            .then(interactiveHighlight.modifier)
            .then(
                if (isInteractive) {
                    interactiveHighlight.gestureModifier
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = null,
                indication = if (isInteractive) null else LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .defaultMinSize(minWidth = minWidth, minHeight = minHeight)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8f.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}
