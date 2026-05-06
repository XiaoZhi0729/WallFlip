package com.xz.wallflip.domain.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.xz.wallflip.data.local.AppDatabase
import com.xz.wallflip.data.model.TriggerCondition
import com.xz.wallflip.data.repository.RuleRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ConfigurationChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_CONFIGURATION_CHANGED) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = AppDatabase.getInstance(context)
                val repository = RuleRepository(database.ruleDao())
                val scheduler = WallpaperScheduler(context)

                repository.getEnabledRules()
                    .filter { it.trigger == TriggerCondition.SystemThemeMode }
                    .forEach { scheduler.scheduleRule(it, applyImmediately = true) }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        @Volatile
        private var registered = false

        fun register(context: Context): ConfigurationChangeReceiver? {
            if (registered) return null
            return synchronized(this) {
                if (registered) return@synchronized null
                val receiver = ConfigurationChangeReceiver()
                context.registerReceiver(receiver, IntentFilter(Intent.ACTION_CONFIGURATION_CHANGED))
                registered = true
                receiver
            }
        }

        fun unregister(context: Context, receiver: ConfigurationChangeReceiver) {
            try {
                context.unregisterReceiver(receiver)
                registered = false
            } catch (_: IllegalArgumentException) {
            }
        }
    }
}
