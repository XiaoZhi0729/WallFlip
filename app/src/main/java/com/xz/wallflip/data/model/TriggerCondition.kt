package com.xz.wallflip.data.model

import java.time.LocalTime

sealed class TriggerCondition {
    // 系统深浅色模式：浅色用 dayWallpaper，深色用 nightWallpaper
    data object SystemThemeMode : TriggerCondition()

    // 固定时间模式（保留用于高级用户）
    data class FixedTime(val time: LocalTime) : TriggerCondition()
}
