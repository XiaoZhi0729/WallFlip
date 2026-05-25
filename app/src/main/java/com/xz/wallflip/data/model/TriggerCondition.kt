package com.xz.wallflip.data.model

import java.time.LocalTime

sealed class TriggerCondition {
    // 系统深浅色模式：浅色用 dayLockWallpaper/dayDesktopWallpaper，深色用 nightLockWallpaper/nightDesktopWallpaper
    data object SystemThemeMode : TriggerCondition()

    // 固定时间模式：手动设定起止时间，区间内为浅色，区间外为深色
    data class FixedTime(val startTime: LocalTime, val endTime: LocalTime) : TriggerCondition()

    // 日出日落模式：根据当地日出日落时间自动切换浅色/深色壁纸
    data class SunriseSunset(
        val sunriseOffsetMinutes: Int = 0,  // 日出后 N 分钟触发（可负：提前 N 分钟）
        val sunsetOffsetMinutes: Int = 0,   // 日落后 N 分钟触发（可负：提前 N 分钟）
        val latitude: Double? = null,       // null = 使用系统时区推算
        val longitude: Double? = null
    ) : TriggerCondition()
}
