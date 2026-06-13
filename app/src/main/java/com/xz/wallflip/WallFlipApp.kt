package com.xz.wallflip

import android.app.Application
import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.work.WorkManager
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade
import com.xz.wallflip.data.local.AppDatabase
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.scheduler.ConfigurationChangeReceiver
import com.xz.wallflip.domain.scheduler.TimeZoneChangeReceiver
import com.xz.wallflip.domain.scheduler.WallpaperScheduler
import com.xz.wallflip.util.LivePhotoCleanup
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import okio.Path.Companion.toOkioPath

class WallFlipApp : Application(), SingletonImageLoader.Factory {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: RuleRepository by lazy { RuleRepository(database.ruleDao()) }
    val scheduler: WallpaperScheduler by lazy { WallpaperScheduler(this, repository) }

    private var configurationChangeReceiver: ConfigurationChangeReceiver? = null
    private var timeZoneChangeReceiver: TimeZoneChangeReceiver? = null

    override fun onCreate() {
        super.onCreate()

        // 同步载入亮度缓存到内存镜像，使编辑页首帧即可命中、避免「先白后黑」闪烁
        com.xz.wallflip.data.preferences.LuminanceStore.init(this)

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

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .crossfade(220)
            .memoryCache {
                MemoryCache.Builder()
                    // 缩略图/大卡复用同一份 bitmap，内存缓存提到 35%，减少冷热缓存抖动
                    .maxSizePercent(context, 0.35)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache").toOkioPath())
                    .maxSizeBytes(256L * 1024 * 1024)
                    .build()
            }
            .build()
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
