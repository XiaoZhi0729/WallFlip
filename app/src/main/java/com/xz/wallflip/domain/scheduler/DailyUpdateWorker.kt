package com.xz.wallflip.domain.scheduler

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.xz.wallflip.data.local.AppDatabase
import com.xz.wallflip.data.repository.RuleRepository

class DailyUpdateWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val database = AppDatabase.getInstance(applicationContext)
        val repository = RuleRepository(database.ruleDao())
        val scheduler = WallpaperScheduler(applicationContext)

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
