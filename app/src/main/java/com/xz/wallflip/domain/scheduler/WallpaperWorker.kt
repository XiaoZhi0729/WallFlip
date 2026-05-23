package com.xz.wallflip.domain.scheduler

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.xz.wallflip.WallFlipApp
import com.xz.wallflip.domain.livewallpaper.LiveWallpaperState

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

        Log.d(TAG, "doWork: Started for ruleId=$ruleId")

        val app = applicationContext as WallFlipApp
        val repository = app.repository
        val scheduler = app.scheduler

        val rule = repository.getRuleById(ruleId)
        if (rule == null) {
            Log.e(TAG, "doWork: Rule not found for id=$ruleId")
            return Result.failure()
        }
        if (!rule.enabled) {
            Log.d(TAG, "doWork: Rule is disabled, skipping")
            return Result.success()
        }

        val wallpaper = rule.dayWallpaper
        Log.d(TAG, "doWork: Selected wallpaper=$wallpaper")
        LiveWallpaperState.saveCurrentWallpaper(applicationContext, wallpaper)
        Log.d(TAG, "doWork: Saved wallpaper to state")

        val scheduled = scheduler.scheduleRule(rule, applyImmediately = false)
        Log.d(TAG, "doWork: Rescheduled rule, success=$scheduled")
        return if (scheduled) Result.success() else Result.retry()
    }
}
