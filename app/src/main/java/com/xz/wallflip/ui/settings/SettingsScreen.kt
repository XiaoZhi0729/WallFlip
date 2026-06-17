package com.xz.wallflip.ui.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.xz.wallflip.BuildConfig
import com.xz.wallflip.data.preferences.AppPreferences
import com.xz.wallflip.domain.livewallpaper.LiveWallpaperHelper
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.navigation.transition.NavTransitionType
import com.xz.wallflip.service.KeepAliveService
import com.xz.wallflip.util.PermissionHelper
import com.xz.wallflip.ui.components.KyantProgressiveBlurTopBar
import com.xz.wallflip.ui.components.rememberKyantTopBarBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import com.kyant.backdrop.backdrops.layerBackdrop as kyantLayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop as rememberKyantLayerBackdrop

import com.xz.wallflip.ui.components.liquid.LiquidSwitchPreference
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsScreen(
    nav: NavPath<com.xz.wallflip.navigation.Screen>,
    onDeveloperModeChanged: () -> Unit = {}
) {

    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {}

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            Toast.makeText(context, "定位权限已开启", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "定位权限已拒绝，日出日落将默认使用北京时间", Toast.LENGTH_SHORT).show()
        }
    }

    val topBarHazeState = rememberKyantTopBarBackdrop()
    val scrollBehavior = top.yukonga.miuix.kmp.basic.MiuixScrollBehavior()


    Scaffold(
        topBar = {
            KyantProgressiveBlurTopBar(backdrop = topBarHazeState) {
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
        val kyantBackdrop = rememberKyantLayerBackdrop()

        Box(Modifier.fillMaxSize()) {
            // Kyant backdrop source: sibling of content, required by LiquidToggle glass effect
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.background)
                    .kyantLayerBackdrop(kyantBackdrop)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.background)
                    .kyantLayerBackdrop(topBarHazeState)
            ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        PaddingValues(
                            start = contentPadding.calculateStartPadding(layoutDirection),
                            end = contentPadding.calculateEndPadding(layoutDirection),
                            bottom = 0.dp,
                        )
                    )
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        top = paddingValues.calculateTopPadding(),
                        bottom = paddingValues.calculateBottomPadding()
                    )
                ) {

            item(key = "live_wallpaper_header") {
                SmallTitle(text = "Live Wallpaper")
            }

            item(key = "live_wallpaper_card") {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                ) {
                    var isActive by remember { mutableStateOf(LiveWallpaperHelper.isWallFlipLiveWallpaperActive(context)) }

                    ArrowPreference(
                        title = "设置 Live Wallpaper",
                        summary = if (isActive) "已在系统中启用" else "点击前往系统设置",
                        onClick = {
                            android.util.Log.d("SettingsScreen", "ArrowPreference clicked: opening Live Wallpaper chooser")
                            LiveWallpaperHelper.openLiveWallpaperChooser(context)
                            isActive = LiveWallpaperHelper.isWallFlipLiveWallpaperActive(context)
                        }
                    )

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "首次使用需要在系统设置中将壁纸设为 WallFlip Live Wallpaper。",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantActions
                        )
                    }
                }
            }

            item(key = "permission_header") {
                SmallTitle(text = "权限管理")
            }

            item(key = "residency_card") {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                ) {
                    var backgroundServiceEnabled by remember { mutableStateOf(prefs.backgroundServiceEnabled) }

                    LiquidSwitchPreference(
                        title = "后台驻留服务",
                        summary = "使用常驻通知提高自动切换稳定性",
                        checked = backgroundServiceEnabled,
                        backdrop = kyantBackdrop,
                        onCheckedChange = { enabled ->
                            if (enabled && !PermissionHelper.hasNotificationPermission(context)) {
                                Toast.makeText(context, "请先授予通知权限", Toast.LENGTH_SHORT).show()
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                backgroundServiceEnabled = enabled
                                prefs.backgroundServiceEnabled = enabled
                                if (enabled) {
                                    val started = KeepAliveService.start(context)
                                    if (!started) {
                                        backgroundServiceEnabled = false
                                        prefs.backgroundServiceEnabled = false
                                        Toast.makeText(context, "当前系统限制启动后台驻留服务", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    KeepAliveService.stop(context)
                                }
                            }
                        }
                    )

                    ArrowPreference(
                        title = "忽略电池优化",
                        summary = "避免系统省电策略中断后台任务",
                        onClick = {
                            Toast.makeText(context, "请允许忽略电池优化", Toast.LENGTH_SHORT).show()
                            com.xz.wallflip.util.BatteryOptimizationHelper.requestIgnoreBatteryOptimizations(context)
                        }
                    )

                    ArrowPreference(
                        title = "自启动管理",
                        summary = "开机后继续调度壁纸规则",
                        onClick = {
                            Toast.makeText(context, "请开启自启动权限", Toast.LENGTH_SHORT).show()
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
                            color = MiuixTheme.colorScheme.onSurfaceVariantActions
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
                            if (PermissionHelper.canScheduleExactAlarms(context)) {
                                Toast.makeText(context, "精确闹钟权限已开启", Toast.LENGTH_SHORT).show()
                                return@ArrowPreference
                            }
                            Toast.makeText(context, "请允许精确闹钟权限", Toast.LENGTH_SHORT).show()
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        }
                    )

                    ArrowPreference(
                        title = "通知权限",
                        summary = "显示壁纸切换结果",
                        onClick = {
                            if (PermissionHelper.hasNotificationPermission(context)) {
                                Toast.makeText(context, "通知权限已开启", Toast.LENGTH_SHORT).show()
                                return@ArrowPreference
                            }
                            Toast.makeText(context, "请允许通知权限", Toast.LENGTH_SHORT).show()
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )

                    ArrowPreference(
                        title = "定位权限",
                        summary = "获取日出日落时间需要位置信息",
                        onClick = {
                            if (PermissionHelper.hasLocationPermission(context)) {
                                Toast.makeText(context, "定位权限已开启", Toast.LENGTH_SHORT).show()
                                return@ArrowPreference
                            }
                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                    )
                }
            }

            item(key = "developer_header") {
                SmallTitle(text = "开发者")
            }

            item(key = "developer_card") {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                ) {
                    var developerModeEnabled by remember { mutableStateOf(prefs.developerModeEnabled) }

                    LiquidSwitchPreference(
                        title = "开发者模式",
                        summary = "显示首页调试按钮（添加/清除测试规则）",
                        checked = developerModeEnabled,
                        backdrop = kyantBackdrop,
                        onCheckedChange = { enabled ->
                            developerModeEnabled = enabled
                            prefs.developerModeEnabled = enabled
                            onDeveloperModeChanged()
                        }
                    )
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
}
