package com.xz.wallflip.domain.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.xz.wallflip.data.local.AppDatabase
import com.xz.wallflip.data.repository.RuleRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ScreenOffReceiver.register(context)

            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val database = AppDatabase.getInstance(context)
                    val repository = RuleRepository(database.ruleDao())
                    val scheduler = WallpaperScheduler(context)
                    val rules = repository.getEnabledRules()
                    rules.forEach { rule ->
                        scheduler.scheduleRule(rule, applyImmediately = true)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
