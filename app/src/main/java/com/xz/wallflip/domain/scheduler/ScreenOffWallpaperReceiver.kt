package com.xz.wallflip.domain.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.xz.wallflip.WallFlipApp
import com.xz.wallflip.data.preferences.AppPreferences
import com.xz.wallflip.data.preferences.WallpaperMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ScreenOffWallpaperReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ruleId = intent.getLongExtra("rule_id", -1)
        Log.i(TAG, "onReceive: ruleId=$ruleId")

        if (ruleId == -1L) {
            Log.w(TAG, "onReceive: no valid rule_id in intent, aborting")
            return
        }

        // Live Wallpaper 模式下直接返回
        val appPreferences = AppPreferences(context)
        if (appPreferences.wallpaperMode == WallpaperMode.LIVE_WALLPAPER) {
            Log.i(TAG, "onReceive: skipped in Live Wallpaper mode")
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as WallFlipApp
                val result = app.scheduler.applyLockScreenWallpaper(ruleId)
                if (result.isFailure) {
                    Log.e(TAG, "onReceive: applyLockScreenWallpaper failed for ruleId=$ruleId, enqueueing fallback", result.exceptionOrNull())
                    enqueueFallbackWork(context, ruleId)
                } else {
                    Log.i(TAG, "onReceive: applyLockScreenWallpaper succeeded for ruleId=$ruleId")
                }
            } catch (e: Exception) {
                Log.e(TAG, "onReceive: unexpected error for ruleId=$ruleId", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun enqueueFallbackWork(context: Context, ruleId: Long) {
        Log.i(TAG, "enqueueFallbackWork: ruleId=$ruleId")
        val workRequest = OneTimeWorkRequestBuilder<ScreenOffWorker>()
            .setInputData(workDataOf("rule_id" to ruleId))
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "screen_off_wallpaper_$ruleId",
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
    }

    companion object {
        private const val TAG = "WallFlip_ScrOffWpRcvr"
    }
}
