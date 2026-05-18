package com.xz.wallflip

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.scheduler.WallpaperScheduler
import com.xz.wallflip.navigation.WallFlipNavigation
import com.xz.wallflip.ui.theme.WallFlipTheme
import com.xz.wallflip.util.BatteryOptimizationHelper
import com.xz.wallflip.util.PermissionHelper

class MainActivity : ComponentActivity() {
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // 权限结果处理
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        // 权限结果处理
    }

    private val exactAlarmSettingsLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        // 用户从设置页面返回，检查权限状态
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!PermissionHelper.canScheduleExactAlarms(this)) {
                // 用户未授予权限，应用将使用非精确闹钟
                android.util.Log.w("MainActivity", "Exact alarm permission not granted, using inexact alarms")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        requestPermissions()

        val app = application as WallFlipApp

        setContent {
            WallFlipTheme {
                WallFlipNavigation(
                    repository = app.repository,
                    scheduler = app.scheduler
                )
            }
        }
    }

    private fun requestPermissions() {
        // 请求位置权限
        if (!PermissionHelper.hasLocationPermission(this)) {
            locationPermissionLauncher.launch(PermissionHelper.LOCATION_PERMISSIONS)
        }

        // 请求通知权限（Android 13+）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!PermissionHelper.hasNotificationPermission(this)) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // 请求精确闹钟权限（Android 12+）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!PermissionHelper.canScheduleExactAlarms(this)) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.fromParts("package", packageName, null)
                }
                exactAlarmSettingsLauncher.launch(intent)
            }
        }

        // 请求忽略电池优化
        if (!BatteryOptimizationHelper.isIgnoringBatteryOptimizations(this)) {
            BatteryOptimizationHelper.requestIgnoreBatteryOptimizations(this)
        }
    }
}
