package com.xz.wallflip.data.model

data class WallpaperRule(
    val id: Long = 0,
    val name: String,
    val enabled: Boolean = false,
    val trigger: TriggerCondition,
    // 浅色/日间壁纸（SystemThemeMode/DayNightMode 必填，FixedTime 使用此字段）
    val dayWallpaper: WallpaperSource,
    // 深色/夜间壁纸（SystemThemeMode/DayNightMode 使用）
    val nightWallpaper: WallpaperSource? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val lockScreenChangeEnabled: Boolean = false
)
