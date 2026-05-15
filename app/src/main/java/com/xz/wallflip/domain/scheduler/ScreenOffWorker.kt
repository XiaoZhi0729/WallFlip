package com.xz.wallflip.domain.scheduler

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.xz.wallflip.WallFlipApp

class ScreenOffWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ruleId = inputData.getLong("rule_id", -1)
        Log.i(TAG, "doWork: ruleId=$ruleId (retry=$runAttemptCount)")

        if (ruleId == -1L) {
            Log.w(TAG, "doWork: no valid rule_id, failing")
            return Result.failure()
        }

        val app = applicationContext as WallFlipApp
        val result = app.scheduler.applyLockScreenWallpaper(ruleId)
        return if (result.isSuccess) {
            Log.i(TAG, "doWork: succeeded for ruleId=$ruleId")
            Result.success()
        } else {
            Log.e(TAG, "doWork: failed for ruleId=$ruleId, retrying", result.exceptionOrNull())
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "WallFlip_ScrOffWorker"
    }
}
