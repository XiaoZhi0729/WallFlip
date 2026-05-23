package com.xz.wallflip.domain.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.xz.wallflip.WallFlipApp
import com.xz.wallflip.data.model.TriggerCondition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ConfigurationChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_CONFIGURATION_CHANGED) return

        val pendingResult = goAsync()
        val isDarkMode = (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 延迟一小段时间，等待系统配置完全稳定
                kotlinx.coroutines.delay(200)
                
                val app = context.applicationContext as WallFlipApp
                val repository = app.repository
                val scheduler = app.scheduler

                repository.getEnabledRules()
                    .filter { it.trigger == TriggerCondition.SystemThemeMode }
                    .forEach { scheduler.scheduleRule(it, applyImmediately = true, isDarkOverride = isDarkMode) }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        @Volatile
        private var registered = false

        fun register(context: Context): ConfigurationChangeReceiver? = synchronized(this) {
            if (registered) return@synchronized null
            val receiver = ConfigurationChangeReceiver()
            context.registerReceiver(receiver, IntentFilter(Intent.ACTION_CONFIGURATION_CHANGED))
            registered = true
            receiver
        }

        fun unregister(context: Context, receiver: ConfigurationChangeReceiver) = synchronized(this) {
            try {
                context.unregisterReceiver(receiver)
                registered = false
            } catch (_: IllegalArgumentException) {
            }
        }
    }
}
