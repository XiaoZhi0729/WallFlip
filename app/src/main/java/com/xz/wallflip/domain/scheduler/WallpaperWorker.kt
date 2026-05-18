package com.xz.wallflip.domain.scheduler

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.xz.wallflip.WallFlipApp
import com.xz.wallflip.data.preferences.AppPreferences
import com.xz.wallflip.data.preferences.WallpaperMode
import com.xz.wallflip.domain.livewallpaper.LiveWallpaperState
import com.xz.wallflip.domain.wallpaper.WallpaperSetter

class WallpaperWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "WallpaperWorker"
    }

    override suspend fun doWork(): Result {
        val ruleId = inputData.getLong("rule_id", -1)
        if (ruleId == -1L) {
            Log.e(TAG, "doWork: Invalid rule_id")
            return Result.failure()
        }

        val isDay = inputData.getBoolean("is_day", true)
        Log.d(TAG, "doWork: Started for ruleId=$ruleId, isDay=$isDay")

        val app = applicationContext as WallFlipApp
        val repository = app.repository
        val scheduler = app.scheduler
        val appPreferences = AppPreferences(applicationContext)

        val rule = repository.getRuleById(ruleId)
        if (rule == null) {
            Log.e(TAG, "doWork: Rule not found for id=$ruleId")
            return Result.failure()
        }
        if (!rule.enabled) {
            Log.d(TAG, "doWork: Rule is disabled, skipping")
            return Result.success()
        }

        val wallpaper = if (isDay) {
            rule.dayWallpaper
        } else {
            rule.nightWallpaper ?: rule.dayWallpaper
        }
        Log.d(TAG, "doWork: Selected wallpaper=$wallpaper")

        val result = if (appPreferences.wallpaperMode == WallpaperMode.LIVE_WALLPAPER) {
            Log.d(TAG, "doWork: Using LIVE_WALLPAPER mode")
            LiveWallpaperState.saveCurrentWallpaper(applicationContext, wallpaper)
            Log.d(TAG, "doWork: Saved wallpaper to state")
            LiveWallpaperState.notifyUpdate(applicationContext)
            Log.d(TAG, "doWork: Notified update")
            Result.success()
        } else {
            Log.d(TAG, "doWork: Using DIRECT_SET mode")
            val wallpaperSetter = WallpaperSetter(applicationContext)
            wallpaperSetter.setWallpaper(wallpaper)
        }

        Log.d(TAG, "doWork: Wallpaper application result=$result")

        return if (result is Result.Success) {
            val scheduled = scheduler.scheduleRule(rule, applyImmediately = false)
            Log.d(TAG, "doWork: Rescheduled rule, success=$scheduled")
            if (scheduled) Result.success() else Result.retry()
        } else {
            Log.w(TAG, "doWork: Wallpaper application failed, will retry")
            Result.retry()
        }
    }
}
