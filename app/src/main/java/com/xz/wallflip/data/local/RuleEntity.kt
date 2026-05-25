package com.xz.wallflip.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "rules")
data class RuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val enabled: Boolean,
    val triggerType: String,
    val triggerTime: String?,
    val triggerEndTime: String? = null,
    val sunriseOffsetMinutes: Int,
    val sunsetOffsetMinutes: Int,
    // 浅色·锁屏壁纸
    val dayLockWallpaperType: String,
    val dayLockWallpaperUri: String?,
    val dayLockWallpaperColor: Int?,
    val dayLockWallpaperPortraitTransform: String?,
    val dayLockWallpaperLandscapeTransform: String?,
    val dayLockWallpaperRenderedCachePath: String?,
    val dayLockWallpaperRenderedLandscapeCachePath: String?,
    // 浅色·桌面壁纸
    val dayDesktopWallpaperType: String?,
    val dayDesktopWallpaperUri: String?,
    val dayDesktopWallpaperColor: Int?,
    val dayDesktopWallpaperPortraitTransform: String?,
    val dayDesktopWallpaperLandscapeTransform: String?,
    val dayDesktopWallpaperRenderedCachePath: String?,
    val dayDesktopWallpaperRenderedLandscapeCachePath: String?,
    // 深色·锁屏壁纸
    val nightLockWallpaperType: String?,
    val nightLockWallpaperUri: String?,
    val nightLockWallpaperColor: Int?,
    val nightLockWallpaperPortraitTransform: String?,
    val nightLockWallpaperLandscapeTransform: String?,
    val nightLockWallpaperRenderedCachePath: String?,
    val nightLockWallpaperRenderedLandscapeCachePath: String?,
    // 深色·桌面壁纸
    val nightDesktopWallpaperType: String?,
    val nightDesktopWallpaperUri: String?,
    val nightDesktopWallpaperColor: Int?,
    val nightDesktopWallpaperPortraitTransform: String?,
    val nightDesktopWallpaperLandscapeTransform: String?,
    val nightDesktopWallpaperRenderedCachePath: String?,
    val nightDesktopWallpaperRenderedLandscapeCachePath: String?,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val sortOrder: Int,
    val lockScreenChangeEnabled: Boolean,
    val createdAt: Long
)
