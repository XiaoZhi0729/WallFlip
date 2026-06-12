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
    val dayLockWallpaperImageWidth: Int = 0,
    val dayLockWallpaperImageHeight: Int = 0,
    // 浅色·锁屏壁纸 实况
    val dayLockWallpaperLivePhotoVideoFileName: String? = null,
    val dayLockWallpaperLivePhotoEnabled: Boolean = false,
    val dayLockWallpaperIsVideoWallpaper: Boolean = false,
    val dayLockWallpaperSlowMotionMode: String = "OPTICAL_FLOW",
    // 浅色·桌面壁纸
    val dayDesktopWallpaperType: String?,
    val dayDesktopWallpaperUri: String?,
    val dayDesktopWallpaperColor: Int?,
    val dayDesktopWallpaperPortraitTransform: String?,
    val dayDesktopWallpaperLandscapeTransform: String?,
    val dayDesktopWallpaperRenderedCachePath: String?,
    val dayDesktopWallpaperRenderedLandscapeCachePath: String?,
    val dayDesktopWallpaperImageWidth: Int = 0,
    val dayDesktopWallpaperImageHeight: Int = 0,
    // 浅色·桌面壁纸 实况
    val dayDesktopWallpaperLivePhotoVideoFileName: String? = null,
    val dayDesktopWallpaperLivePhotoEnabled: Boolean = false,
    val dayDesktopWallpaperIsVideoWallpaper: Boolean = false,
    val dayDesktopWallpaperSlowMotionMode: String = "OPTICAL_FLOW",
    // 深色·锁屏壁纸
    val nightLockWallpaperType: String?,
    val nightLockWallpaperUri: String?,
    val nightLockWallpaperColor: Int?,
    val nightLockWallpaperPortraitTransform: String?,
    val nightLockWallpaperLandscapeTransform: String?,
    val nightLockWallpaperRenderedCachePath: String?,
    val nightLockWallpaperRenderedLandscapeCachePath: String?,
    val nightLockWallpaperImageWidth: Int = 0,
    val nightLockWallpaperImageHeight: Int = 0,
    // 深色·锁屏壁纸 实况
    val nightLockWallpaperLivePhotoVideoFileName: String? = null,
    val nightLockWallpaperLivePhotoEnabled: Boolean = false,
    val nightLockWallpaperIsVideoWallpaper: Boolean = false,
    val nightLockWallpaperSlowMotionMode: String = "OPTICAL_FLOW",
    // 深色·桌面壁纸
    val nightDesktopWallpaperType: String?,
    val nightDesktopWallpaperUri: String?,
    val nightDesktopWallpaperColor: Int?,
    val nightDesktopWallpaperPortraitTransform: String?,
    val nightDesktopWallpaperLandscapeTransform: String?,
    val nightDesktopWallpaperRenderedCachePath: String?,
    val nightDesktopWallpaperRenderedLandscapeCachePath: String?,
    val nightDesktopWallpaperImageWidth: Int = 0,
    val nightDesktopWallpaperImageHeight: Int = 0,
    // 深色·桌面壁纸 实况
    val nightDesktopWallpaperLivePhotoVideoFileName: String? = null,
    val nightDesktopWallpaperLivePhotoEnabled: Boolean = false,
    val nightDesktopWallpaperIsVideoWallpaper: Boolean = false,
    val nightDesktopWallpaperSlowMotionMode: String = "OPTICAL_FLOW",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val sortOrder: Int,
    val lockScreenChangeEnabled: Boolean,
    val createdAt: Long
)
