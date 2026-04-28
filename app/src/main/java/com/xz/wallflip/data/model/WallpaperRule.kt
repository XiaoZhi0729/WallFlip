package com.xz.wallflip.data.model

data class WallpaperRule(
    val id: Long = 0,
    val name: String,
    val enabled: Boolean = true,
    val trigger: TriggerCondition,
    // 日间壁纸（DayNightMode 必填，FixedTime 使用此字段）
    val dayWallpaper: WallpaperSource,
    // 夜间壁纸（仅 DayNightMode 使用）
    val nightWallpaper: WallpaperSource? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
