package com.xz.wallflip.domain.scheduler

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.xz.wallflip.WallFlipApp
import com.xz.wallflip.domain.wallpaper.WallpaperSetter

class WallpaperWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ruleId = inputData.getLong("rule_id", -1)
        if (ruleId == -1L) return Result.failure()

        val isDay = inputData.getBoolean("is_day", true)

        val app = applicationContext as WallFlipApp
        val repository = app.repository
        val scheduler = app.scheduler
        val wallpaperSetter = WallpaperSetter(applicationContext)

        val rule = repository.getRuleById(ruleId) ?: return Result.failure()
        if (!rule.enabled) return Result.success()

        val wallpaper = if (isDay) {
            rule.dayWallpaper
        } else {
            rule.nightWallpaper ?: rule.dayWallpaper
        }

        val result = wallpaperSetter.setWallpaper(wallpaper)
        return if (result.isSuccess) {
            val scheduled = scheduler.scheduleRule(rule, applyImmediately = false)
            if (scheduled) Result.success() else Result.retry()
        } else {
            Result.retry()
        }
    }
}
