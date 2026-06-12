package com.xz.wallflip.domain.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.xz.wallflip.WallFlipApp
import com.xz.wallflip.data.model.WallpaperMode
import com.xz.wallflip.domain.livewallpaper.LiveWallpaperState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WallpaperReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ruleId = intent.getLongExtra("rule_id", -1)
        if (ruleId == -1L) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val wallpaperMode = intent.getStringExtra("wallpaper_mode")

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = appContext as WallFlipApp
                val rule = app.repository.getRuleById(ruleId)
                if (rule == null) {
                    Log.e(TAG, "onReceive: Rule not found for id=$ruleId")
                    return@launch
                }
                if (!rule.enabled) {
                    Log.d(TAG, "onReceive: Rule is disabled, skipping")
                    return@launch
                }

                val mode = if (wallpaperMode == "NIGHT") WallpaperMode.NIGHT else WallpaperMode.DAY
                val lockWallpaper = when (mode) {
                    WallpaperMode.DAY -> rule.dayLockWallpaper
                    WallpaperMode.NIGHT -> rule.nightLockWallpaper ?: rule.dayLockWallpaper
                }
                val desktopWallpaper = when (mode) {
                    WallpaperMode.DAY -> rule.dayDesktopWallpaper ?: rule.dayLockWallpaper
                    WallpaperMode.NIGHT -> rule.nightDesktopWallpaper
                        ?: rule.nightLockWallpaper
                        ?: rule.dayDesktopWallpaper
                        ?: rule.dayLockWallpaper
                }

                Log.d(TAG, "onReceive: mode=$mode, lock=$lockWallpaper, desktop=$desktopWallpaper")
                LiveWallpaperState.saveWallpapers(appContext, lockWallpaper, desktopWallpaper)

                val scheduled = app.scheduler.scheduleRule(rule, applyImmediately = false)
                Log.d(TAG, "onReceive: Rescheduled rule, success=$scheduled")
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "WallpaperReceiver"
    }
}
