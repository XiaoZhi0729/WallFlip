package com.xz.wallflip.data.model

import java.time.LocalTime

sealed class TriggerCondition {
    // 系统深浅色模式：浅色用 dayLockWallpaper/dayDesktopWallpaper，深色用 nightLockWallpaper/nightDesktopWallpaper
    data object SystemThemeMode : TriggerCondition()

    // 固定时间模式（保留用于高级用户）
    data class FixedTime(val time: LocalTime) : TriggerCondition()

    // 日出日落模式：根据当地日出日落时间自动切换浅色/深色壁纸
    data class SunriseSunset(
        val sunriseOffsetMinutes: Int = 0,  // 日出后 N 分钟触发（可负：提前 N 分钟）
        val sunsetOffsetMinutes: Int = 0,   // 日落后 N 分钟触发（可负：提前 N 分钟）
        val latitude: Double? = null,       // null = 使用系统时区推算
        val longitude: Double? = null
    ) : TriggerCondition()
}
