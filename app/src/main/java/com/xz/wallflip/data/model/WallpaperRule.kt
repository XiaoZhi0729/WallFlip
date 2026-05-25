package com.xz.wallflip.data.model

enum class WallpaperMode { DAY, NIGHT }

data class WallpaperRule(
    val id: Long = 0,
    val name: String,
    val enabled: Boolean = false,
    val trigger: TriggerCondition,
    val dayLockWallpaper: WallpaperSource,
    val dayDesktopWallpaper: WallpaperSource? = null,
    val nightLockWallpaper: WallpaperSource? = null,
    val nightDesktopWallpaper: WallpaperSource? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val lockScreenChangeEnabled: Boolean = false
)
