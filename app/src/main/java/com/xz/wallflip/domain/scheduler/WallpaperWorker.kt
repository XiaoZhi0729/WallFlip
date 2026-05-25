package com.xz.wallflip.domain.scheduler

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.xz.wallflip.WallFlipApp
import com.xz.wallflip.data.model.WallpaperMode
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

        // 日出日落规则：根据 wallpaper_mode 选择 DAY/NIGHT 壁纸
        val modeName = inputData.getString("wallpaper_mode")
        val wallpaperMode = if (modeName == "NIGHT") WallpaperMode.NIGHT else WallpaperMode.DAY

        val lockWallpaper = when (wallpaperMode) {
            WallpaperMode.DAY -> rule.dayLockWallpaper
            WallpaperMode.NIGHT -> rule.nightLockWallpaper ?: rule.dayLockWallpaper
        }
        val desktopWallpaper = when (wallpaperMode) {
            WallpaperMode.DAY -> rule.dayDesktopWallpaper ?: rule.dayLockWallpaper
            WallpaperMode.NIGHT -> rule.nightDesktopWallpaper
                ?: rule.nightLockWallpaper
                ?: rule.dayDesktopWallpaper
                ?: rule.dayLockWallpaper
        }
        Log.d(TAG, "doWork: mode=$wallpaperMode, lock=$lockWallpaper, desktop=$desktopWallpaper")
        LiveWallpaperState.saveWallpapers(applicationContext, lockWallpaper, desktopWallpaper)
        Log.d(TAG, "doWork: Saved wallpapers to state")

        val scheduled = scheduler.scheduleRule(rule, applyImmediately = false)
        Log.d(TAG, "doWork: Rescheduled rule, success=$scheduled")
        return if (scheduled) Result.success() else Result.retry()
    }
}
