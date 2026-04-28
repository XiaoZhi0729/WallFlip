package com.xz.wallflip.domain.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.xz.wallflip.data.local.AppDatabase
import com.xz.wallflip.data.repository.RuleRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val database = AppDatabase.getInstance(context)
            val repository = RuleRepository(database.ruleDao())
            val scheduler = WallpaperScheduler(context)

            CoroutineScope(Dispatchers.IO).launch {
                val rules = repository.getEnabledRules()
                rules.forEach { rule ->
                    scheduler.scheduleRule(rule, applyImmediately = true)
                }
            }
        }
    }
}
