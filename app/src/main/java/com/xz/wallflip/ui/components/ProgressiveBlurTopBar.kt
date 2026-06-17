package com.xz.wallflip.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.HazeProgressive
import dev.chrisbanes.haze.blur.blurEffect
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 顶栏渐进模糊（基于 Haze 原生 [HazeProgressive]）。
 *
 * 不同于"固定半径模糊 + alpha 遮罩"的常见做法（在过渡区把半透明的已模糊层叠在清晰真实
 * 内容上，产生双重残影），Haze 的 [HazeProgressive.verticalGradient] 是**库原生的变强度
 * 渐进模糊**：模糊半径本身沿垂直方向从顶部最强渐变到底部为 0，同一张图不同模糊程度，
 * 不存在两层叠加，因此无残影。Android 13+ 走 RenderEffect 硬件加速。
 *
 * 生产者-消费者模型（调用方负责接线）：
 * - 滚动内容层必须挂 `Modifier.hazeSource(hazeState)`，作为被模糊的源。
 * - 本组件在顶栏上挂 `hazeEffect(hazeState)`，消费该源。
 * - 二者通过同一个 [hazeState] 连接；hazeSource 与本顶栏是兄弟关系（MIUIX Scaffold 的
 *   topBar slot 与 body 天然满足）。
 *
 * 顶栏收缩动画完全由内部 [top.yukonga.miuix.kmp.basic.TopAppBar] 的 scrollBehavior 驱动，
 * 与本模糊容器解耦。
 *
 * @param hazeState 连接 hazeSource（内容）与本 hazeEffect（顶栏）的状态。
 * @param maxBlurRadius 顶部最大模糊半径。
 * @param tint 提色（默认背景色），少量提色保证标题可读。
 * @param tintAlpha 提色透明度，越大磨砂越实。
 * @param extendBelow 模糊区在 TopAppBar 下方额外延伸的高度。
 * @param intensity 模糊强度 0..1（draw 时求值，可随滚动平滑变化）。为 0 时完全不模糊，
 *   让背后内容（如关于页的混色特效）原样透出。
 * @param content 透明背景的 TopAppBar。
 */
@Composable
fun ProgressiveBlurTopBar(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    maxBlurRadius: Dp = 20.dp,
    tint: Color = MiuixTheme.colorScheme.background,
    tintAlpha: Float = 0.7f,
    extendBelow: Dp = 20.dp,
    // 是否给模糊铺不透明底色。内容层不透明的页面设 true（消晕染）；内容层透明、
    // 背景另在淡出层的页面（如关于页）设 false，否则渐变底部会露出不透明实色带。
    opaqueBackground: Boolean = true,
    intensity: () -> Float = { 1f },
    content: @Composable () -> Unit,
) {
    val bg = MiuixTheme.colorScheme.background
    Box(
        modifier = modifier.hazeEffect(state = hazeState) {
            val k = intensity().coerceIn(0f, 1f)
            blurEffect {
                blurEnabled = k > 0f
                blurRadius = maxBlurRadius
                alpha = k
                // backgroundColor：在模糊内容背后铺不透明底，正确合成、消晕染（glseep 验证）。
                // 但它不被 progressive 渐变遮罩，内容透明处会露实色，故做成可选。
                if (opaqueBackground) backgroundColor = bg
                colorEffects = listOf(
                    HazeColorEffect.tint(tint.copy(alpha = tintAlpha)),
                )
                noiseFactor = 0f
                // 顶部满模糊 → 底边清晰，库原生变强度渐进（非 alpha 遮罩，无残影）
                // EaseInOutSine：对齐 glseep 的过渡曲线
                progressive = HazeProgressive.verticalGradient(
                    easing = androidx.compose.animation.core.EaseInOutSine,
                    startIntensity = 1f,
                    endIntensity = 0f,
                )
            }
        },
    ) {
        Column {
            content()
            Spacer(Modifier.fillMaxWidth().height(extendBelow))
        }
    }
}
