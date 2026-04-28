package com.xz.wallflip

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.xz.wallflip.data.local.AppDatabase
import com.xz.wallflip.domain.scheduler.DailyUpdateWorker
import java.util.concurrent.TimeUnit

class WallFlipApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    override fun onCreate() {
        super.onCreate()
        scheduleDailyUpdate()
    }

    private fun scheduleDailyUpdate() {
        val dailyWorkRequest = PeriodicWorkRequestBuilder<DailyUpdateWorker>(
            1, TimeUnit.DAYS
        ).build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "daily_schedule_update",
            ExistingPeriodicWorkPolicy.KEEP,
            dailyWorkRequest
        )
    }
}
