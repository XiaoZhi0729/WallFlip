package com.xz.wallflip.domain.livewallpaper

import android.app.Activity
import android.app.AppOpsManager
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.util.Log
import android.widget.Toast

object LiveWallpaperHelper {
    private const val TAG = "LiveWallpaperHelper"

    tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    fun isWallFlipLiveWallpaperActive(context: Context): Boolean {
        val wallpaperManager = WallpaperManager.getInstance(context)
        val info = wallpaperManager.wallpaperInfo
        val isActive = info?.packageName == context.packageName
        Log.d(TAG, "isWallFlipLiveWallpaperActive: ${isActive} (current wallpaper: ${info?.packageName})")
        return isActive
    }

    private fun hasXiaomiWallpaperPermission(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            // 通过反射调用，绕过 lint 对 int 参数的限制
            val method = AppOpsManager::class.java.getMethod(
                "checkOpNoThrow", Int::class.java, Int::class.java, String::class.java
            )
            val result = method.invoke(appOps, 10045, context.applicationInfo.uid, context.packageName) as Int
            result == AppOpsManager.MODE_ALLOWED
        } catch (e: Exception) {
            Log.e(TAG, "hasXiaomiWallpaperPermission: Failed to check op", e)
            true // 检查失败时放行，避免误伤
        }
    }

    fun openLiveWallpaperChooser(context: Context) {
        Log.d(TAG, "openLiveWallpaperChooser: Starting")

        // 小米设备检查动态壁纸服务权限 (AppOps op 10045)
        if (Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true)) {
            if (!hasXiaomiWallpaperPermission(context)) {
                Log.w(TAG, "openLiveWallpaperChooser: Missing Xiaomi wallpaper permission, redirecting to settings")
                Toast.makeText(context, "请在权限设置中开启「动态壁纸服务」权限", Toast.LENGTH_LONG).show()
                try {
                    val intent = Intent().apply {
                        action = "miui.intent.action.APP_PERM_EDITOR"
                        setPackage("com.miui.securitycenter")
                        putExtra("extra_pkgname", context.packageName)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (e: Exception) {
                    Log.e(TAG, "openLiveWallpaperChooser: Failed to open MIUI permission settings", e)
                    Toast.makeText(context, "请手动前往设置 → 应用 → 权限，开启动态壁纸服务权限", Toast.LENGTH_LONG).show()
                }
                return
            }
        }

        try {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                putExtra(
                    WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    ComponentName(context, WallFlipLiveWallpaperService::class.java)
                )
                @Suppress("WrongConstant")
                flags = 0x24000000 // FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK
            }

            Log.d(TAG, "openLiveWallpaperChooser: Starting activity with intent: ${intent}")
            context.startActivity(intent)
            Log.d(TAG, "openLiveWallpaperChooser: Activity started successfully")
        } catch (e: Exception) {
            Log.e(TAG, "openLiveWallpaperChooser: Failed", e)
            Toast.makeText(context, "无法打开壁纸设置：${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun openWallpaperSettings(context: Context) {
        try {
            Log.d(TAG, "openWallpaperSettings: Starting")
            val intent = Intent(Intent.ACTION_SET_WALLPAPER).apply {
                if (context.findActivity() == null) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            val chooserIntent = Intent.createChooser(intent, "选择壁纸").apply {
                if (context.findActivity() == null) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            val finalContext = context.findActivity() ?: context
            finalContext.startActivity(chooserIntent)
            Log.d(TAG, "openWallpaperSettings: Wallpaper settings opened successfully")
        } catch (e: Exception) {
            Log.e(TAG, "openWallpaperSettings: Failed to open wallpaper settings", e)
            Toast.makeText(context, "无法打开壁纸设置：${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}