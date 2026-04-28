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
    val sunriseOffsetMinutes: Int,
    val sunsetOffsetMinutes: Int,
    // 日间壁纸
    val dayWallpaperType: String,
    val dayWallpaperUri: String?,
    val dayWallpaperColor: Int?,
    // 夜间壁纸
    val nightWallpaperType: String?,
    val nightWallpaperUri: String?,
    val nightWallpaperColor: Int?,
    val sortOrder: Int,
    val createdAt: Long
)
