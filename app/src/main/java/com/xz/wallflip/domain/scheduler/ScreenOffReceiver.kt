package com.xz.wallflip.domain.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.xz.wallflip.data.local.AppDatabase
import com.xz.wallflip.data.preferences.AppPreferences
import com.xz.wallflip.data.preferences.WallpaperMode
import com.xz.wallflip.data.repository.RuleRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.concurrent.TimeUnit

class ScreenOffReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Log.i(TAG, "onReceive: action=${intent.action}")
        when (intent.action) {
            Intent.ACTION_SCREEN_OFF -> handleScreenOff(context)
            Intent.ACTION_SCREEN_ON -> handleScreenOn(context)
        }
    }

    private fun handleScreenOn(context: Context) {
        Log.i(TAG, "handleScreenOn: cancelling pending lock screen work")
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeout(8000L) {
                    val database = AppDatabase.getInstance(context)
                    val repository = RuleRepository(database.ruleDao())
                    val rules = repository.getEnabledRules()
                    val workManager = WorkManager.getInstance(context)
                    var cancelledCount = 0
                    rules.forEach { rule ->
                        if (rule.lockScreenChangeEnabled) {
                            workManager.cancelUniqueWork("screen_off_wallpaper_${rule.id}")
                            cancelledCount++
                        }
                    }
                    Log.i(TAG, "handleScreenOn: cancelled $cancelledCount work(s)")
                }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                Log.e(TAG, "handleScreenOn: timeout", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleScreenOff(context: Context) {
        val pendingResult = goAsync()
        val prefs = AppPreferences(context)
        val delaySeconds = prefs.screenOffDelaySeconds
        Log.i(TAG, "handleScreenOff: delaySeconds=$delaySeconds")

        // Live Wallpaper 模式下禁用锁屏切换
        if (prefs.wallpaperMode == WallpaperMode.LIVE_WALLPAPER) {
            Log.i(TAG, "handleScreenOff: skipped in Live Wallpaper mode")
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeout(8000L) {
                    val database = AppDatabase.getInstance(context)
                    val repository = RuleRepository(database.ruleDao())
                    val rules = repository.getEnabledRules()
                    val lockRules = rules.filter { it.lockScreenChangeEnabled }
                    Log.i(TAG, "handleScreenOff: ${rules.size} enabled rule(s), ${lockRules.size} with lockScreenChangeEnabled")
                    lockRules.forEach { rule ->
                        scheduleLockScreenWallpaper(context, rule, delaySeconds)
                    }
                }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                Log.e(TAG, "handleScreenOff: timeout", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun scheduleLockScreenWallpaper(context: Context, rule: com.xz.wallflip.data.model.WallpaperRule, delaySeconds: Int) {
        val workRequest = OneTimeWorkRequestBuilder<ScreenOffWorker>()
            .setInputData(workDataOf("rule_id" to rule.id))
            .setInitialDelay(delaySeconds.toLong(), TimeUnit.SECONDS)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .addTag("screen_off_wallpaper_${rule.id}")
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "screen_off_wallpaper_${rule.id}",
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
        Log.i(TAG, "scheduleLockScreenWallpaper: ruleId=${rule.id} delaySeconds=$delaySeconds (via WorkManager)")
    }

    companion object {
        private const val TAG = "WallFlip_ScreenOffRcvr"

        @Volatile
        private var registered = false

        fun register(context: Context): ScreenOffReceiver? = synchronized(this) {
            if (registered) {
                Log.i(TAG, "register: already registered, skipping")
                return@synchronized null
            }
            val receiver = ScreenOffReceiver()
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
            }
            context.registerReceiver(receiver, filter)
            registered = true
            Log.i(TAG, "register: registered SCREEN_OFF/SCREEN_ON receiver")
            receiver
        }

        fun unregister(context: Context, receiver: ScreenOffReceiver) = synchronized(this) {
            try {
                context.unregisterReceiver(receiver)
                registered = false
                Log.i(TAG, "unregister: unregistered receiver")
            } catch (_: IllegalArgumentException) {
                Log.w(TAG, "unregister: receiver not registered")
            }
        }
    }
}
