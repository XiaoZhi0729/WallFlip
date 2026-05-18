package com.xz.wallflip.domain.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.util.Log
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.xz.wallflip.data.local.AppDatabase
import com.xz.wallflip.data.model.TriggerCondition
import com.xz.wallflip.data.model.WallpaperRule
import com.xz.wallflip.data.preferences.AppPreferences
import com.xz.wallflip.data.preferences.WallpaperMode
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.data.sunrise.SunriseCalculator
import com.xz.wallflip.domain.livewallpaper.LiveWallpaperState
import com.xz.wallflip.domain.wallpaper.WallpaperSetter
import com.xz.wallflip.util.LocationHelper
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class WallpaperScheduler(
    private val context: Context,
    private val repository: RuleRepository
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val appPreferences = AppPreferences(context)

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

    suspend fun scheduleRule(rule: WallpaperRule, applyImmediately: Boolean = true): Boolean {
        cancelRule(rule)

        if (!rule.enabled) {
            return true
        }

        if (applyImmediately && !rule.lockScreenChangeEnabled) {
            applyCurrentWallpaper(rule)
        }

        return when (val trigger = rule.trigger) {
            is TriggerCondition.FixedTime -> {
                scheduleFixedTime(rule, trigger.time)
                true
            }
            is TriggerCondition.DayNightMode -> scheduleDayNightMode(rule, trigger)
            TriggerCondition.SystemThemeMode -> true
        }
    }

    private suspend fun applyCurrentWallpaper(rule: WallpaperRule) {
        val isLiveWallpaperMode = appPreferences.wallpaperMode == WallpaperMode.LIVE_WALLPAPER

        when (val trigger = rule.trigger) {
            is TriggerCondition.FixedTime -> {
                if (isLiveWallpaperMode) {
                    LiveWallpaperState.saveCurrentWallpaper(context, rule.dayWallpaper)
                    LiveWallpaperState.notifyUpdate(context)
                } else {
                    val wallpaperSetter = WallpaperSetter(context)
                    wallpaperSetter.setWallpaper(rule.dayWallpaper)
                }
            }
            is TriggerCondition.DayNightMode -> {
                val isDay = isDaytime(trigger) ?: true
                val wallpaper = if (isDay) {
                    rule.dayWallpaper
                } else {
                    rule.nightWallpaper ?: rule.dayWallpaper
                }
                if (isLiveWallpaperMode) {
                    Log.d(TAG, "applyRule: Saving wallpaper to LiveWallpaperState: $wallpaper")
                    LiveWallpaperState.saveCurrentWallpaper(context, wallpaper)
                    LiveWallpaperState.notifyUpdate(context)
                    Log.d(TAG, "applyRule: LiveWallpaperState updated")
                } else {
                    val wallpaperSetter = WallpaperSetter(context)
                    wallpaperSetter.setWallpaper(wallpaper)
                }
            }
            TriggerCondition.SystemThemeMode -> {
                val wallpaper = if (isSystemInDarkMode()) {
                    rule.nightWallpaper ?: rule.dayWallpaper
                } else {
                    rule.dayWallpaper
                }
                if (isLiveWallpaperMode) {
                    Log.d(TAG, "applyRule: Saving wallpaper to LiveWallpaperState: $wallpaper")
                    LiveWallpaperState.saveCurrentWallpaper(context, wallpaper)
                    LiveWallpaperState.notifyUpdate(context)
                    Log.d(TAG, "applyRule: LiveWallpaperState updated")
                } else {
                    val wallpaperSetter = WallpaperSetter(context)
                    wallpaperSetter.setWallpaper(wallpaper)
                }
            }
        }
    }

    private fun isSystemInDarkMode(): Boolean {
        val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return nightMode == Configuration.UI_MODE_NIGHT_YES
    }

    private suspend fun isDaytime(trigger: TriggerCondition.DayNightMode): Boolean? {
        val location = LocationHelper.getCurrentLocation(context)
        if (location == null) {
            Log.w(TAG, "isDaytime: no location available, returning null")
            return null
        }

        val sunTimes = SunriseCalculator.calculate(
            LocalDate.now(),
            location.latitude,
            location.longitude
        )

        val sunriseTime = sunTimes.sunrise.plusMinutes(trigger.sunriseOffsetMinutes.toLong())
        val sunsetTime = sunTimes.sunset.plusMinutes(trigger.sunsetOffsetMinutes.toLong())
        val now = LocalTime.now()

        return now.isAfter(sunriseTime) && now.isBefore(sunsetTime)
    }

    fun cancelRule(rule: WallpaperRule) {
        // 取消日间闹钟
        val dayIntent = Intent(context, WallpaperReceiver::class.java)
        val dayPendingIntent = PendingIntent.getBroadcast(
            context,
            getDayRequestCode(rule.id),
            dayIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(dayPendingIntent)

        // 取消夜间闹钟（使用不同的 request code）
        val nightIntent = Intent(context, WallpaperReceiver::class.java)
        val nightPendingIntent = PendingIntent.getBroadcast(
            context,
            getNightRequestCode(rule.id),
            nightIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(nightPendingIntent)

        WorkManager.getInstance(context).cancelUniqueWork("screen_off_wallpaper_${rule.id}")
    }

    private fun scheduleFixedTime(rule: WallpaperRule, time: LocalTime) {
        val now = LocalDateTime.now()
        var targetDateTime = LocalDateTime.of(LocalDate.now(), time)

        if (targetDateTime.isBefore(now)) {
            targetDateTime = targetDateTime.plusDays(1)
        }

        val triggerAtMillis = targetDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val intent = Intent(context, WallpaperReceiver::class.java).apply {
            putExtra("rule_id", rule.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            getDayRequestCode(rule.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Log.w(TAG, "scheduleFixedTime: no exact alarm permission for rule ${rule.id}, using inexact")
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

    private suspend fun scheduleDayNightMode(rule: WallpaperRule, trigger: TriggerCondition.DayNightMode): Boolean {
        val location = LocationHelper.getCurrentLocation(context)
        if (location == null) {
            Log.w(TAG, "scheduleDayNightMode: no location available for rule ${rule.id}")
            scheduleDailyUpdateRetry()
            return false
        }

        val sunTimes = SunriseCalculator.calculate(
            LocalDate.now(),
            location.latitude,
            location.longitude
        )

        val sunriseTime = sunTimes.sunrise.plusMinutes(trigger.sunriseOffsetMinutes.toLong())
        val sunsetTime = sunTimes.sunset.plusMinutes(trigger.sunsetOffsetMinutes.toLong())

        val now = LocalDateTime.now()

        // 调度日出时间（切换到日间壁纸）
        var sunriseDateTime = LocalDateTime.of(LocalDate.now(), sunriseTime)
        if (sunriseDateTime.isBefore(now)) {
            sunriseDateTime = sunriseDateTime.plusDays(1)
        }

        val sunriseIntent = Intent(context, WallpaperReceiver::class.java).apply {
            putExtra("rule_id", rule.id)
            putExtra("is_day", true)
        }
        val sunrisePendingIntent = PendingIntent.getBroadcast(
            context,
            getDayRequestCode(rule.id),
            sunriseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Log.w(TAG, "scheduleDayNightMode: no exact alarm permission for rule ${rule.id}, using inexact")
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    sunriseDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                    sunrisePendingIntent
                )
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    sunriseDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                    sunrisePendingIntent
                )
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                sunriseDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                sunrisePendingIntent
            )
        }

        // 调度日落时间（切换到夜间壁纸）
        var sunsetDateTime = LocalDateTime.of(LocalDate.now(), sunsetTime)
        if (sunsetDateTime.isBefore(now)) {
            sunsetDateTime = sunsetDateTime.plusDays(1)
        }

        val sunsetIntent = Intent(context, WallpaperReceiver::class.java).apply {
            putExtra("rule_id", rule.id)
            putExtra("is_day", false)
        }
        val sunsetPendingIntent = PendingIntent.getBroadcast(
            context,
            getNightRequestCode(rule.id),
            sunsetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    sunsetDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                    sunsetPendingIntent
                )
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    sunsetDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                    sunsetPendingIntent
                )
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                sunsetDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                sunsetPendingIntent
            )
        }

        return true
    }

    private fun scheduleDailyUpdateRetry() {
        val retryRequest = OneTimeWorkRequestBuilder<DailyUpdateWorker>()
            .setInitialDelay(15, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "daily_schedule_update_retry",
            ExistingWorkPolicy.REPLACE,
            retryRequest
        )
    }

    suspend fun applyLockScreenWallpaper(ruleId: Long): Result<Unit> {
        Log.i(TAG, "applyLockScreenWallpaper: ruleId=$ruleId")

        // Live Wallpaper 模式下禁用锁屏切换
        if (appPreferences.wallpaperMode == WallpaperMode.LIVE_WALLPAPER) {
            Log.i(TAG, "applyLockScreenWallpaper: skipped in Live Wallpaper mode")
            return Result.success(Unit)
        }

        val rule = repository.getRuleById(ruleId)
        if (rule == null) {
            Log.w(TAG, "applyLockScreenWallpaper: rule $ruleId not found")
            return Result.failure(IllegalArgumentException("Rule not found: $ruleId"))
        }

        if (!rule.enabled || !rule.lockScreenChangeEnabled) {
            Log.i(TAG, "applyLockScreenWallpaper: rule $ruleId skipped (enabled=${rule.enabled}, lockScreen=${rule.lockScreenChangeEnabled})")
            return Result.success(Unit)
        }

        val wallpaper = when (val trigger = rule.trigger) {
            is TriggerCondition.FixedTime -> rule.dayWallpaper
            is TriggerCondition.DayNightMode -> {
                val isDay = isDaytime(trigger) ?: true
                if (isDay) rule.dayWallpaper else (rule.nightWallpaper ?: rule.dayWallpaper)
            }
            TriggerCondition.SystemThemeMode -> {
                if (isSystemInDarkMode()) (rule.nightWallpaper ?: rule.dayWallpaper) else rule.dayWallpaper
            }
        }

        Log.i(TAG, "applyLockScreenWallpaper: ruleId=$ruleId calling setWallpaper")
        return WallpaperSetter(context).setWallpaper(wallpaper)
    }

    suspend fun rescheduleAllRules(rules: List<WallpaperRule>) {
        rules.forEach { rule ->
            scheduleRule(rule)
        }
    }
}
