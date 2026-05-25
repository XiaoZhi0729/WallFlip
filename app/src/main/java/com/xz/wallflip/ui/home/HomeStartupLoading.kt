package com.xz.wallflip.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.BlendMode as ComposeBlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xz.wallflip.domain.wallpaper.CacheBackfillProgress
import com.xz.wallflip.ui.about.effect.BgEffectBackground
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.isRenderEffectSupported
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Photos
import top.yukonga.miuix.kmp.shapes.SmoothRoundedCornerShape
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun HomeStartupLoading(
    progress: CacheBackfillProgress,
    modifier: Modifier = Modifier
) {
    val backdrop = rememberLayerBackdrop()
    val blurEnabled = remember { isRenderEffectSupported() }
    val isDark = isSystemInDarkTheme()
    val titleColors = remember(isDark) {
        BlurColors(
            blendColors = if (isDark) {
                listOf(
                    BlendColorEntry(Color(0xe6a1a1a1), BlurBlendMode.ColorDodge),
                    BlendColorEntry(Color(0x4de6e6e6), BlurBlendMode.LinearLight),
                    BlendColorEntry(Color(0xff1af500), BlurBlendMode.Lab)
                )
            } else {
                listOf(
                    BlendColorEntry(Color(0xcc4a4a4a), BlurBlendMode.ColorBurn),
                    BlendColorEntry(Color(0xff4f4f4f), BlurBlendMode.LinearLight),
                    BlendColorEntry(Color(0xff1af200), BlurBlendMode.Lab)
                )
            }
        )
    }
    val iconColors = remember(isDark) {
        BlurColors(
            blendColors = listOf(
                BlendColorEntry(
                    if (isDark) Color(0x33ffffff) else Color(0xCC1a1a1a),
                    BlurBlendMode.SrcOver
                )
            ),
            saturation = if (isDark) 1.3f else 1.4f
        )
    }
    val transition = rememberInfiniteTransition(label = "cacheLoading")
    val iconScale by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cacheLoadingIconScale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background)
    ) {
        BgEffectBackground(
            dynamicBackground = true,
            modifier = Modifier.fillMaxSize(),
            bgModifier = Modifier.layerBackdrop(backdrop),
            isFullSize = true,
            effectBackground = true,
            isOs3Effect = true
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .textureBlur(
                            backdrop = backdrop,
                            shape = SmoothRoundedCornerShape(28.dp),
                            blurRadius = 150f,
                            colors = titleColors,
                            contentBlendMode = ComposeBlendMode.DstIn,
                            downscaleFactor = 16,
                            enabled = blurEnabled
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "正在优化壁纸缓存",
                        color = MiuixTheme.colorScheme.onBackground,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(28.dp))

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .textureBlur(
                            backdrop = backdrop,
                            shape = SmoothRoundedCornerShape(36.dp),
                            blurRadius = 24f,
                            colors = iconColors,
                            downscaleFactor = 8,
                            enabled = blurEnabled
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = MiuixIcons.Photos,
                        contentDescription = null,
                        modifier = Modifier
                            .size(34.dp)
                            .scale(iconScale),
                        tint = Color.White
                    )
                }

                Spacer(Modifier.height(24.dp))

                Text(
                    text = "首次升级后需要为模糊壁纸生成预览缓存",
                    color = MiuixTheme.colorScheme.onBackground,
                    style = MiuixTheme.textStyles.body1,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                AnimatedContent(targetState = progressText(progress), label = "cacheProgressText") { text ->
                    Text(
                        text = text,
                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        style = MiuixTheme.textStyles.body2,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private fun progressText(progress: CacheBackfillProgress): String {
    return if (progress.total > 0) {
        "正在处理 ${progress.completed} / ${progress.total}"
    } else {
        "这通常只需要几秒钟"
    }
}
