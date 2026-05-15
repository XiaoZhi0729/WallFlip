package com.xz.wallflip.ui.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.xz.wallflip.ui.components.BlurredTopBar
import com.xz.wallflip.ui.components.rememberTopBarBlurBackdrop
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AppIntroPage(
    onNavigateBack: () -> Unit,
) {
    val backdrop = rememberTopBarBlurBackdrop()

    Scaffold(
        topBar = {
            BlurredTopBar(backdrop = backdrop) {
                TopAppBar(
                    title = "应用简介",
                    color = Color.Transparent,
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(MiuixIcons.Back, contentDescription = "返回")
                        }
                    },
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .layerBackdrop(backdrop)
                .padding(padding),
        ) {
            item {
                Box(modifier = Modifier.height(12.dp))
            }

            item(key = "intro_overview") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                ) {
                    Text(
                        text = "WallFlip",
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
                        style = MiuixTheme.textStyles.title4,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "根据时间、系统深浅色和锁屏状态自动切换壁纸，让日间和夜间切换更自然。",
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            item {
                Box(modifier = Modifier.height(12.dp))
            }

            item(key = "intro_features_title") {
                SmallTitle(text = "当前支持")
            }

            item(key = "intro_features") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                ) {
                    BasicComponent(
                        title = "日出日落自动",
                        summary = "根据当前位置计算日出和日落时间，切换日间和夜间壁纸。",
                    )
                    BasicComponent(
                        title = "跟随系统主题",
                        summary = "系统切换浅色或深色模式时，自动应用对应壁纸。",
                    )
                    BasicComponent(
                        title = "固定时间切换",
                        summary = "在指定时间点自动更换壁纸，适合稳定作息场景。",
                    )
                    BasicComponent(
                        title = "锁屏后延时切换",
                        summary = "屏幕熄灭后延迟执行切换，减少使用过程中的突兀感。",
                    )
                }
            }

            item {
                Box(modifier = Modifier.height(12.dp))
            }

            item(key = "intro_requirements_title") {
                SmallTitle(text = "使用前提")
            }

            item(key = "intro_requirements") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                ) {
                    BasicComponent(
                        title = "位置权限",
                        summary = "用于日出日落规则计算当地时间。",
                    )
                    BasicComponent(
                        title = "精确闹钟权限",
                        summary = "用于保证定时规则尽量准点触发。",
                    )
                    BasicComponent(
                        title = "通知权限",
                        summary = "用于显示壁纸切换结果和执行状态。",
                    )
                }
            }

            item {
                Box(modifier = Modifier.height(12.dp))
            }
        }
    }
}
