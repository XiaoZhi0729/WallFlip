package com.xz.wallflip.domain.scheduler

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.xz.wallflip.WallFlipApp

class DailyUpdateWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as WallFlipApp
        val repository = app.repository
        val scheduler = app.scheduler

        val rules = repository.getEnabledRules()
        var allScheduled = true
        rules.forEach { rule ->
            if (!scheduler.scheduleRule(rule, applyImmediately = true)) {
                allScheduled = false
            }
        }

        return if (allScheduled) {
            Result.success()
        } else {
            Result.retry()
        }
    }
}
