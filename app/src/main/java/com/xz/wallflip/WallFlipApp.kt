package com.xz.wallflip

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.xz.wallflip.data.local.AppDatabase
import com.xz.wallflip.domain.scheduler.ConfigurationChangeReceiver
import com.xz.wallflip.domain.scheduler.DailyUpdateWorker
import com.xz.wallflip.domain.scheduler.ScreenOffReceiver
import java.util.concurrent.TimeUnit

class WallFlipApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    private var screenOffReceiver: ScreenOffReceiver? = null
    private var configurationChangeReceiver: ConfigurationChangeReceiver? = null

    override fun onCreate() {
        super.onCreate()
        scheduleDailyUpdate()
        screenOffReceiver = ScreenOffReceiver.register(this)
        configurationChangeReceiver = ConfigurationChangeReceiver.register(this)
    }

    override fun onTerminate() {
        screenOffReceiver?.let { ScreenOffReceiver.unregister(this, it) }
        configurationChangeReceiver?.let { ConfigurationChangeReceiver.unregister(this, it) }
        super.onTerminate()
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
