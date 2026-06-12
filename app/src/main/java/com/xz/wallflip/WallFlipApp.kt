package com.xz.wallflip

import android.app.Application
import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.work.WorkManager
import com.xz.wallflip.data.local.AppDatabase
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.scheduler.ConfigurationChangeReceiver
import com.xz.wallflip.domain.scheduler.TimeZoneChangeReceiver
import com.xz.wallflip.domain.scheduler.WallpaperScheduler
import com.xz.wallflip.util.LivePhotoCleanup
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class WallFlipApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: RuleRepository by lazy { RuleRepository(database.ruleDao()) }
    val scheduler: WallpaperScheduler by lazy { WallpaperScheduler(this, repository) }

    private var configurationChangeReceiver: ConfigurationChangeReceiver? = null
    private var timeZoneChangeReceiver: TimeZoneChangeReceiver? = null

    override fun onCreate() {
        super.onCreate()

        if (isMainProcess()) {
            WorkManager.getInstance(this).cancelUniqueWork("daily_schedule_update")
            WorkManager.getInstance(this).cancelUniqueWork("daily_schedule_update_retry")
            configurationChangeReceiver = ConfigurationChangeReceiver.register(this)
            timeZoneChangeReceiver = TimeZoneChangeReceiver.register(this)

            // 重新调度所有规则，确保即使进程重启后闹钟依然有效
            MainScope().launch {
                val rules = repository.getEnabledRules()
                scheduler.rescheduleAllRules(rules)

                // 清理孤立的实况视频文件
                LivePhotoCleanup.gc(this@WallFlipApp, repository)
            }
        }
    }

    private fun isMainProcess(): Boolean {
        val processName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            getProcessName()
        } else {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            am.runningAppProcesses?.find { it.pid == android.os.Process.myPid() }?.processName
        }
        return processName == packageName
    }

    override fun onTerminate() {
        configurationChangeReceiver?.let { ConfigurationChangeReceiver.unregister(this, it) }
        timeZoneChangeReceiver?.let { TimeZoneChangeReceiver.unregister(this, it) }
        super.onTerminate()
    }
}
