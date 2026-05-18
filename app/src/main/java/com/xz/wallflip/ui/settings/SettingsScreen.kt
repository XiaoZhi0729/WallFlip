package com.xz.wallflip.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.input.nestedscroll.nestedScroll
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.xz.wallflip.BuildConfig
import com.xz.wallflip.data.preferences.AppPreferences
import com.xz.wallflip.data.preferences.WallpaperMode
import com.xz.wallflip.domain.livewallpaper.LiveWallpaperHelper
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.navigation.transition.NavTransitionType
import com.xz.wallflip.ui.components.BlurredTopBar
import com.xz.wallflip.ui.components.rememberTopBarBlurBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast

@Composable
fun SettingsScreen(
    nav: NavPath<com.xz.wallflip.navigation.Screen>
) {

    val context = LocalContext.current

    val backdrop = rememberTopBarBlurBackdrop()
    val scrollBehavior = top.yukonga.miuix.kmp.basic.MiuixScrollBehavior()


    Scaffold(
        topBar = {
            BlurredTopBar(backdrop = backdrop) {
                TopAppBar(
                title = "设置",
                largeTitle = "设置",
                scrollBehavior = scrollBehavior,
                color = androidx.compose.ui.graphics.Color.Transparent,
                navigationIcon = {
                    IconButton(onClick = { nav.pop() }) {
                        Icon(MiuixIcons.Back, contentDescription = "返回")
                    }
                }
                )
            }
        }
    ) { paddingValues ->
        val prefs = remember { AppPreferences(context) }
        val layoutDirection = LocalLayoutDirection.current
        val contentPadding = PaddingValues(
            start = paddingValues.calculateStartPadding(layoutDirection),
            end = paddingValues.calculateEndPadding(layoutDirection),
            bottom = paddingValues.calculateBottomPadding(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .layerBackdrop(backdrop)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        PaddingValues(
                            start = contentPadding.calculateStartPadding(layoutDirection),
                            end = contentPadding.calculateEndPadding(layoutDirection),
                            bottom = contentPadding.calculateBottomPadding(),
                        )
                    )
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        top = paddingValues.calculateTopPadding()
                    )
                ) {

            item(key = "live_wallpaper_header") {
                SmallTitle(text = "Live Wallpaper 模式")
            }

            item(key = "live_wallpaper_card") {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                ) {
                    var isLiveWallpaperMode by remember { mutableStateOf(prefs.wallpaperMode == WallpaperMode.LIVE_WALLPAPER) }
                    var isActive by remember { mutableStateOf(LiveWallpaperHelper.isWallFlipLiveWallpaperActive(context)) }

                    android.util.Log.d("SettingsScreen", "Rendering card: isLiveWallpaperMode=$isLiveWallpaperMode, isActive=$isActive")

                    SwitchPreference(
                        title = "使用 Live Wallpaper 模式",
                        summary = if (isLiveWallpaperMode) "已启用，避免系统重启" else "关闭后使用直接设置模式（可能导致系统重启）",
                        checked = isLiveWallpaperMode,
                        onCheckedChange = { enabled ->
                            isLiveWallpaperMode = enabled
                            prefs.wallpaperMode = if (enabled) WallpaperMode.LIVE_WALLPAPER else WallpaperMode.DIRECT_SET
                        }
                    )

                    if (isLiveWallpaperMode) {
                        ArrowPreference(
                            title = "设置 Live Wallpaper",
                            summary = if (isActive) "已在系统中启用" else "点击前往系统设置",
                            onClick = {
                                android.util.Log.d("SettingsScreen", "ArrowPreference clicked: opening Live Wallpaper chooser")
                                LiveWallpaperHelper.openLiveWallpaperChooser(context)
                                // 更新激活状态
                                isActive = LiveWallpaperHelper.isWallFlipLiveWallpaperActive(context)
                            }
                        )

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "使用 Live Wallpaper 模式可以避免切换壁纸时系统软重启。首次使用需要在系统设置中将壁纸设为 WallFlip Live Wallpaper。",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            if (isLiveWallpaperMode) {
                                Text(
                                    text = "注意：Live Wallpaper 模式下锁屏壁纸切换功能已禁用。",
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            item(key = "permission_header") {
                SmallTitle(text = "权限管理")
            }

            item(key = "residency_header") {
                SmallTitle(text = "驻留设置")
            }

            item(key = "residency_card") {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                ) {
                    ArrowPreference(
                        title = "忽略电池优化",
                        summary = if (com.xz.wallflip.util.BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context)) "已允许" else "点击前往设置，确保后台不被杀",
                        onClick = {
                            com.xz.wallflip.util.BatteryOptimizationHelper.requestIgnoreBatteryOptimizations(context)
                        }
                    )

                    ArrowPreference(
                        title = "自启动管理",
                        summary = "在系统中开启自启动，提高存活率",
                        onClick = {
                            com.xz.wallflip.util.BatteryOptimizationHelper.openAutoStartSettings(context)
                        }
                    )

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "开启以上选项并保持“后台驻留服务”通知显示，可以极大提高壁纸自动切换的稳定性。部分机型还需要在任务管理器中“锁定”应用。",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }
            }

            item(key = "permission_card") {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                ) {
                    ArrowPreference(
                        title = "精确闹钟权限",
                        summary = "保证定时规则准点触发",
                        onClick = {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        }
                    )

                    ArrowPreference(
                        title = "位置权限",
                        summary = "计算日出日落时间",
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        }
                    )

                    ArrowPreference(
                        title = "通知权限",
                        summary = "显示壁纸切换结果",
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        }
                    )
                }
            }

            item(key = "lock_screen_header") {
                SmallTitle(text = "锁屏触发")
            }

            item(key = "lock_screen_card") {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                ) {
                    var delaySeconds by rememberSaveable { mutableIntStateOf(prefs.screenOffDelaySeconds) }
                    val isLiveWallpaperMode = remember { prefs.wallpaperMode == WallpaperMode.LIVE_WALLPAPER }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isLiveWallpaperMode) {
                            Text(
                                text = "Live Wallpaper 模式下锁屏壁纸切换功能已禁用",
                                style = MiuixTheme.textStyles.body1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "锁屏后延迟",
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                                Text(
                                    text = formatDelaySeconds(delaySeconds),
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = delaySeconds.toFloat(),
                                onValueChange = { value ->
                                    delaySeconds = value.toInt()
                                    prefs.screenOffDelaySeconds = value.toInt()
                                },
                                valueRange = 0f..300f,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "锁屏后等待指定时间再更换壁纸，屏幕在等待期间点亮则取消",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                }
            }

            item(key = "about_header") {
                SmallTitle(text = "关于")
            }

            item(key = "about_card") {
                Card(
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    ArrowPreference(
                        title = "WallFlip",
                        summary = "版本 ${BuildConfig.VERSION_NAME}",
                        onClick = {
                            nav.push(com.xz.wallflip.navigation.Screen.About, NavTransitionType.SwipeRight)
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }
        }
    }
}

private fun formatDelaySeconds(seconds: Int): String {
    return when {
        seconds == 0 -> "立即"
        seconds < 60 -> "${seconds}秒"
        seconds % 60 == 0 -> "${seconds / 60}分钟"
        else -> "${seconds / 60}分${seconds % 60}秒"
    }
}
