package com.xz.wallflip.domain.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.util.Log
import com.xz.wallflip.data.model.TriggerCondition
import com.xz.wallflip.data.model.WallpaperRule
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.livewallpaper.LiveWallpaperState
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class WallpaperScheduler(
    private val context: Context,
    private val repository: RuleRepository
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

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
                scheduleFixedTime(rule, trigger.time)
                true
            }
            TriggerCondition.SystemThemeMode -> true
        }
    }

    private suspend fun applyCurrentWallpaper(
        rule: WallpaperRule,
        isDarkOverride: Boolean? = null
    ): Result<Unit> {
        val wallpaper = when (rule.trigger) {
            is TriggerCondition.FixedTime -> rule.dayWallpaper
            TriggerCondition.SystemThemeMode -> {
                if (isSystemInDarkMode(isDarkOverride)) {
                    rule.nightWallpaper ?: rule.dayWallpaper
                } else {
                    rule.dayWallpaper
                }
            }
        }

        Log.d(TAG, "applyRule: Saving wallpaper to LiveWallpaperState: $wallpaper")
        LiveWallpaperState.saveCurrentWallpaper(context, wallpaper)
        Log.d(TAG, "applyRule: LiveWallpaperState updated")
        return Result.success(Unit)
    }

    private fun isSystemInDarkMode(isDarkOverride: Boolean? = null): Boolean {
        if (isDarkOverride != null) return isDarkOverride
        val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return nightMode == Configuration.UI_MODE_NIGHT_YES
    }

    fun cancelRule(rule: WallpaperRule) {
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

    suspend fun rescheduleAllRules(rules: List<WallpaperRule>) {
        rules.forEach { rule ->
            scheduleRule(rule)
        }
    }
}
