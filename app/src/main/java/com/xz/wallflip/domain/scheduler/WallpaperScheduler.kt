package com.xz.wallflip.domain.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.util.Log
import com.xz.wallflip.data.model.TriggerCondition
import com.xz.wallflip.data.model.WallpaperMode
import com.xz.wallflip.data.model.WallpaperRule
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.livewallpaper.LiveWallpaperState
import com.xz.wallflip.domain.sunrisesunset.SunriseSunsetRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class WallpaperScheduler(
    val context: Context,
    private val repository: RuleRepository
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val sunriseSunsetRepo = SunriseSunsetRepository(context)

    companion object {
        private const val TAG = "WallFlip_Scheduler"
        private const val REQUEST_CODE_DAY_BASE = 0
        private const val REQUEST_CODE_NIGHT_BASE = 1_000_000_000

        private fun getDayRequestCode(ruleId: Long): Int {
            return (REQUEST_CODE_DAY_BASE + (ruleId % 1_000_000_000)).toInt()
        }

        private fun getNightRequestCode(ruleId: Long): Int {
            return (REQUEST_CODE_NIGHT_BASE + (ruleId % 1_000_000_000)).toInt()
        }
    }

    suspend fun scheduleRule(
        rule: WallpaperRule,
        applyImmediately: Boolean = true,
        isDarkOverride: Boolean? = null
    ): Boolean {
        cancelRule(rule)

        if (!rule.enabled) {
            return true
        }

        if (applyImmediately) {
            val applyResult = applyCurrentWallpaper(rule, isDarkOverride)
            if (applyResult.isFailure) {
                return false
            }
        }

        return when (val trigger = rule.trigger) {
            is TriggerCondition.FixedTime -> {
                scheduleFixedTime(rule, trigger)
                true
            }
            TriggerCondition.SystemThemeMode -> true
            is TriggerCondition.SunriseSunset -> {
                scheduleSunriseSunset(rule, trigger)
                true
            }
        }
    }

    private suspend fun isSunriseSunsetDaytime(trigger: TriggerCondition.SunriseSunset): Boolean {
        val result = sunriseSunsetRepo.getSunriseSunset(
            date = LocalDate.now(),
            manualLat = trigger.latitude,
            manualLng = trigger.longitude,
            zoneId = ZoneId.systemDefault()
        )
        val now = LocalTime.now()
        return when {
            result.sunrise != null && result.sunset != null ->
                !now.isBefore(result.sunrise) && now.isBefore(result.sunset)
            result.sunset == null -> true   // 极昼：日不落，始终白天
            else -> false                    // 极夜：日不出，始终夜晚
        }
    }

    private suspend fun applyCurrentWallpaper(
        rule: WallpaperRule,
        isDarkOverride: Boolean? = null
    ): Result<Unit> {
        val isDark = isSystemInDarkMode(isDarkOverride)

        val sunriseSunsetDaytime: Boolean? = if (rule.trigger is TriggerCondition.SunriseSunset) {
            isSunriseSunsetDaytime(rule.trigger as TriggerCondition.SunriseSunset)
        } else null

        val fixedTimeDaytime: Boolean? = if (rule.trigger is TriggerCondition.FixedTime) {
            isFixedTimeDaytime(rule.trigger as TriggerCondition.FixedTime)
        } else null

        val lockWallpaper = when (rule.trigger) {
            is TriggerCondition.FixedTime -> {
                if (fixedTimeDaytime == true) rule.dayLockWallpaper
                else rule.nightLockWallpaper ?: rule.dayLockWallpaper
            }
            TriggerCondition.SystemThemeMode -> {
                if (isDark) rule.nightLockWallpaper ?: rule.dayLockWallpaper
                else rule.dayLockWallpaper
            }
            is TriggerCondition.SunriseSunset -> {
                if (sunriseSunsetDaytime == true) rule.dayLockWallpaper
                else rule.nightLockWallpaper ?: rule.dayLockWallpaper
            }
        }

        val desktopWallpaper = when (rule.trigger) {
            is TriggerCondition.FixedTime -> {
                if (fixedTimeDaytime == true) rule.dayDesktopWallpaper ?: rule.dayLockWallpaper
                else rule.nightDesktopWallpaper ?: rule.nightLockWallpaper ?: rule.dayDesktopWallpaper ?: rule.dayLockWallpaper
            }
            TriggerCondition.SystemThemeMode -> {
                if (isDark) {
                    rule.nightDesktopWallpaper
                        ?: rule.nightLockWallpaper
                        ?: rule.dayDesktopWallpaper
                        ?: rule.dayLockWallpaper
                } else {
                    rule.dayDesktopWallpaper ?: rule.dayLockWallpaper
                }
            }
            is TriggerCondition.SunriseSunset -> {
                if (sunriseSunsetDaytime == true) {
                    rule.dayDesktopWallpaper ?: rule.dayLockWallpaper
                } else {
                    rule.nightDesktopWallpaper
                        ?: rule.nightLockWallpaper
                        ?: rule.dayDesktopWallpaper
                        ?: rule.dayLockWallpaper
                }
            }
        }

        Log.d(TAG, "applyRule: Saving lock=$lockWallpaper, desktop=$desktopWallpaper")
        LiveWallpaperState.saveWallpapers(context, lockWallpaper, desktopWallpaper)
        return Result.success(Unit)
    }

    private fun isSystemInDarkMode(isDarkOverride: Boolean? = null): Boolean {
        if (isDarkOverride != null) return isDarkOverride
        val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return nightMode == Configuration.UI_MODE_NIGHT_YES
    }

    fun cancelRule(rule: WallpaperRule) {
        // 取消标准闹钟（用于 FixedTime 和备用）
        val dayIntent = Intent(context, WallpaperReceiver::class.java)
        val dayPendingIntent = PendingIntent.getBroadcast(
            context,
            getDayRequestCode(rule.id),
            dayIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(dayPendingIntent)

        val nightIntent = Intent(context, WallpaperReceiver::class.java)
        val nightPendingIntent = PendingIntent.getBroadcast(
            context,
            getNightRequestCode(rule.id),
            nightIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(nightPendingIntent)

        // 取消日出日落模式的闹钟
        cancelSunriseSunsetAlarms(rule)
    }

    // ==================== 日出日落模式 ====================

    /**
     * 取消旧闹钟后重新设定今日日出/日落闹钟。
     *
     * 供 [DailyRecalculateWorker] 调用，封装 cancel→set 的编排顺序。
     * null 的 event 会被跳过（不设闹钟），之前的旧闹钟已被 cancel。
     */
    suspend fun rescheduleSunriseSunset(rule: WallpaperRule, trigger: TriggerCondition.SunriseSunset) {
        cancelSunriseSunsetAlarms(rule)

        val result = sunriseSunsetRepo.getSunriseSunset(
            date = LocalDate.now(),
            manualLat = trigger.latitude,
            manualLng = trigger.longitude,
            zoneId = ZoneId.systemDefault()
        )

        val adjustedSunrise = result.sunrise?.plusMinutes(trigger.sunriseOffsetMinutes.toLong())
        val adjustedSunset = result.sunset?.plusMinutes(trigger.sunsetOffsetMinutes.toLong())

        if (adjustedSunrise != null) {
            scheduleSunriseAlarm(rule, adjustedSunrise, WallpaperMode.DAY)
        }
        if (adjustedSunset != null) {
            scheduleSunsetAlarm(rule, adjustedSunset, WallpaperMode.NIGHT)
        }
    }

    /**
     * 调度日出日落规则：计算今天的时间，设两个闹钟，注册每日重算。
     */
    private suspend fun scheduleSunriseSunset(
        rule: WallpaperRule,
        trigger: TriggerCondition.SunriseSunset
    ) {
        val result = sunriseSunsetRepo.getSunriseSunset(
            date = LocalDate.now(),
            manualLat = trigger.latitude,
            manualLng = trigger.longitude,
            zoneId = ZoneId.systemDefault()
        )

        if (result.sunrise == null && result.sunset == null) {
            Log.w(TAG, "scheduleSunriseSunset: polar condition, no alarms set")
            return
        }

        // 应用偏移
        val adjustedSunrise = result.sunrise?.plusMinutes(trigger.sunriseOffsetMinutes.toLong())
        val adjustedSunset = result.sunset?.plusMinutes(trigger.sunsetOffsetMinutes.toLong())

        if (adjustedSunrise != null) {
            scheduleSunriseAlarm(rule, adjustedSunrise, WallpaperMode.DAY)
        }

        if (adjustedSunset != null) {
            scheduleSunsetAlarm(rule, adjustedSunset, WallpaperMode.NIGHT)
        }

        // 确保全局每日重算 Worker 已注册
        scheduleDailyRecalculation()
    }

    /**
     * 设定日出（DAY 模式）闹钟。
     */
    fun scheduleSunriseAlarm(rule: WallpaperRule, time: LocalTime, mode: WallpaperMode) {
        val requestCode = getDayRequestCode(rule.id)
        val intent = Intent(context, WallpaperReceiver::class.java).apply {
            putExtra("rule_id", rule.id)
            putExtra("wallpaper_mode", mode.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactAlarm(time, pendingIntent, "sunrise", rule.id)
    }

    /**
     * 设定日落（NIGHT 模式）闹钟。
     */
    fun scheduleSunsetAlarm(rule: WallpaperRule, time: LocalTime, mode: WallpaperMode) {
        val requestCode = getNightRequestCode(rule.id)
        val intent = Intent(context, WallpaperReceiver::class.java).apply {
            putExtra("rule_id", rule.id)
            putExtra("wallpaper_mode", mode.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactAlarm(time, pendingIntent, "sunset", rule.id)
    }

    /**
     * 通用的精确闹钟调度方法。
     */
    private fun scheduleExactAlarm(
        time: LocalTime,
        pendingIntent: PendingIntent,
        label: String,
        ruleId: Long
    ) {
        val now = LocalDateTime.now()
        var targetDateTime = LocalDateTime.of(LocalDate.now(), time)
        if (targetDateTime.isBefore(now)) {
            targetDateTime = targetDateTime.plusDays(1)
        }

        val triggerAtMillis = targetDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        Log.d(TAG, "scheduleExactAlarm: $label for rule $ruleId at $time")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Log.w(TAG, "scheduleExactAlarm: no exact alarm permission for $label, using inexact")
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                return
            }
        }

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    /**
     * 取消日出日落模式的闹钟。
     */
    private fun cancelSunriseSunsetAlarms(rule: WallpaperRule) {
        val dayIntent = Intent(context, WallpaperReceiver::class.java).apply {
            putExtra("wallpaper_mode", WallpaperMode.DAY.name)
        }
        val dayPendingIntent = PendingIntent.getBroadcast(
            context,
            getDayRequestCode(rule.id),
            dayIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(dayPendingIntent)

        val nightIntent = Intent(context, WallpaperReceiver::class.java).apply {
            putExtra("wallpaper_mode", WallpaperMode.NIGHT.name)
        }
        val nightPendingIntent = PendingIntent.getBroadcast(
            context,
            getNightRequestCode(rule.id),
            nightIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(nightPendingIntent)
    }

    /**
     * 确保全局每日重算 Worker 已注册。
     *
     * 单一 Worker 内部遍历所有 SunriseSunset 规则统一处理。
     * 无活跃规则时 Worker 自动停止链式注册。
     */
    private fun scheduleDailyRecalculation() {
        DailyRecalculateWorker.scheduleNext(context)
    }

    // ==================== 固定时间模式 ====================

    private suspend fun isFixedTimeDaytime(trigger: TriggerCondition.FixedTime): Boolean {
        val now = LocalTime.now()
        val start = trigger.startTime
        val end = trigger.endTime
        return if (start <= end) {
            !now.isBefore(start) && now.isBefore(end)
        } else {
            !now.isBefore(start) || now.isBefore(end)
        }
    }

    private fun scheduleFixedTime(rule: WallpaperRule, trigger: TriggerCondition.FixedTime) {
        scheduleFixedAlarm(rule, trigger.startTime, WallpaperMode.DAY, getDayRequestCode(rule.id))
        scheduleFixedAlarm(rule, trigger.endTime, WallpaperMode.NIGHT, getNightRequestCode(rule.id))
    }

    private fun scheduleFixedAlarm(rule: WallpaperRule, time: LocalTime, mode: WallpaperMode, requestCode: Int) {
        val intent = Intent(context, WallpaperReceiver::class.java).apply {
            putExtra("rule_id", rule.id)
            putExtra("wallpaper_mode", mode.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactAlarm(time, pendingIntent, "${mode.name.lowercase()}-fixed", rule.id)
    }

    // ==================== 批量重调度 ====================

    suspend fun rescheduleAllRules(rules: List<WallpaperRule>) {
        rules.forEach { rule ->
            scheduleRule(rule)
        }
    }
}
