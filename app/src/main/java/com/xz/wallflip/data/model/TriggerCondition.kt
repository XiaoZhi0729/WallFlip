package com.xz.wallflip.data.model

import java.time.LocalTime

sealed class TriggerCondition {
    // 日出日落模式：白天用 dayWallpaper，晚上用 nightWallpaper
    data class DayNightMode(
        val sunriseOffsetMinutes: Int = 0,
        val sunsetOffsetMinutes: Int = 0
    ) : TriggerCondition()

    // 系统深浅色模式：浅色用 dayWallpaper，深色用 nightWallpaper
    data object SystemThemeMode : TriggerCondition()

    // 固定时间模式（保留用于高级用户）
    data class FixedTime(val time: LocalTime) : TriggerCondition()
}
