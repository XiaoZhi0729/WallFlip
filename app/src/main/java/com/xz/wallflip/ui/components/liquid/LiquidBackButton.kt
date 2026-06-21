package com.xz.wallflip.ui.components.liquid

import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.shadow.Shadow
import com.xz.wallflip.R
import com.xz.wallflip.ui.demo.scaleTo
import kotlinx.coroutines.isActive
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 液态玻璃返回键。40×40 圆形（Capsule 在正方形下为圆），轻投影 + 玻璃折射高光。
 *
 * 方案 1：保留 backdrop 采样的玻璃质感，但固定叠一层主题背景色 surface veil。
 * 这样按钮不会被壁纸卡片等局部高亮背景带跑，也不会像 AdaptiveLuminance 那样在白底发黑、
 * 深色模式发白；图标颜色仍跟随主题。
 *
 * ⚠️ 不要放进 MIUIX TopAppBar 的 navigationIcon 槽：TopAppBar 末尾 `.clipToBounds()`，
 * 且 KyantProgressiveBlurTopBar 的 drawPlainBackdrop 也会裁切，落地阴影会被切成方块。
 * 用 [FloatingLiquidBackButton] 作为 Scaffold 之上的兄弟覆盖层渲染。
 */
@Composable
fun LiquidBackButton(
    onClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    iconRes: Int = R.drawable.ic_ios_back,
    contentDescription: String = "返回",
    iconSize: androidx.compose.ui.unit.DpSize = androidx.compose.ui.unit.DpSize(width = 12.dp, height = 20.5.dp),
    iconOffsetX: androidx.compose.ui.unit.Dp = 1.5.dp,
    tint: Color? = null,
    surfaceColor: Color = Color.Unspecified,
    contentAlpha: Float = 1f,
    contentBlurRadius: Float = 0f,
) {
    val layoutDirection = LocalLayoutDirection.current
    val isDark = isSystemInDarkTheme()
    val iconOffsetXPx = with(LocalDensity.current) { iconOffsetX.toPx() }
    val sampleLayer = rememberGraphicsLayer()
    // 浅色模式默认亮（→黑色图标），避免首帧白图标再补间到黑的闪烁
    val luminance = remember(isDark) { Animatable(if (isDark) 0.0f else 1.0f) }
    val iconColor by animateColorAsState(
        targetValue = if (isDark) {
            MiuixTheme.colorScheme.onBackground
        } else if (luminance.value > 0.5f) {
            Color.Black
        } else {
            Color.White
        },
        animationSpec = tween(250),
        label = "liquid-back-icon-color",
    )

    LaunchedEffect(sampleLayer) {
        val buffer = IntArray(25)
        while (isActive) {
            try {
                val thumbnail = sampleLayer.toImageBitmap().scaleTo(5, 5)
                thumbnail.readPixels(buffer)
                val avg = buffer.sumOf { argb ->
                    val r = (argb shr 16 and 0xFF) / 255f
                    val g = (argb shr 8 and 0xFF) / 255f
                    val b = (argb and 0xFF) / 255f
                    0.2126 * r + 0.7152 * g + 0.0722 * b
                } / buffer.size
                luminance.animateTo(avg.toFloat(), tween(250))
            } catch (_: Throwable) {
                // layer 尚未录制完成时忽略
            }
            kotlinx.coroutines.delay(150)
        }
    }

    LiquidButton(
        onClick = onClick,
        backdrop = backdrop,
        modifier = modifier.size(50.dp),
        minWidth = 50.dp,
        minHeight = 50.dp,
        contentPadding = PaddingValues(0.dp),
        surfaceColor = surfaceColor,
        layerAlpha = contentAlpha,
        bodyBlurRadius = contentBlurRadius,
        shadow = {
            Shadow(
                radius = 20.dp,
                offset = androidx.compose.ui.unit.DpOffset(0.dp, 2.dp),
                color = Color.Black.copy(alpha = 0.14f),
            )
        },
        onDrawBackdrop = { drawBackdrop ->
            drawBackdrop()
            sampleLayer.record { drawBackdrop() }
        },
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            colorFilter = ColorFilter.tint(tint ?: iconColor),
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    translationX = if (layoutDirection == LayoutDirection.Rtl) iconOffsetXPx else -iconOffsetXPx
                    if (layoutDirection == LayoutDirection.Rtl) scaleX = -1f
                    renderEffect = if (contentBlurRadius > 0.1f) {
                        BlurEffect(contentBlurRadius, contentBlurRadius, TileMode.Decal)
                    } else null
                },
        )
    }
}

/**
 * 浮于顶栏之上的液态玻璃返回键覆盖层。须作为包裹 Scaffold 的 [Box] 的最后一个子节点，
 * 这样它在 Scaffold（含 topBar）之后绘制，真正浮在顶栏上方且阴影不被裁切。
 *
 * 对齐 MIUIX TopAppBar 的导航图标位置：start=16dp（NavigationIconPadding），
 * 顶部 = 状态栏 inset + 6dp（图标在 52dp 折叠高度内垂直居中，40dp 按键上沿距内容顶 6dp）。
 *
 * @param backdrop 玻璃穿透源，须与页面内容的 kyant layerBackdrop 源一致（兄弟节点，勿嵌套）。
 */
@Composable
fun BoxScope.FloatingLiquidBackButton(
    onClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    surfaceColor: Color = Color.Unspecified,
    iconRes: Int = R.drawable.ic_ios_back,
    iconSize: androidx.compose.ui.unit.DpSize = androidx.compose.ui.unit.DpSize(width = 12.dp, height = 20.5.dp),
    iconOffsetX: androidx.compose.ui.unit.Dp = 1.5.dp,
    contentAlpha: Float = 1f,
    contentBlurRadius: Float = 0f,
) {
    LiquidBackButton(
        onClick = onClick,
        backdrop = backdrop,
        surfaceColor = surfaceColor,
        iconRes = iconRes,
        iconSize = iconSize,
        iconOffsetX = iconOffsetX,
        contentAlpha = contentAlpha,
        contentBlurRadius = contentBlurRadius,
        modifier = modifier
            .align(Alignment.TopStart)
            .statusBarsPadding()
            .padding(start = 16.dp, top = 11.dp),
    )
}

@Composable
fun BoxScope.FloatingLiquidConfirmButton(
    onClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    surfaceColor: Color = Color(0xFF007AFF).copy(alpha = 0.65f),
) {
    LiquidBackButton(
        onClick = onClick,
        backdrop = backdrop,
        iconRes = R.drawable.cresto_ic_checkmark,
        contentDescription = "保存",
        iconSize = androidx.compose.ui.unit.DpSize(width = 30.dp, height = 30.dp),
        iconOffsetX = 0.dp,
        tint = Color.White,
        surfaceColor = surfaceColor,
        modifier = modifier
            .align(Alignment.TopEnd)
            .statusBarsPadding()
            .padding(end = 16.dp, top = 14.dp),
    )
}
