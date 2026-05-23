package com.xz.wallflip.data.model

data class WallpaperRule(
    val id: Long = 0,
    val name: String,
    val enabled: Boolean = false,
    val trigger: TriggerCondition,
    // 浅色壁纸
    val dayWallpaper: WallpaperSource,
    // 深色壁纸
    val nightWallpaper: WallpaperSource? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val lockScreenChangeEnabled: Boolean = false
)
